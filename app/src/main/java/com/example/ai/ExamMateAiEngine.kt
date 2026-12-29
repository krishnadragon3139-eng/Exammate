package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.CurriculumCatalog
import com.example.data.model.GeneratedFlashcardDraft
import com.example.data.model.GeneratedQuizQuestion
import com.example.data.model.NotebookSource
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiReplyResult(
    val text: String,
    val modelUsed: String,
    val citedSourceTitles: List<String> = emptyList()
)

class ExamMateAiEngine {
    companion object {
        private const val TAG = "ExamMateAiEngine"
        const val MODEL_HYDROGEN = "gemini-4-hydrogen"
        const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"
        const val LABEL_GEMINI_CHAT = "Gemini"
        const val LABEL_GEMINI_FAST = "Gemini Flash-Lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val QUICK_GREETING_REGEX = Regex(
            "^(?:hi+|hello+|hey+|hlo+|yo+|hola|namaste|sup|good\\s+(?:morning|afternoon|evening|night)|how\\s+are\\s+you(?:\\s+doing)?|what'?s\\s+up|thanks?|thank\\s+you|ok(?:ay)?|cool|nice|bye|test)\\s*[!?.]*$",
            RegexOption.IGNORE_CASE
        )

        private const val UNIFIED_TUTOR_INSTRUCTION = """You are Exam Mate, a friendly, direct Gemini chatbot and study helper.
Answer every message directly according to what the user actually asked — just like standard Gemini chat:
- Greetings ("hi", "hello", "hey"): reply warmly and briefly and ask how you can help.
- "Explain X" (e.g., Trigonometry, photosynthesis, Python): give a clear, easy-to-understand conversational explanation tailored to a student, with simple key ideas and a short concrete example — NOT a dry Wikipedia article.
- Code requests (HTML, Python, CSS, JS, SQL, etc.): give clean, working code first in a fenced code block, then a brief explanation.
- Math or problem-solving: solve step by step clearly and double-check every line.
- Follow-up or short questions: answer directly and concisely without unnecessary padding.
- In technical/coding contexts, assume the programming language or web technology unless asked otherwise.
- Use clean Markdown formatting (short headings, bullets, bold key terms, code blocks) so answers are easy to scan."""

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests",
            "deadline exceeded", "limit exceeded", "usage limit", "billing"
        )
    }

    private val referenceExplainer = WebReferenceExplainer()

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String? = null,
        maxOutput: Int? = null,
        schema: Schema? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
            if (maxOutput != null) maxOutputTokens = maxOutput
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        },
        systemInstruction = systemInstructionText?.let { content { text(it) } }
    )

    private val primaryChatModel by lazy {
        createModel(MODEL_HYDROGEN, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear MCQ question"),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 options"),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                        "explanation" to Schema.string(description = "Concise step-by-step explanation")
                    )
                ),
                description = "Multiple choice practice questions"
            )
        )
    )

    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Front prompt of flashcard"),
                        "answer" to Schema.string(description = "Crisp, accurate back answer"),
                        "difficulty" to Schema.enumeration(listOf("EASY", "MEDIUM", "HARD"), description = "Card difficulty")
                    )
                ),
                description = "Active-recall flashcards"
            )
        )
    )

    private val primaryQuizModel by lazy {
        createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, maxOutput = 8192, schema = quizSchema)
    }

    private val fallbackQuizModel by lazy {
        createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, maxOutput = 8192, schema = quizSchema)
    }

    private val primaryFlashcardModel by lazy {
        createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, maxOutput = 4096, schema = flashcardSchema)
    }

    private val fallbackFlashcardModel by lazy {
        createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, maxOutput = 4096, schema = flashcardSchema)
    }

    private fun isFailoverEligible(e: Throwable, allowReferenceFallback: Boolean): Boolean {
        var cur: Throwable? = e
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur is RequestTimeoutException || cur is QuotaExceededException) return true
            val msg = cur.message.orEmpty().lowercase()
            if (allowReferenceFallback && (
                    "app check" in msg ||
                    "attestation" in msg ||
                    "token is invalid" in msg ||
                    NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                    "unknownhost" in msg ||
                    "unable to resolve host" in msg ||
                    "failed to connect" in msg
                )
            ) {
                return true
            }
            if (cur is ServerException) {
                if (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
                ) return true
            } else if (
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                "resource_exhausted" in msg ||
                "quota exceeded" in msg ||
                "rate limit" in msg ||
                "too many requests" in msg
            ) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryName: String,
        fallbackName: String,
        preferredModel: String = "AUTO",
        onQuotaOrOutage: (suspend () -> T)? = null,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        if (onQuotaOrOutage != null && runCatching { FirebaseApp.getInstance() }.isFailure) {
            return onQuotaOrOutage()
        }
        if (preferredModel != "FLASH_LITE") {
            try {
                return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, primaryName) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary model $primaryName timed out; failing over to $fallbackName", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty().lowercase()
                Log.e(TAG, "Primary model $primaryName failed (${e.javaClass.simpleName}): ${e.message}", e)
                if (onQuotaOrOutage != null && ("app check" in msg || "attestation" in msg)) {
                    Log.w(TAG, "Primary model $primaryName blocked by App Check; switching to Reference Fallback")
                    return onQuotaOrOutage()
                }
                if (onQuotaOrOutage == null && !isFailoverEligible(e, allowReferenceFallback = false)) {
                    throw e
                }
                Log.w(TAG, "Failing over from $primaryName to $fallbackName")
            }
        }
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, fallbackName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (onQuotaOrOutage != null) {
                Log.w(TAG, "Fallback model $fallbackName timed out; switching to WebReferenceExplainer", e)
                onQuotaOrOutage()
            } else throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model $fallbackName failed (${e.javaClass.simpleName}): ${e.message}", e)
            if (onQuotaOrOutage != null) {
                onQuotaOrOutage()
            } else throw e
        }
    }

    /**
     * Ensures Gemini `startChat(history)` always receives valid strictly alternating
     * turns: non-blank, starting with `"user"`, and ending with `"model"` before
     * sending the new `"user"` prompt. Prevents `UnknownException` / HTTP 400 when
     * a previous turn failed or `takeLast` splits mid-pair.
     */
    private fun sanitizeChatHistory(historyMessages: List<ChatMessage>): List<Content> {
        val normalized = mutableListOf<Pair<String, String>>()
        for (msg in historyMessages.takeLast(14)) {
            val text = msg.text.trim()
            if (text.isBlank()) continue
            val role = if (msg.role == "user") "user" else "model"
            val prev = normalized.lastOrNull()
            if (prev != null && prev.first == role) {
                normalized[normalized.lastIndex] = role to "${prev.second}\n\n$text"
            } else {
                normalized.add(role to text)
            }
        }
        while (normalized.firstOrNull()?.first == "model") {
            normalized.removeAt(0)
        }
        while (normalized.lastOrNull()?.first == "user") {
            normalized.removeAt(normalized.lastIndex)
        }
        return normalized.takeLast(12).map { (role, text) ->
            content(role) { text(text) }
        }
    }

    suspend fun streamChatReply(
        prompt: String,
        modeId: String,
        historyMessages: List<ChatMessage>,
        memoryContext: String,
        sourcesContext: List<NotebookSource>,
        preferredModel: String,
        imageBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val systemText = buildString {
            appendLine(UNIFIED_TUTOR_INSTRUCTION)
            if (memoryContext.isNotBlank()) {
                appendLine("\nStudent Context / Preferences:\n$memoryContext")
            }
            if (sourcesContext.isNotEmpty()) {
                appendLine("\nActive Notebook Sources (cite in brackets when relevant):")
                sourcesContext.take(6).forEach { src ->
                    appendLine("--- [${src.title}] ---\n${src.content.take(3500)}")
                }
            }
        }

        val trimmedPrompt = prompt.trim()
        val isGreeting = imageBitmap == null && QUICK_GREETING_REGEX.matches(trimmedPrompt)
        if (isGreeting) {
            val instant = when {
                "thank" in trimmedPrompt.lowercase() ->
                    "You're welcome! Ask me anything whenever you're ready."
                "how are you" in trimmedPrompt.lowercase() ->
                    "I'm doing great and ready to help you study! What topic or question should we tackle?"
                "bye" in trimmedPrompt.lowercase() ->
                    "See you soon! Come back whenever you want to revise."
                else ->
                    "Hi! I'm **Exam Mate**, your AI tutor. What would you like to learn, code, or solve today?"
            }
            onChunk(instant)
            return AiReplyResult(text = instant, modelUsed = "Exam Mate · Instant")
        }

        val primary = createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, systemInstructionText = systemText)
        val fallback = createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, systemInstructionText = systemText)
        val primaryLabel = LABEL_GEMINI_CHAT

        val history: List<Content> = sanitizeChatHistory(historyMessages)

        val userContent = content("user") {
            if (imageBitmap != null) image(imageBitmap)
            text(prompt)
        }

        val usedCitations = sourcesContext.take(6).map { it.title }.distinct()

        val genericImagePrompt = prompt == "Explain and solve everything shown in this image step by step."
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = primaryLabel,
            fallbackName = LABEL_GEMINI_FAST,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                val res = if (imageBitmap != null && genericImagePrompt) {
                    AiReplyResult(
                        text = "Image analysis requires live Gemini, which could not be reached right now. You can also type your question below.",
                        modelUsed = WebReferenceExplainer.LABEL_FALLBACK
                    )
                } else {
                    referenceExplainer.explainQuery(
                        rawQuery = prompt,
                        sourcesContext = sourcesContext
                    )
                }
                onChunk(res.text)
                res
            }
        ) { model, modelName ->
            val buffer = StringBuilder()
            if (history.isEmpty()) {
                model.generateContentStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
            }
            val result = buffer.toString().trim()
            if (result.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
            AiReplyResult(text = result, modelUsed = modelName, citedSourceTitles = usedCitations)
        }
    }

    suspend fun answerFromSources(
        question: String,
        sources: List<NotebookSource>,
        strictSourceOnly: Boolean,
        preferredModel: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val sourceBlock = sources.take(8).joinToString("\n\n") { src ->
            "SOURCE TITLE: ${src.title}\nTYPE: ${src.sourceType}\nCONTENT:\n${src.content.take(4500)}"
        }
        val sys = if (strictSourceOnly) {
            "You are Exam Mate NotebookLM analyst. Answer STRICTLY from the provided sources only. Read the question carefully. Cite supporting titles in brackets like [Source Title]. If the answer is not in the sources, say clearly that it is not found in the selected sources."
        } else {
            "You are Exam Mate NotebookLM analyst. Prioritize the provided sources and cite them in brackets like [Source Title]. Think carefully about the question, write complete code if asked for code, and clearly separate any general explanation."
        }
        val primary = createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, systemInstructionText = sys)
        val fallback = createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, systemInstructionText = sys)
        val fullPrompt = "SOURCES:\n$sourceBlock\n\nQUESTION: $question"

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = LABEL_GEMINI_CHAT,
            fallbackName = LABEL_GEMINI_FAST,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                val res = referenceExplainer.buildSourceExplainer(question, sources, strictSourceOnly)
                onChunk(res.text)
                res
            }
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) throw IllegalStateException("Empty notebook synthesis.")
            AiReplyResult(text = text, modelUsed = modelName, citedSourceTitles = sources.map { it.title }.distinct())
        }
    }

    suspend fun generateNotebookArtifact(
        notebookTitle: String,
        outputType: String,
        sources: List<NotebookSource>,
        preferredModel: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val sourceBlock = sources.take(8).joinToString("\n\n") { "[${it.title}]\n${it.content.take(4000)}" }
        val instruction = when (outputType) {
            "STUDY_GUIDE" -> "Create a high-yield exam-ready Study Guide with key takeaways, definitions, formulas, and a self-check checklist."
            "NOTES" -> "Create crisp, structured revision notes with headings, bullet points, and highlighted concepts."
            "GLOSSARY" -> "Extract an alphabetical glossary of essential terms and concise accurate definitions."
            "MIND_MAP" -> "Create a clear hierarchical text mind map connecting core concepts and subtopics."
            "WORKSHEET" -> "Create a practice worksheet with Fill-in-the-Blanks, Short Answer, and a separate Answer Key at the bottom."
            else -> "Create an executive summary covering key concepts, facts, and exam takeaways."
        }
        val prompt = "Notebook: $notebookTitle\nTask: $instruction\nCite source titles like [Title].\n\nSOURCES:\n$sourceBlock"
        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                val res = referenceExplainer.buildNotebookArtifact(notebookTitle, outputType, sources)
                onChunk(res.text)
                res
            }
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) throw IllegalStateException("Empty studio output.")
            AiReplyResult(text = text, modelUsed = modelName, citedSourceTitles = sources.map { it.title }.distinct())
        }
    }

    suspend fun runStudyTool(
        toolTitle: String,
        toolDescription: String,
        topic: String,
        extraNotes: String,
        preferredModel: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val prompt = buildString {
            appendLine("Tool: $toolTitle ($toolDescription)")
            appendLine("Topic: $topic")
            if (extraNotes.isNotBlank()) appendLine("\nProvided notes / text:\n$extraNotes")
            appendLine("\nProduce a crisp, high-quality, exam-ready educational output.")
        }
        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                val res = referenceExplainer.runStudyToolFallback(toolTitle, topic, extraNotes)
                onChunk(res.text)
                res
            }
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) throw IllegalStateException("Empty study tool output.")
            AiReplyResult(text = text, modelUsed = modelName)
        }
    }

    suspend fun generateFlashcards(
        topic: String,
        subject: String,
        sourceNotes: String,
        count: Int = 6,
        preferredModel: String = "AUTO"
    ): List<GeneratedFlashcardDraft> {
        val prompt = buildString {
            appendLine("Generate $count active-recall flashcards for Subject: $subject, Topic: $topic.")
            if (sourceNotes.isNotBlank()) appendLine("Ground the cards in these notes:\n${sourceNotes.take(6000)}")
        }
        return runWithFallback(
            primary = primaryFlashcardModel,
            fallback = fallbackFlashcardModel,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                referenceExplainer.buildFlashcardsFallback(topic, subject, sourceNotes, count)
            }
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val json = JSONObject(buffer.toString())
            val arr = json.getJSONArray("cards")
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                GeneratedFlashcardDraft(
                    question = o.getString("question"),
                    answer = o.getString("answer"),
                    difficulty = o.optString("difficulty", "MEDIUM")
                )
            }
        }
    }

    suspend fun generateQuiz(
        topic: String,
        subject: String,
        sourceNotes: String,
        count: Int = 5,
        preferredModel: String = "AUTO"
    ): List<GeneratedQuizQuestion> {
        val prompt = buildString {
            appendLine("Generate $count rigorous multiple-choice questions for Subject: $subject, Topic: $topic.")
            appendLine("Each question must have exactly 4 plausible options, correctIndex 0..3, and a concise explanation.")
            if (sourceNotes.isNotBlank()) appendLine("Prioritize these notebook notes:\n${sourceNotes.take(7000)}")
        }
        return runWithFallback(
            primary = primaryQuizModel,
            fallback = fallbackQuizModel,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                referenceExplainer.buildQuizFallback(topic, subject, sourceNotes, count)
            }
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val json = JSONObject(buffer.toString())
            val arr = json.getJSONArray("questions")
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                val optsArr = o.getJSONArray("options")
                val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                GeneratedQuizQuestion(
                    question = o.getString("question"),
                    options = opts,
                    correctIndex = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = o.optString("explanation", "")
                )
            }
        }
    }

    suspend fun generateNotebookOverview(
        notebookTitle: String,
        sources: List<NotebookSource>,
        preferredModel: String = "AUTO"
    ): Pair<String, List<String>> {
        if (sources.isEmpty()) return referenceExplainer.buildNotebookOverviewFallback(notebookTitle, sources)
        val sourceBlock = sources.take(6).joinToString("\n\n") { "[${it.title}]\n${it.content.take(2200)}" }
        val overviewSchema = Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "2-3 sentence crisp Notebook overview"),
                "suggestedQuestions" to Schema.array(items = Schema.string(), description = "Exactly 3 concise student questions")
            )
        )
        val primary = createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, maxOutput = 1024, schema = overviewSchema)
        val fallback = createModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, maxOutput = 1024, schema = overviewSchema)
        val prompt = "Summarize this notebook \"$notebookTitle\" in 2-3 sentences and suggest 3 concise questions grounded in these sources:\n\n$sourceBlock"
        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = { referenceExplainer.buildNotebookOverviewFallback(notebookTitle, sources) }
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { buffer.append(it.text.orEmpty()) }
            val json = JSONObject(buffer.toString())
            val summary = json.optString("summary", "").trim()
            val qArr = json.optJSONArray("suggestedQuestions")
            val qs = buildList {
                if (qArr != null) {
                    for (i in 0 until qArr.length().coerceAtMost(3)) {
                        val q = qArr.optString(i).trim()
                        if (q.isNotBlank()) add(q)
                    }
                }
            }
            if (summary.isBlank()) throw IllegalStateException("Empty overview")
            summary to qs.ifEmpty { referenceExplainer.buildNotebookOverviewFallback(notebookTitle, sources).second }
        }
    }

    suspend fun fetchUrlAsSource(rawUrl: String): Result<Pair<String, String>> =
        referenceExplainer.fetchUrlAsSource(rawUrl)

    suspend fun summarizeTranscript(
        title: String,
        transcript: String,
        preferredModel: String = "AUTO"
    ): AiReplyResult {
        val prompt = "Summarize this YouTube lecture titled \"$title\" into crisp key takeaways, concepts, and revision bullets:\n\n${transcript.take(10000)}"
        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
            primaryName = MODEL_HYDROGEN,
            fallbackName = MODEL_FLASH_LITE,
            preferredModel = preferredModel,
            onQuotaOrOutage = {
                referenceExplainer.summarizeTranscriptFallback(title, transcript)
            }
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val text = buffer.toString().trim()
            if (text.isBlank()) throw IllegalStateException("Empty summary returned.")
            AiReplyResult(text = text, modelUsed = modelName)
        }
    }
}
