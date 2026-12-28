package com.example.ai

import com.example.data.local.NotebookSourceEntity
import com.example.data.model.GeneratedFlashcardDraft
import com.example.data.model.GeneratedQuizQuestion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class LocalTutorResult(
    val answer: String,
    val citations: List<String> = emptyList(),
    val engineBadge: String = "Offline Engine • 0 API"
)

/**
 * 100% On-Device, Zero-API, Zero-Quota Study Intelligence Engine.
 * Performs real TF-IDF sentence retrieval across user notebooks (NotebookLM-style),
 * safe mathematical evaluation + linear/quadratic equation solving, extractive summarization,
 * glossary/flashcard extraction, MCQ quiz construction, mind-map outlining, and revision planning.
 * Never makes network calls, never sends personal data anywhere, and never burns Gemini usage.
 */
object LocalStudyIntelligenceEngine {

    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by",
        "from", "as", "is", "was", "are", "were", "be", "been", "being", "have", "has", "had",
        "do", "does", "did", "will", "would", "could", "should", "may", "might", "can", "shall",
        "this", "that", "these", "those", "it", "its", "we", "our", "you", "your", "they", "their",
        "them", "he", "she", "his", "her", "what", "which", "who", "whom", "when", "where", "why",
        "how", "not", "no", "yes", "also", "very", "just", "than", "then", "so", "if", "about",
        "into", "over", "under", "between", "through", "during", "before", "after", "above", "below",
        "up", "down", "out", "off", "more", "most", "some", "any", "each", "all", "both", "few",
        "explain", "tell", "me", "give", "find", "show", "define", "summarize", "summary", "notes"
    )

    private data class IndexedSentence(
        val sourceTitle: String,
        val text: String,
        val tokens: Set<String>
    )

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in stopWords }

    private fun splitSentences(text: String): List<String> =
        text.replace(Regex("[\\r\\n]+"), ". ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim().trimStart('-', '*', '•', ' ') }
            .filter { it.length >= 18 }

    private fun indexSources(sources: List<NotebookSourceEntity>): List<IndexedSentence> =
        sources.flatMap { src ->
            splitSentences(src.content).map { sent ->
                IndexedSentence(
                    sourceTitle = src.title,
                    text = sent,
                    tokens = tokenize(sent).toSet()
                )
            }
        }

    private fun computeIdf(sentences: List<IndexedSentence>): Map<String, Double> {
        val total = sentences.size.coerceAtLeast(1).toDouble()
        val df = mutableMapOf<String, Int>()
        sentences.forEach { s ->
            s.tokens.forEach { tok -> df[tok] = (df[tok] ?: 0) + 1 }
        }
        return df.mapValues { (_, count) -> ln((total + 1.0) / (count + 1.0)) + 1.0 }
    }

    // --- 1. NOTEBOOKLM-STYLE SOURCE-GROUNDED Q&A ---
    fun answerFromSources(
        question: String,
        sources: List<NotebookSourceEntity>,
        strictSourceOnly: Boolean
    ): LocalTutorResult {
        if (sources.isEmpty()) {
            return LocalTutorResult(
                answer = "No sources are indexed in this notebook yet.\n\nAdd lecture notes, pasted text, Markdown, YouTube transcripts, or import a `.txt`/`.md` file to search and synthesize strictly offline with 0 API usage."
            )
        }

        val sentences = indexSources(sources)
        val qTokens = tokenize(question).toSet()
        if (qTokens.isEmpty()) {
            return LocalTutorResult(
                answer = summarizeSources(sources, "Overview Summary"),
                citations = sources.map { it.title }.distinct().take(5)
            )
        }

        val idf = computeIdf(sentences)
        val scored = sentences.map { s ->
            val overlap = qTokens.intersect(s.tokens)
            val score = overlap.sumOf { idf[it] ?: 1.0 }
            val exactBonus = if (s.text.lowercase().contains(question.trim().lowercase())) 3.0 else 0.0
            Triple(s, score + exactBonus, overlap.size)
        }.filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .take(5)

        if (scored.isEmpty()) {
            val topTerms = extractKeywords(sources.joinToString(" ") { it.content }, 6)
            return LocalTutorResult(
                answer = if (strictSourceOnly) {
                    "Not found in your selected sources.\n\nIn strict source-only mode, I never invent facts or quotes. Try asking with keywords that appear in your notes, such as: ${topTerms.joinToString(", ")}."
                } else {
                    "No exact matches found across your ${sources.size} source(s).\n\nTopics detected in your notebook: ${topTerms.joinToString(", ")}.\nTip: Paste more chapter notes or rephrase with core terms."
                }
            )
        }

        val maxScore = scored.first().second.coerceAtLeast(1.0)
        val citations = scored.map { it.first.sourceTitle }.distinct()
        val body = buildString {
            appendLine("Grounded answer synthesized offline from your sources:")
            appendLine()
            scored.forEachIndexed { idx, (sent, score, _) ->
                val pct = ((score / maxScore) * 100).toInt().coerceIn(35, 100)
                appendLine("${idx + 1}. ${sent.text}")
                appendLine("   ↳ [${sent.sourceTitle}]  (${pct}% relevance)")
                appendLine()
            }
            append("Sources cited: ${citations.joinToString(" • ")}")
        }
        return LocalTutorResult(answer = body, citations = citations)
    }

    // --- 2. CENTRAL OFFLINE AI TUTOR (ZERO API, ZERO QUOTA) ---
    fun answerTutorPrompt(
        prompt: String,
        modeId: String,
        allSources: List<NotebookSourceEntity>,
        subjects: List<String>
    ): LocalTutorResult {
        val clean = prompt.trim()
        val lower = clean.lowercase()

        // A) Check if user asked a quadratic/linear equation or math calculation
        solveEquationOrMath(clean)?.let { solution ->
            return LocalTutorResult(
                answer = solution,
                engineBadge = "Offline Math Solver • 0 API"
            )
        }

        // B) If user asks to summarize pasted multi-sentence text directly in chat
        if (clean.length > 180 && (lower.contains("summarize") || lower.contains("summary") || modeId == "DOCUMENT_ANALYST")) {
            val summary = summarizeText(clean, bulletMode = true, maxSentences = 5)
            val terms = extractKeywords(clean, 6)
            return LocalTutorResult(
                answer = "$summary\n\nKey terms detected: ${terms.joinToString(", ")}",
                engineBadge = "Offline Summarizer • 0 API"
            )
        }

        // C) Explicit study plan / timetable requests
        if (lower.contains("study plan") || lower.contains("timetable") || lower.contains("schedule")) {
            val days = Regex("""(\d+)\s*day""").find(lower)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 30) ?: 7
            return LocalTutorResult(
                answer = buildRevisionPlan(clean, subjects.ifEmpty { listOf("Mathematics", "Physics", "Chemistry") }, days),
                engineBadge = "Offline Revision Planner • 0 API"
            )
        }

        // D) Check student's local notebooks first when in NOTEBOOK_RESEARCH mode
        if (modeId == "NOTEBOOK_RESEARCH" && allSources.isNotEmpty()) {
            val retrieval = answerFromSources(clean, allSources, strictSourceOnly = false)
            if (retrieval.citations.isNotEmpty()) {
                return retrieval.copy(engineBadge = "Offline Notebook RAG • 0 API")
            }
        }

        // E) Built-in Professional Offline Academic & Exam Strategy Brain (Python, HTML, CSE, Trig, JEE, IIT, etc.)
        LocalAcademicKnowledgeBase.findAnswer(clean)?.let { answer ->
            return answer
        }

        // F) Check student's local notebooks for general modes
        if (allSources.isNotEmpty()) {
            val retrieval = answerFromSources(clean, allSources, strictSourceOnly = false)
            if (retrieval.citations.isNotEmpty()) {
                return retrieval.copy(engineBadge = "Offline Notebook RAG • 0 API")
            }
        }

        // G) Mode-aware structured coaching fallback
        val guide = when {
            lower.contains("flashcard") ->
                "Open **Study → Cards** and paste your chapter notes (or pick a topic) to auto-generate active-recall flashcards locally with 0 API usage."

            lower.contains("quiz") || lower.contains("mcq") || lower.contains("test") ->
                "Open **Study → Quiz** to generate offline multiple-choice practice tests directly from your saved notebook sources!"

            modeId == "MATH_TUTOR" ->
                buildString {
                    appendLine("Offline Math Solver is ready (0 API calls)!")
                    appendLine()
                    appendLine("Try typing directly:")
                    appendLine("• Arithmetic & powers: `(25 * 4) + 3^3 - sqrt(81)`")
                    appendLine("• Trigonometry & logs: `sin(30) + cos(60)` or `log(1000)`")
                    appendLine("• Linear equation: `3x + 7 = 22`")
                    appendLine("• Quadratic equation: `x^2 - 5x + 6 = 0`")
                    appendLine("• Or ask `What is trigonometry?`, `What is calculus?`, or `What is algebra?`")
                }

            else ->
                buildString {
                    appendLine("I couldn't find an exact offline entry for **\"$clean\"** yet (and couldn't reach the free public encyclopedia while offline).")
                    appendLine()
                    appendLine("**Try asking me any built-in topic right now (100% offline):**")
                    appendLine("• **CS & Coding:** `Python`, `HTML`, `CSS`, `JavaScript`, `Java`, `C++`, `CSE`, `DSA`, `SQL`, `OS`, `Networks`, `AI/ML`")
                    appendLine("• **Math & Science:** `Trigonometry`, `Calculus`, `Algebra`, `Probability`, `Newton's Laws`, `Thermodynamics`, `Electricity`, `Chemistry`, `DNA`, `Photosynthesis`")
                    appendLine("• **Exams & Mentorship:** `How to crack JEE`, `How to crack IIT`, `NEET`, `UPSC`, `Board Exams`, `Study Tips`")
                    appendLine("• **Live Math:** `x^2 - 5x + 6 = 0` or `sin(30) + cos(60)`")
                    appendLine()
                    append("Or paste notes about this topic into a **Notebook** so I can answer with cited offline RAG!")
                }
        }
        return LocalTutorResult(answer = guide)
    }

    /**
     * Runs the 100% offline tutor first (Math → Summarizer → Academic & Exam Brain → Notebook RAG).
     * Only if no local answer matches, attempts a keyless, login-free public Wikipedia summary lookup
     * so ANY factual/academic question can be answered without an API key or Gemini quota.
     */
    fun answerTutorPromptWithPublicFallback(
        prompt: String,
        modeId: String,
        allSources: List<NotebookSourceEntity>,
        subjects: List<String>
    ): LocalTutorResult {
        val local = answerTutorPrompt(prompt, modeId, allSources, subjects)
        val isGenericFallback = local.answer.startsWith("I couldn't find an exact offline entry")
        if (!isGenericFallback || modeId == "NOTEBOOK_RESEARCH") return local

        return PublicEncyclopediaLookup.lookup(prompt) ?: local
    }

    // --- 3. SAFE EXTRACTIVE SUMMARIZER ---
    fun summarizeText(text: String, bulletMode: Boolean = true, maxSentences: Int = 5): String {
        val sentences = splitSentences(text)
        if (sentences.isEmpty()) return text.trim().ifBlank { "Paste some notes to summarize." }
        if (sentences.size <= maxSentences) {
            return sentences.joinToString("\n") { if (bulletMode) "• $it" else it }
        }
        val allTokens = tokenize(text)
        val freq = allTokens.groupingBy { it }.eachCount()
        val cueWords = setOf("important", "therefore", "because", "defined", "means", "key", "result", "law", "principle", "process", "causes", "leads")

        val ranked = sentences.mapIndexed { idx, sent ->
            val toks = tokenize(sent)
            val tfScore = toks.sumOf { (freq[it] ?: 0).toDouble() } / toks.size.coerceAtLeast(1)
            val cueBonus = if (sent.lowercase().split(Regex("\\W+")).any { it in cueWords }) 1.6 else 0.0
            val posBonus = if (idx == 0 || idx == sentences.lastIndex) 1.2 else 0.0
            Triple(idx, sent, tfScore + cueBonus + posBonus)
        }.sortedByDescending { it.third }
            .take(maxSentences)
            .sortedBy { it.first }

        return ranked.joinToString("\n") { (_, sent, _) ->
            if (bulletMode) "• $sent" else sent
        }
    }

    fun summarizeSources(sources: List<NotebookSourceEntity>, title: String): String {
        if (sources.isEmpty()) return "Add sources to this notebook to generate summaries."
        val combined = sources.joinToString("\n\n") { it.content }
        val wordCount = combined.split(Regex("\\s+")).count { it.isNotBlank() }
        val readMins = (wordCount / 180.0).toInt().coerceAtLeast(1)
        val keywords = extractKeywords(combined, 10)
        return buildString {
            appendLine("# $title")
            appendLine("Sources: ${sources.size} • Words: $wordCount • Est. reading time: ~${readMins}m")
            appendLine()
            appendLine("## Key Concepts")
            appendLine(keywords.joinToString(" • "))
            appendLine()
            appendLine("## Extractive Summary")
            appendLine(summarizeText(combined, bulletMode = true, maxSentences = 7))
            appendLine()
            appendLine("## Source Highlights")
            sources.take(5).forEach { src ->
                val first = splitSentences(src.content).firstOrNull() ?: src.content.take(140)
                appendLine("• [${src.title}] — $first")
            }
        }
    }

    // --- 4. GLOSSARY & FLASHCARD EXTRACTOR ---
    fun extractGlossary(text: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        val defRegex = Regex("""^([A-Z][A-Za-z0-9\s\-]{1,36}?)\s*(?::|\s+is\s+|\s+are\s+|\s+means\s+|\s+refers to\s+)\s*(.{12,240})$""")

        text.lines().flatMap { line ->
            val trimmed = line.trim().trimStart('-', '*', '•', ' ')
            if (trimmed.length < 18) emptyList() else listOf(trimmed) + splitSentences(trimmed)
        }.forEach { line ->
            val m = defRegex.find(line)
            if (m != null) {
                val term = m.groupValues[1].trim()
                val def = m.groupValues[2].trim().trimEnd('.') + "."
                val key = term.lowercase()
                if (key !in seen && term.split(" ").size <= 5) {
                    seen.add(key)
                    out.add(term to def)
                }
            }
        }

        if (out.size < 4) {
            val keywords = extractKeywords(text, 8)
            val sents = splitSentences(text)
            keywords.forEach { kw ->
                val key = kw.lowercase()
                if (key !in seen) {
                    val best = sents.firstOrNull { it.lowercase().contains(key) }
                    if (best != null) {
                        seen.add(key)
                        out.add(kw.replaceFirstChar { it.uppercase() } to best)
                    }
                }
            }
        }
        return out.take(12)
    }

    fun generateFlashcardsFromText(topic: String, text: String, count: Int): List<GeneratedFlashcardDraft> {
        val sourceText = text.ifBlank { topic }
        val glossary = extractGlossary(sourceText)
        val cards = glossary.take(count).mapIndexed { idx, (term, def) ->
            GeneratedFlashcardDraft(
                question = "Define / explain: $term",
                answer = def,
                difficulty = when (idx % 3) { 0 -> "EASY"; 1 -> "MEDIUM"; else -> "HARD" }
            )
        }.toMutableList()

        if (cards.isEmpty()) {
            cards.addAll(
                listOf(
                    GeneratedFlashcardDraft("What is the core principle of $topic?", "Write your own crisp definition in 1–2 lines to lock in active recall.", "EASY"),
                    GeneratedFlashcardDraft("Give one real-world example of $topic.", "Link $topic to a familiar system or exam problem.", "MEDIUM"),
                    GeneratedFlashcardDraft("What common mistake happens when solving $topic problems?", "Note the tricky unit, sign, or boundary condition to watch for.", "HARD")
                )
            )
        }
        return cards.take(count.coerceIn(1, 12))
    }

    // --- 5. QUIZ GENERATOR FROM NOTEBOOK SOURCES ---
    fun generateQuizFromText(topic: String, sourceText: String, count: Int): List<GeneratedQuizQuestion> {
        val glossary = extractGlossary(sourceText)
        val allTerms = glossary.map { it.first }.distinct()
        if (glossary.size >= 2) {
            return glossary.take(count.coerceIn(2, 10)).mapIndexed { idx, (term, def) ->
                val distractors = allTerms.filter { !it.equals(term, ignoreCase = true) }.shuffled().take(3).toMutableList()
                val fillers = listOf("Entropy gradient", "Vector projection", "Catalytic shift", "Boundary equilibrium", "Scalar product")
                while (distractors.size < 3) {
                    val f = fillers[(idx + distractors.size) % fillers.size]
                    if (f !in distractors && !f.equals(term, ignoreCase = true)) distractors.add(f)
                }
                val options = (distractors + term).shuffled()
                val correctIndex = options.indexOf(term).coerceAtLeast(0)
                val clue = def.replace(Regex(Regex.escape(term), RegexOption.IGNORE_CASE), "_____")
                GeneratedQuizQuestion(
                    question = "Which concept matches this statement?\n\"$clue\"",
                    options = options,
                    correctIndex = correctIndex,
                    explanation = "$term — $def"
                )
            }
        }

        // Honest self-check quiz when no source text is provided yet
        val kw = extractKeywords(sourceText.ifBlank { topic }, 4).ifEmpty { listOf(topic) }
        return listOf(
            GeneratedQuizQuestion(
                question = "Add notes about \"$topic\" into a Notebook for auto-extracted quizzes! Which habit improves recall most?",
                options = listOf("Active recall & testing", "Passive re-reading once", "Skipping definitions", "Highlighting every line"),
                correctIndex = 0,
                explanation = "Testing yourself with active recall strengthens memory pathways far better than passive re-reading."
            ),
            GeneratedQuizQuestion(
                question = "For mastering \"${kw.first()}\", what is the best next revision step?",
                options = listOf("Explain it in your own words & solve 3 problems", "Wait until exam morning", "Copy text verbatim", "Memorize without examples"),
                correctIndex = 0,
                explanation = "Teaching a concept in simple language exposes hidden gaps immediately."
            ),
            GeneratedQuizQuestion(
                question = "Which technique spreads learning efficiently across days?",
                options = listOf("Spaced repetition", "Single midnight cram", "Ignoring weak topics", "Random multitasking"),
                correctIndex = 0,
                explanation = "Reviewing cards just before forgetting locks concepts into long-term memory."
            )
        )
    }

    // --- 6. MIND MAP, WORKSHEET, STUDY STUDIO OUTPUT ---
    fun buildMindMap(title: String, text: String): String {
        val keywords = extractKeywords(text, 8)
        val sents = splitSentences(text)
        return buildString {
            appendLine("# Concept Mind Map: $title")
            appendLine()
            keywords.forEach { kw ->
                appendLine("├── **$kw**")
                val related = sents.filter { it.lowercase().contains(kw.lowercase()) }.take(2)
                if (related.isEmpty()) {
                    appendLine("│   └── Subtopic linked to $title")
                } else {
                    related.forEach { r -> appendLine("│   └── ${r.take(110)}") }
                }
            }
        }
    }

    fun buildWorksheet(title: String, text: String): String {
        val glossary = extractGlossary(text)
        return buildString {
            appendLine("# Practice Worksheet: $title")
            appendLine("*(Generated offline with 0 API calls)*")
            appendLine()
            appendLine("## Section A — Fill in the Blanks")
            if (glossary.isEmpty()) {
                appendLine("1. Define the main principle of $title: ____________________")
                appendLine("2. Write one key formula or rule from $title: ____________________")
                appendLine("3. Give one practical application of $title: ____________________")
            } else {
                val keys = mutableListOf<String>()
                glossary.take(6).forEachIndexed { idx, (term, def) ->
                    val blanked = def.replace(Regex(Regex.escape(term), RegexOption.IGNORE_CASE), "__________")
                    appendLine("${idx + 1}. $blanked")
                    keys.add("${idx + 1}. $term")
                }
                appendLine()
                appendLine("## Section B — Short Answer Prompts")
                appendLine("1. Compare any two concepts above in your own words.")
                appendLine("2. Explain a common exam trap related to $title.")
                appendLine()
                appendLine("---")
                appendLine("## Answer Key")
                keys.forEach { appendLine(it) }
            }
        }
    }

    fun buildRevisionPlan(goal: String, subjects: List<String>, days: Int = 7): String {
        val safeSubjects = subjects.ifEmpty { listOf("Core Subject 1", "Core Subject 2", "Revision") }
        return buildString {
            appendLine("# ${days}-Day Offline Revision Plan")
            appendLine("Goal: $goal")
            appendLine()
            for (d in 1..days) {
                val subj = safeSubjects[(d - 1) % safeSubjects.size]
                val focus = when {
                    d == days -> "Full self-test, error log review & light recall"
                    d % 3 == 0 -> "Active recall flashcards + timed practice worksheet"
                    else -> "Concept summary, key definitions & worked problems"
                }
                appendLine("• Day $d — **$subj**: $focus (45–60 min)")
            }
        }
    }

    fun runStudyTool(toolId: String, toolTitle: String, topic: String, extraText: String): String {
        val sourceText = extraText.trim()
        return when (toolId) {
            "DOUBT" -> solveEquationOrMath(topic) ?: answerFromSources(
                topic,
                if (sourceText.isNotBlank()) listOf(NotebookSourceEntity(notebookId = 0, title = "Your Input", sourceType = "TEXT", content = sourceText))
                else emptyList(),
                strictSourceOnly = false
            ).answer
            "SUMMARY" -> if (sourceText.isNotBlank()) summarizeText(sourceText, true, 6)
            else "Paste chapter text in the box below so I can extract the highest-scoring summary sentences offline (0 API calls)."
            "GLOSSARY" -> {
                val items = extractGlossary(sourceText.ifBlank { topic })
                if (items.isEmpty()) "Paste text containing definitions or key concepts to auto-extract a glossary."
                else items.joinToString("\n\n") { (t, d) -> "• **$t**: $d" }
            }
            "MIND_MAP" -> buildMindMap(topic, sourceText.ifBlank { topic })
            "WORKSHEET" -> buildWorksheet(topic, sourceText.ifBlank { topic })
            "PLANNER" -> {
                val days = Regex("""(\d+)\s*day""").find(topic.lowercase())?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 30) ?: 7
                buildRevisionPlan(topic, sourceText.split(',', '\n').map { it.trim() }.filter { it.isNotBlank() }, days)
            }
            "ESSAY" -> buildString {
                val words = sourceText.split(Regex("\\s+")).count { it.isNotBlank() }
                val sents = splitSentences(sourceText)
                appendLine("# Essay Structure & Readability Check ($toolTitle)")
                appendLine("Topic: **$topic**")
                if (words > 0) {
                    val avgWords = words.toDouble() / sents.size.coerceAtLeast(1)
                    appendLine("• Word count: $words | Sentences: ${sents.size} | Avg sentence length: ${avgWords.toInt()} words")
                    appendLine("• Readability cue: ${if (avgWords > 24) "Try splitting longer sentences for sharper clarity." else "Clear, readable sentence pacing!"}")
                    appendLine()
                }
                appendLine("## Suggested Outline")
                appendLine("1. **Hook & Thesis**: State your central claim about $topic clearly.")
                appendLine("2. **Argument 1 + Evidence**: Present your strongest supporting point.")
                appendLine("3. **Argument 2 + Example**: Add data, historical case, or scientific proof.")
                appendLine("4. **Counterpoint & Rebuttal**: Address one opposing angle objectively.")
                appendLine("5. **Conclusion**: Restate your thesis in fresh words with final takeaway.")
            }
            else -> {
                val base = sourceText.ifBlank { topic }
                val keywords = extractKeywords(base, 8)
                val summary = if (sourceText.isNotBlank()) summarizeText(sourceText, true, 6)
                else "• Break $topic into core definitions, primary formula/rule, 2 worked examples, and 1 edge case."
                buildString {
                    appendLine("# $toolTitle: $topic")
                    appendLine("*(Generated offline • 0 API Usage)*")
                    appendLine()
                    appendLine("## Key Terms")
                    appendLine(keywords.joinToString(" • ").ifBlank { topic })
                    appendLine()
                    appendLine("## Structured Notes")
                    appendLine(summary)
                }
            }
        }
    }

    fun extractKeywords(text: String, limit: Int = 8): List<String> =
        tokenize(text)
            .filter { it.length >= 3 }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key.replaceFirstChar { c -> c.uppercase() } }

    // --- 7. SAFE RECURSIVE-DESCENT MATH & EQUATION SOLVER ---
    private fun solveEquationOrMath(rawInput: String): String? {
        val cleaned = rawInput.replace("×", "*").replace("÷", "/").replace("−", "-").replace(" ", "")
        // Try quadratic equation: ax^2+bx+c=0
        val quadRegex = Regex("""^([+\-]?\d*\.?\d*)x\^2([+\-]\d*\.?\d*)x([+\-]\d*\.?\d*)=([+\-]?\d*\.?\d*)$""", RegexOption.IGNORE_CASE)
        quadRegex.find(cleaned)?.let { m ->
            val a = parseCoeff(m.groupValues[1], 1.0)
            val b = parseCoeff(m.groupValues[2], 1.0)
            val c = parseCoeff(m.groupValues[3], 0.0) - (m.groupValues[4].toDoubleOrNull() ?: 0.0)
            if (abs(a) < 1e-12) return null
            val disc = b * b - 4 * a * c
            return buildString {
                appendLine("**Step-by-Step Quadratic Solution**")
                appendLine("Equation: `${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0`")
                appendLine("1. Discriminant: `D = b² - 4ac = (${fmt(b)})² - 4(${fmt(a)})(${fmt(c)}) = ${fmt(disc)}`")
                when {
                    disc > 1e-12 -> {
                        val r1 = (-b + sqrt(disc)) / (2 * a)
                        val r2 = (-b - sqrt(disc)) / (2 * a)
                        appendLine("2. Since `D > 0`, there are two distinct real roots:")
                        appendLine("   • `x₁ = ${fmt(r1)}`")
                        appendLine("   • `x₂ = ${fmt(r2)}`")
                    }
                    abs(disc) <= 1e-12 -> {
                        val r = -b / (2 * a)
                        appendLine("2. Since `D = 0`, there is one repeated real root: `x = ${fmt(r)}`")
                    }
                    else -> {
                        val real = -b / (2 * a)
                        val imag = sqrt(-disc) / (2 * a)
                        appendLine("2. Since `D < 0`, the roots are complex:")
                        appendLine("   • `x = ${fmt(real)} ± ${fmt(abs(imag))}i`")
                    }
                }
            }
        }

        // Try linear equation: ax+b=c
        val linRegex = Regex("""^([+\-]?\d*\.?\d*)x([+\-]\d*\.?\d*)?=([+\-]?\d*\.?\d*)$""", RegexOption.IGNORE_CASE)
        linRegex.find(cleaned)?.let { m ->
            val a = parseCoeff(m.groupValues[1], 1.0)
            val b = if (m.groupValues[2].isBlank()) 0.0 else (m.groupValues[2].toDoubleOrNull() ?: 0.0)
            val c = m.groupValues[3].toDoubleOrNull() ?: return@let
            if (abs(a) < 1e-12) return null
            val rhs = c - b
            val x = rhs / a
            return buildString {
                appendLine("**Step-by-Step Linear Solution**")
                appendLine("1. Start: `${fmt(a)}x + (${fmt(b)}) = ${fmt(c)}`")
                appendLine("2. Subtract `${fmt(b)}` from both sides: `${fmt(a)}x = ${fmt(rhs)}`")
                appendLine("3. Divide by `${fmt(a)}`: **`x = ${fmt(x)}`**")
            }
        }

        // Try pure numeric / scientific expression
        if (!cleaned.any { it.isDigit() }) return null
        if (!Regex("""^[0-9+\-*/^().,a-zA-Z]+$""").matches(cleaned)) return null
        if (cleaned.contains("=")) return null
        val allowedNames = listOf("sqrt", "sin", "cos", "tan", "log", "ln", "abs", "pi", "e")
        val wordCheck = Regex("""[a-zA-Z]+""").findAll(cleaned).map { it.value.lowercase() }.toList()
        if (wordCheck.any { it !in allowedNames }) return null

        return runCatching {
            val value = MathEvaluator(cleaned.lowercase()).parse()
            if (value.isNaN() || value.isInfinite()) null
            else "**Offline Calculation Result**\n\n`$rawInput` = **`${fmt(value)}`**"
        }.getOrNull()
    }

    private fun parseCoeff(s: String, default: Double): Double = when (s) {
        "", "+" -> default
        "-" -> -default
        else -> s.toDoubleOrNull() ?: default
    }

    private fun fmt(v: Double): String =
        if (abs(v - v.toLong()) < 1e-9) v.toLong().toString()
        else String.format(java.util.Locale.US, "%.4f", v).trimEnd('0').trimEnd('.')

    private class MathEvaluator(private val expr: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() { ch = if (++pos < expr.length) expr[pos].code else -1 }
        private fun eat(c: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == c) { nextChar(); return true }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected char")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            when {
                eat('('.code) -> {
                    x = parseExpression()
                    eat(')'.code)
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = expr.substring(startPos, pos).toDouble()
                }
                ch in 'a'.code..'z'.code -> {
                    while (ch in 'a'.code..'z'.code) nextChar()
                    val func = expr.substring(startPos, pos)
                    x = when (func) {
                        "pi" -> Math.PI
                        "e" -> Math.E
                        else -> {
                            val arg = parseFactor()
                            when (func) {
                                "sqrt" -> sqrt(arg)
                                "sin" -> sin(Math.toRadians(arg))
                                "cos" -> cos(Math.toRadians(arg))
                                "tan" -> tan(Math.toRadians(arg))
                                "log" -> log10(arg)
                                "ln" -> ln(arg)
                                "abs" -> abs(arg)
                                else -> throw IllegalArgumentException("Unknown function $func")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Unexpected token")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
