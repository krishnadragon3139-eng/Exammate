package com.example.ai

import com.example.data.model.GeneratedFlashcardDraft
import com.example.data.model.GeneratedQuizQuestion
import com.example.data.model.NotebookSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Keyless, multi-source educational Reference Explainer used automatically when
 * Gemini cloud models reach rate limits, quota exhaustion, or temporary outages.
 *
 * Fetches full-text encyclopedia prose and structured facts directly from open
 * reference APIs (Wikipedia Action API, DuckDuckGo Instant Answer API, and
 * Free Dictionary API) and formats them into clear, student-ready Markdown
 * explainer answers rather than raw link lists.
 */
class WebReferenceExplainer {

    companion object {
        private const val USER_AGENT = "ExamMate/1.0 (Android Study App; Educational Reference)"
        private const val WIKI_API = "https://en.wikipedia.org/w/api.php"
        private const val DDG_API = "https://api.duckduckgo.com/"
        private const val DICT_API = "https://api.dictionaryapi.dev/api/v2/entries/en/"

        const val LABEL_MATH = "Math Solver"
        const val LABEL_FALLBACK = "Reference Fallback · Install Release APK for Gemini"
        const val LABEL_WIKIPEDIA = "Reference Fallback · Wikipedia"
        const val LABEL_DDG = "Reference Fallback · DuckDuckGo"
        const val LABEL_DICT = "Reference Fallback · Dictionary"
        const val LABEL_WIKI_DICT = "Reference Fallback · Wikipedia"
        const val LABEL_NOTEBOOK = "Notebook Source Synthesis"

        private val GREETING_REGEX = Regex(
            "^(?:hi+|hello+|hey+|hlo+|yo+|hola|namaste|sup|good\\s+(?:morning|afternoon|evening|night)|how\\s+are\\s+you(?:\\s+doing)?|what'?s\\s+up|who\\s+are\\s+you|what\\s+can\\s+you\\s+do|help|thanks?|thank\\s+you|ok(?:ay)?|bye|test)\\s*[!?.]*$",
            RegexOption.IGNORE_CASE
        )

        private val CODE_REQUEST_REGEX = Regex(
            "\\b(?:code|program|script|snippet|example|boilerplate|template|syntax|write|create|build|make|give me|show me)\\b",
            RegexOption.IGNORE_CASE
        )

        private val EDUCATIONAL_ALIASES = mapOf(
            "python" to "Python (programming language)",
            "java" to "Java (programming language)",
            "c" to "C (programming language)",
            "cpp" to "C++",
            "c++" to "C++",
            "c#" to "C Sharp (programming language)",
            "csharp" to "C Sharp (programming language)",
            "js" to "JavaScript",
            "javascript" to "JavaScript",
            "ts" to "TypeScript",
            "typescript" to "TypeScript",
            "html" to "HTML",
            "css" to "CSS",
            "sql" to "SQL",
            "go" to "Go (programming language)",
            "golang" to "Go (programming language)",
            "rust" to "Rust (programming language)",
            "swift" to "Swift (programming language)",
            "kotlin" to "Kotlin (programming language)",
            "react" to "React (software)",
            "node" to "Node.js",
            "nodejs" to "Node.js",
            "dbms" to "Database",
            "os" to "Operating system",
            "oop" to "Object-oriented programming",
            "ai" to "Artificial intelligence",
            "ml" to "Machine learning"
        )

        private val ENTERTAINMENT_NOISE_TERMS = listOf(
            "single by", "song by", "song written by", "rock band", "pop band",
            "comedy troupe", "sketch comedy", "studio album", "music video",
            "television series", "tv series", "soundtrack", "lyrics", "fictional character",
            "american film", "british film", "horror film", "comedy film", "discography",
            "band formed", "released as a single", "double a-side"
        )

        private val ENTERTAINMENT_QUERY_TERMS = setOf(
            "song", "music", "band", "album", "singer", "movie", "film",
            "tv", "show", "series", "comedy", "monty", "lyrics", "actor", "game"
        )

        private val EXCLUDED_SECTIONS = setOf(
            "see also", "references", "external links", "further reading",
            "notes", "bibliography", "citations", "sources", "gallery",
            "footnotes", "works cited", "navigation", "attributes"
        )

        private val STOP_WORDS = setOf(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
            "in", "on", "at", "to", "for", "of", "with", "by", "from", "as",
            "about", "into", "through", "during", "before", "after", "above",
            "below", "and", "or", "but", "if", "because", "while", "this",
            "that", "these", "those", "it", "its", "they", "them", "their",
            "what", "which", "who", "whom", "whose", "when", "where", "why",
            "how", "can", "could", "should", "would", "do", "does", "did",
            "have", "has", "had", "will", "shall", "may", "might", "must",
            "me", "my", "you", "your", "please", "explain", "tell", "describe",
            "define", "give", "show", "write", "make", "simple", "easy",
            "words", "detail", "detailed", "exam", "exams", "notes", "summary",
            "answer", "question", "help", "understand", "short", "brief",
            "meaning", "mean", "called", "know", "like", "tutor", "step"
        )

        private val CONVERSATIONAL_PREFIX = Regex(
            "^(?:hey|hi|hello|please|can you|could you|would you|i want to know|tell me|explain to me|explain|describe|define|give me an overview of|give me|what is the meaning of|what does|what is|what are|what was|what were|who is|who was|who are|where is|when did|when was|why is|why are|why do|why does|how does|how do|how did|how is|how are|how to)\\s+",
            RegexOption.IGNORE_CASE
        )

        private val CONVERSATIONAL_SUFFIX = Regex(
            "\\s+(?:in simple words|in short|in detail|in english|for exams?|for beginners?|step by step|with examples?|like a tutor|clearly|briefly|please|mean|basics|fundamentals|overview|introduction)\\s*[?.!]*$",
            RegexOption.IGNORE_CASE
        )

        private val COMPARISON_REGEX = Regex(
            "^(?:difference(?:s)? between|compare|distinguish between)\\s+(.+?)\\s+(?:and|vs\\.?|versus)\\s+(.+?)\\s*[?.!]*$",
            RegexOption.IGNORE_CASE
        )

        private val VS_REGEX = Regex(
            "^(.+?)\\s+(?:vs\\.?|versus)\\s+(.+?)\\s*[?.!]*$",
            RegexOption.IGNORE_CASE
        )

        private val DEFINE_REGEX = Regex(
            "^(?:define|definition of|meaning of|what does|what is the meaning of)\\s+([A-Za-z][A-Za-z\\-']{1,32})(?:\\s+mean)?\\s*[?.!]*$",
            RegexOption.IGNORE_CASE
        )
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private data class WikiSearchHit(val title: String, val snippet: String)

    private data class WikiSection(val heading: String, val content: String)

    private data class WikiArticle(
        val title: String,
        val description: String,
        val intro: String,
        val sections: List<WikiSection>,
        val relatedTitles: List<String>
    )

    private data class DictEntry(
        val word: String,
        val phonetic: String,
        val meanings: List<Pair<String, List<String>>>,
        val example: String?,
        val synonyms: List<String>
    )

    suspend fun explainQuery(
        rawQuery: String,
        sourcesContext: List<NotebookSource> = emptyList()
    ): AiReplyResult {
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return AiReplyResult(
                text = "Please type a topic, concept, or question to explain.",
                modelUsed = LABEL_WIKIPEDIA
            )
        }

        // 0. Instant greeting & small-talk handler (never search Wikipedia for "hi"!)
        if (GREETING_REGEX.matches(query)) {
            return AiReplyResult(
                text = buildGreetingReply(query),
                modelUsed = LABEL_FALLBACK
            )
        }

        // 1. Check for math problems first for crisp step-by-step solutions
        MathStepSolver.trySolve(query)?.let { mathMd ->
            return AiReplyResult(text = mathMd, modelUsed = LABEL_MATH)
        }

        // 2. If notebook sources are attached, blend/extract relevant source facts first
        if (sourcesContext.isNotEmpty()) {
            val ranked = rankSentences(query, sourcesContext)
            if (ranked.isNotEmpty() && ranked.first().score >= 2) {
                return buildSourceExplainer(
                    question = query,
                    sources = sourcesContext,
                    strictSourceOnly = false
                )
            }
        }

        // 2b. If user specifically asked for code, return working starter code directly
        tryBuildCodeHelp(query)?.let { codeMd ->
            return AiReplyResult(text = codeMd, modelUsed = LABEL_FALLBACK)
        }

        return withContext(Dispatchers.IO) {
            try {
                // 3. Explicit comparison query ("difference between X and Y" / "X vs Y")
                val cleanedForCmp = query.trim().removeSuffix("?")
                val cmpMatch = COMPARISON_REGEX.matchEntire(cleanedForCmp)
                    ?: VS_REGEX.matchEntire(cleanedForCmp)
                if (cmpMatch != null) {
                    val left = disambiguateAcademicTopic(cleanTopic(cmpMatch.groupValues[1]), query)
                    val right = disambiguateAcademicTopic(cleanTopic(cmpMatch.groupValues[2]), query)
                    if (left.isNotBlank() && right.isNotBlank()) {
                        val artA = fetchBestWikiArticle(left, query)
                        val artB = fetchBestWikiArticle(right, query)
                        if (artA != null && artB != null) {
                            return@withContext AiReplyResult(
                                text = formatComparisonExplainer(artA, artB),
                                modelUsed = LABEL_WIKIPEDIA
                            )
                        }
                    }
                }

                // 4. Explicit definition query ("define mitosis" / "meaning of ubiquitous")
                val defineMatch = DEFINE_REGEX.matchEntire(query.trim())
                val dictEntry = defineMatch?.let { fetchDictionary(it.groupValues[1]) }

                val coreTopic = disambiguateAcademicTopic(cleanTopic(query), query)
                val questionKeywords = extractKeywords(query)

                // 5. Primary keyless encyclopedia lookup (Wikipedia full-article explainer)
                val wikiArticle = fetchBestWikiArticle(coreTopic, query)
                    ?: if (coreTopic.lowercase() != query.lowercase()) {
                        fetchBestWikiArticle(query, query)
                    } else null
                    ?: if (questionKeywords.size >= 2) {
                        fetchBestWikiArticle(questionKeywords.take(3).joinToString(" "), query)
                    } else null

                if (wikiArticle != null) {
                    val md = formatWikiExplainer(wikiArticle, questionKeywords, dictEntry) +
                        "\n\n---\n*Showing Reference Fallback because live Gemini was unreachable on this build. Install the signed release **ExamMate.apk** for full Gemini High-Thinking replies.*"
                    val label = if (dictEntry != null) LABEL_WIKI_DICT else LABEL_WIKIPEDIA
                    return@withContext AiReplyResult(text = md, modelUsed = label)
                }

                // 6. Dictionary-only hit if Wikipedia didn't have a strong article
                if (dictEntry != null) {
                    return@withContext AiReplyResult(
                        text = formatDictionaryExplainer(dictEntry),
                        modelUsed = LABEL_DICT
                    )
                }

                // 7. DuckDuckGo Instant Answer API fallback
                val ddg = fetchDuckDuckGoExplainer(coreTopic.ifBlank { query }, query)
                if (ddg != null) {
                    return@withContext AiReplyResult(text = ddg, modelUsed = LABEL_DDG)
                }

                // 8. Final single-keyword Wikipedia pass for very conversational queries
                val longestKeyword = questionKeywords.maxByOrNull { it.length }
                if (!longestKeyword.isNullOrBlank() && longestKeyword.length >= 4) {
                    fetchBestWikiArticle(longestKeyword, query)?.let { fallbackArt ->
                        return@withContext AiReplyResult(
                            text = formatWikiExplainer(fallbackArt, questionKeywords, null),
                            modelUsed = LABEL_WIKIPEDIA
                        )
                    }
                    fetchDictionary(longestKeyword)?.let { fallbackDict ->
                        return@withContext AiReplyResult(
                            text = formatDictionaryExplainer(fallbackDict),
                            modelUsed = LABEL_DICT
                        )
                    }
                }

                AiReplyResult(
                    text = buildString {
                        appendLine("# Topic Lookup: ${coreTopic.ifBlank { query }}")
                        appendLine()
                        appendLine("No full encyclopedia article matched this exact phrasing right now.")
                        appendLine()
                        appendLine("### Try asking with the core topic name")
                        appendLine("- Break long questions into a focused concept (for example: **Photosynthesis**, **Newton's laws of motion**, or **Python programming language**).")
                        appendLine("- For comparisons, try **Mitosis vs Meiosis**.")
                        appendLine("- For equations, enter directly (for example: **2x + 5 = 17** or **x^2 - 5x + 6 = 0**).")
                    }.trim(),
                    modelUsed = LABEL_WIKIPEDIA
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    suspend fun buildSourceExplainer(
        question: String,
        sources: List<NotebookSource>,
        strictSourceOnly: Boolean
    ): AiReplyResult = withContext(Dispatchers.IO) {
        val ranked = rankSentences(question, sources)
        if (ranked.isEmpty() && !strictSourceOnly) {
            return@withContext explainQuery(question)
        }
        val citedTitles = ranked.take(6).map { it.sourceTitle }.distinct()
        val md = buildString {
            appendLine("# Answer from Your Sources")
            appendLine()
            if (ranked.isEmpty()) {
                appendLine("The selected notebook sources do not directly mention **${question.trim()}**.")
                appendLine()
                appendLine("Turn off **Strict source-only** mode to search global reference articles alongside your notes.")
            } else {
                appendLine("## Direct Answer")
                ranked.take(2).forEach { s ->
                    appendLine("${s.text} [${s.sourceTitle}]")
                    appendLine()
                }
                if (ranked.size > 2) {
                    appendLine("## Supporting Evidence")
                    ranked.drop(2).take(5).forEach { s ->
                        appendLine("- ${s.text} [${s.sourceTitle}]")
                    }
                }
            }
        }.trim()
        AiReplyResult(text = md, modelUsed = LABEL_NOTEBOOK, citedSourceTitles = citedTitles)
    }

    suspend fun buildNotebookArtifact(
        notebookTitle: String,
        outputType: String,
        sources: List<NotebookSource>
    ): AiReplyResult = withContext(Dispatchers.IO) {
        val allSentences = extractAllSourceSentences(sources)
        val cited = sources.take(8).map { it.title }.distinct()
        val keyTerms = extractKeyTerms(sources)
        val md = buildString {
            when (outputType) {
                "GLOSSARY" -> {
                    appendLine("# $notebookTitle — Glossary")
                    appendLine()
                    val defs = extractDefinitionSentences(allSentences)
                    if (defs.isEmpty()) {
                        keyTerms.take(15).forEach { term ->
                            val match = allSentences.firstOrNull { it.text.contains(term, ignoreCase = true) }
                            if (match != null) appendLine("- **${term.replaceFirstChar { it.uppercase() }}**: ${match.text} [${match.sourceTitle}]")
                        }
                    } else {
                        defs.sortedBy { it.first.lowercase() }.take(20).forEach { (term, line) ->
                            appendLine("- **$term**: $line")
                        }
                    }
                }
                "MIND_MAP" -> {
                    appendLine("# $notebookTitle — Concept Map")
                    appendLine()
                    appendLine("- **$notebookTitle**")
                    sources.take(6).forEach { src ->
                        appendLine("  - **${src.title}**")
                        allSentences.filter { it.sourceTitle == src.title }.take(3).forEach { s ->
                            appendLine("    - ${s.text.take(140)}${if (s.text.length > 140) "…" else ""}")
                        }
                    }
                }
                "WORKSHEET" -> {
                    appendLine("# $notebookTitle — Practice Worksheet")
                    appendLine()
                    appendLine("## Part A: Fill in the Blanks")
                    val blanks = mutableListOf<Pair<String, String>>()
                    for (term in keyTerms.take(8)) {
                        val s = allSentences.firstOrNull {
                            it.text.length in 35..180 &&
                                Regex("\\b${Regex.escape(term)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(it.text)
                        } ?: continue
                        val blanked = s.text.replace(Regex("\\b${Regex.escape(term)}\\b", RegexOption.IGNORE_CASE), "__________")
                        blanks.add(blanked to term)
                        if (blanks.size >= 5) break
                    }
                    blanks.forEachIndexed { idx, (q, _) -> appendLine("${idx + 1}. $q") }
                    appendLine()
                    appendLine("## Part B: Short Answer")
                    sources.take(4).forEachIndexed { idx, src ->
                        appendLine("${idx + 1}. Summarize the core ideas from **${src.title}** in 2–3 sentences.")
                    }
                    appendLine()
                    appendLine("## Answer Key")
                    blanks.forEachIndexed { idx, (_, ans) -> appendLine("${idx + 1}. **$ans**") }
                }
                "STUDY_GUIDE" -> {
                    appendLine("# $notebookTitle — Study Guide")
                    appendLine()
                    appendLine("## Core Concepts")
                    allSentences.take(8).forEach { s -> appendLine("- ${s.text} [${s.sourceTitle}]") }
                    appendLine()
                    appendLine("## High-Yield Terms")
                    appendLine(keyTerms.take(12).joinToString(" · ") { "**$it**" })
                    appendLine()
                    appendLine("## Self-Check Checklist")
                    keyTerms.take(6).forEach { term -> appendLine("- [ ] Can I define and explain **$term** with an example?") }
                }
                else -> {
                    appendLine("# $notebookTitle — Revision Notes")
                    appendLine()
                    sources.take(6).forEach { src ->
                        appendLine("## ${src.title}")
                        allSentences.filter { it.sourceTitle == src.title }.take(5).forEach { s ->
                            appendLine("- ${s.text}")
                        }
                        appendLine()
                    }
                }
            }
        }.trim()
        AiReplyResult(text = md, modelUsed = LABEL_NOTEBOOK, citedSourceTitles = cited)
    }

    suspend fun runStudyToolFallback(
        toolTitle: String,
        topic: String,
        extraNotes: String
    ): AiReplyResult {
        if (extraNotes.isNotBlank()) {
            val syntheticSource = NotebookSource(
                id = "tool_notes",
                title = topic.ifBlank { toolTitle },
                sourceType = "TEXT",
                content = extraNotes
            )
            val artifactType = when {
                toolTitle.contains("glossary", ignoreCase = true) -> "GLOSSARY"
                toolTitle.contains("mind", ignoreCase = true) -> "MIND_MAP"
                toolTitle.contains("worksheet", ignoreCase = true) -> "WORKSHEET"
                toolTitle.contains("guide", ignoreCase = true) -> "STUDY_GUIDE"
                else -> "NOTES"
            }
            return buildNotebookArtifact(topic.ifBlank { toolTitle }, artifactType, listOf(syntheticSource))
        }
        return explainQuery(topic)
    }

    suspend fun summarizeTranscriptFallback(title: String, transcript: String): AiReplyResult {
        val src = NotebookSource(id = "yt", title = title, sourceType = "YOUTUBE", content = transcript)
        return buildNotebookArtifact(title, "STUDY_GUIDE", listOf(src))
    }

    fun buildNotebookOverviewFallback(
        notebookTitle: String,
        sources: List<NotebookSource>
    ): Pair<String, List<String>> {
        if (sources.isEmpty()) {
            return "Add notes, URLs, files, or YouTube links in **Sources** to unlock source-grounded chat and study guides." to listOf(
                "What are the key concepts here?",
                "Create a quick exam study guide",
                "Quiz me on the main ideas"
            )
        }
        val sentences = extractAllSourceSentences(sources)
        val terms = extractKeyTerms(sources)
        val summary = buildString {
            append("This notebook combines **${sources.size} source(s)** covering ")
            append(sources.take(3).joinToString(", ") { it.title })
            append(". ")
            if (sentences.isNotEmpty()) {
                append(sentences.first().text)
                if (sentences.size > 1) append(" ${sentences[1].text}")
            }
        }.trim()
        val questions = buildList {
            if (terms.isNotEmpty()) {
                add("Explain ${terms.first()} and why it matters")
            } else {
                add("What are the core takeaways from ${sources.first().title}?")
            }
            if (terms.size >= 2) {
                add("How do ${terms[0]} and ${terms[1]} connect?")
            } else {
                add("List the most important definitions for revision")
            }
            add("What exam questions could be asked from these sources?")
        }
        return summary to questions
    }

    suspend fun buildFlashcardsFallback(
        topic: String,
        subject: String,
        sourceNotes: String,
        count: Int
    ): List<GeneratedFlashcardDraft> = withContext(Dispatchers.IO) {
        val safeCount = count.coerceIn(3, 10)
        if (sourceNotes.isNotBlank()) {
            val src = NotebookSource(id = "fc", title = topic, sourceType = "TEXT", content = sourceNotes)
            val sentences = extractAllSourceSentences(listOf(src))
            val defs = extractDefinitionSentences(sentences)
            val cards = mutableListOf<GeneratedFlashcardDraft>()
            defs.take(safeCount).forEach { (term, def) ->
                cards.add(GeneratedFlashcardDraft("What is $term?", def, "EASY"))
            }
            if (cards.size < safeCount) {
                val terms = extractKeyTerms(listOf(src))
                for (t in terms) {
                    if (cards.size >= safeCount) break
                    if (cards.any { it.question.contains(t, ignoreCase = true) }) continue
                    val hit = sentences.firstOrNull { it.text.contains(t, ignoreCase = true) } ?: continue
                    cards.add(
                        GeneratedFlashcardDraft(
                            question = "Explain the role of '${t.replaceFirstChar { c -> c.uppercase() }}' in $topic",
                            answer = hit.text,
                            difficulty = "MEDIUM"
                        )
                    )
                }
            }
            if (cards.isNotEmpty()) return@withContext cards.take(safeCount)
        }
        val wiki = fetchBestWikiArticle(cleanTopic(topic).ifBlank { topic }, topic)
        if (wiki != null) {
            val points = extractKeyTakeaways(wiki.intro + "\n" + wiki.sections.joinToString("\n") { it.content }, safeCount)
            val cards = mutableListOf<GeneratedFlashcardDraft>()
            cards.add(GeneratedFlashcardDraft("Define ${wiki.title}", trimToCleanLength(wiki.intro, 240), "EASY"))
            points.forEachIndexed { idx, pt ->
                if (cards.size < safeCount) {
                    val secTitle = wiki.sections.getOrNull(idx)?.heading ?: "Key Concept ${idx + 1}"
                    cards.add(GeneratedFlashcardDraft("${wiki.title}: What should you know about $secTitle?", pt, "MEDIUM"))
                }
            }
            if (cards.isNotEmpty()) return@withContext cards.take(safeCount)
        }
        listOf(
            GeneratedFlashcardDraft("Core Principle of $topic", "Review the primary definition, mechanism, and real-world example of $topic in $subject.", "EASY"),
            GeneratedFlashcardDraft("Key Formula or Rule in $topic", "Identify the main relationship connecting variables or concepts in $topic.", "MEDIUM"),
            GeneratedFlashcardDraft("Common Exam Trap in $topic", "Verify units, boundary conditions, and terminology distinctions when answering $topic questions.", "HARD")
        )
    }

    suspend fun buildQuizFallback(
        topic: String,
        subject: String,
        sourceNotes: String,
        count: Int
    ): List<GeneratedQuizQuestion> = withContext(Dispatchers.IO) {
        val safeCount = count.coerceIn(3, 8)
        val cards = buildFlashcardsFallback(topic, subject, sourceNotes, safeCount + 2)
        val poolTerms = if (sourceNotes.isNotBlank()) {
            extractKeyTerms(listOf(NotebookSource(id = "q", title = topic, sourceType = "TEXT", content = sourceNotes)))
        } else {
            listOf("Core definition", "Secondary hypothesis", "Unrelated baseline", "Inverse approximation", "Boundary condition")
        }
        val questions = cards.take(safeCount).mapIndexed { idx, card ->
            val correctAns = trimToCleanLength(card.answer, 110)
            val distractors = listOf(
                "A concept primarily tied to ${poolTerms.getOrElse((idx + 1) % poolTerms.size.coerceAtLeast(1)) { "an unrelated rule" }} rather than $topic.",
                "An opposite boundary condition that only applies when key variables drop to zero.",
                "A purely historical label with no analytical use in $subject."
            )
            val correctIdx = idx % 4
            val opts = MutableList(4) { "" }
            opts[correctIdx] = correctAns
            var d = 0
            for (i in 0..3) {
                if (i != correctIdx) {
                    opts[i] = distractors[d % distractors.size]
                    d++
                }
            }
            GeneratedQuizQuestion(
                question = card.question,
                options = opts,
                correctIndex = correctIdx,
                explanation = card.answer
            )
        }
        questions
    }

    /**
     * Fetches a real webpage or YouTube link via OkHttp and extracts clean readable study text.
     */
    suspend fun fetchUrlAsSource(rawUrl: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = rawUrl.trim().let { u ->
                if (u.startsWith("http://") || u.startsWith("https://")) u else "https://$u"
            }
            val lower = normalizedUrl.lowercase()
            if ("youtube.com" in lower || "youtu.be" in lower) {
                val oembedUrl = "https://www.youtube.com/oembed".toHttpUrl().newBuilder()
                    .addQueryParameter("url", normalizedUrl)
                    .addQueryParameter("format", "json")
                    .build()
                val oembedBody = httpGet(oembedUrl.toString())
                if (oembedBody != null) {
                    val json = JSONObject(oembedBody)
                    val ytTitle = json.optString("title", "YouTube Lecture").trim()
                    val author = json.optString("author_name", "").trim()
                    val body = buildString {
                        appendLine("YouTube Video: $ytTitle")
                        if (author.isNotBlank()) appendLine("Channel: $author")
                        appendLine("URL: $normalizedUrl")
                        appendLine()
                        appendLine("Tip: Paste lecture transcript or key timestamps below to ground Q&A even more deeply.")
                    }.trim()
                    return@runCatching ytTitle to body
                }
            }

            val req = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,text/plain")
                .get()
                .build()
            val html = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Website returned HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            if (html.isBlank()) error("No readable text found at that URL.")

            val titleMatch = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)
            val title = decodeHtmlEntities(titleMatch?.groupValues?.getOrNull(1).orEmpty())
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { normalizedUrl.toHttpUrl().host }

            val cleaned = html
                .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
                .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                .replace(Regex("(?is)<noscript[^>]*>.*?</noscript>"), " ")
                .replace(Regex("(?is)<(nav|footer|header|aside)[^>]*>.*?</\\1>"), " ")
                .replace(Regex("(?is)</?(p|div|li|h[1-6]|br|tr|article|section)[^>]*>"), "\n")
                .replace(Regex("(?is)<[^>]+>"), " ")
                .let(::decodeHtmlEntities)
                .lines()
                .map { it.replace(Regex("[ \t]+"), " ").trim() }
                .filter { it.length >= 25 }
                .distinct()
                .joinToString("\n\n")
                .take(14_000)

            if (cleaned.isBlank()) error("Could not extract article text from this page.")
            title to cleaned
        }
    }

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")

    // --- Wikipedia Action API ---

    private fun fetchBestWikiArticle(searchTerm: String, originalQuery: String): WikiArticle? {
        if (searchTerm.isBlank()) return null
        val hits = wikiSearch(searchTerm)
        if (hits.isEmpty()) return null

        val queryWords = extractKeywords(originalQuery)
        val userWantsEntertainment = queryWords.any { it in ENTERTAINMENT_QUERY_TERMS }
        val sortedHits = hits.sortedByDescending { hit ->
            val lowerTitle = hit.title.lowercase()
            val lowerSnippet = hit.snippet.lowercase()
            var score = 0
            if (lowerTitle == searchTerm.lowercase()) score += 12
            if (lowerTitle.contains(searchTerm.lowercase())) score += 5
            if ("programming language" in lowerTitle && !userWantsEntertainment) score += 12
            queryWords.forEach { w ->
                if (lowerTitle.contains(w)) score += 3
                if (lowerSnippet.contains(w)) score += 1
            }
            if (!userWantsEntertainment && ENTERTAINMENT_NOISE_TERMS.any { it in lowerSnippet || it in lowerTitle }) {
                score -= 40
            }
            if ("may refer to" in lowerSnippet || "(disambiguation)" in lowerTitle) score -= 20
            score
        }

        for (hit in sortedHits.take(4)) {
            val article = fetchWikiExtract(hit.title, hits.map { it.title }.filter { it != hit.title })
            if (article != null && article.intro.isNotBlank()) {
                val introLower = article.intro.lowercase()
                val looksDisambig = introLower.endsWith("may refer to:") ||
                    (article.intro.length < 180 && "refer to:" in introLower)
                val looksEntertainment = !userWantsEntertainment &&
                    ENTERTAINMENT_NOISE_TERMS.any { it in introLower.take(280) || it in article.description.lowercase() }
                if (!looksDisambig && !looksEntertainment) return article
            }
        }
        return null
    }

    private fun wikiSearch(term: String): List<WikiSearchHit> {
        val url = WIKI_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("list", "search")
            .addQueryParameter("srsearch", term)
            .addQueryParameter("srlimit", "5")
            .addQueryParameter("utf8", "1")
            .addQueryParameter("format", "json")
            .build()

        val body = httpGet(url.toString()) ?: return emptyList()
        return runCatching {
            val arr = JSONObject(body).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = o.optString("title").trim()
                if (title.isBlank()) return@mapNotNull null
                val snippet = o.optString("snippet").replace(Regex("<[^>]*>"), "")
                WikiSearchHit(title, snippet)
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchWikiExtract(title: String, related: List<String>): WikiArticle? {
        val url = WIKI_API.toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("prop", "extracts|description")
            .addQueryParameter("explaintext", "1")
            .addQueryParameter("exsectionformat", "plain")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("titles", title)
            .addQueryParameter("format", "json")
            .build()

        val body = httpGet(url.toString()) ?: return null
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            if (!keys.hasNext()) return null
            val page = pages.getJSONObject(keys.next())
            if (page.optInt("pageid", -1) <= 0) return null
            val resolvedTitle = page.optString("title", title)
            val description = page.optString("description", "")
            val rawExtract = page.optString("extract", "").trim()
            if (rawExtract.isBlank()) return null

            val (intro, sections) = parseWikiSections(rawExtract)
            WikiArticle(resolvedTitle, description, intro, sections, related.take(5))
        }.getOrNull()
    }

    private fun parseWikiSections(extract: String): Pair<String, List<WikiSection>> {
        val headingRegex = Regex("^={2,3}\\s*([^=]+?)\\s*={2,3}$")
        val lines = extract.lines()
        val introBuilder = StringBuilder()
        val sections = mutableListOf<WikiSection>()
        var currentHeading: String? = null
        var currentBody = StringBuilder()

        fun flushSection() {
            val h = currentHeading?.trim().orEmpty()
            val b = currentBody.toString().trim()
            if (h.isNotBlank() && b.length >= 60 && h.lowercase() !in EXCLUDED_SECTIONS) {
                sections.add(WikiSection(h, b))
            }
            currentBody = StringBuilder()
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            val match = headingRegex.matchEntire(line)
            if (match != null) {
                if (currentHeading != null) flushSection()
                currentHeading = match.groupValues[1].trim()
                continue
            }
            if (line.startsWith("====") || line.isBlank()) {
                if (currentHeading == null && introBuilder.isNotEmpty()) introBuilder.append("\n\n")
                else if (currentHeading != null && currentBody.isNotEmpty()) currentBody.append("\n\n")
                continue
            }
            if (currentHeading == null) {
                if (introBuilder.isNotEmpty() && !introBuilder.endsWith("\n\n")) introBuilder.append(' ')
                introBuilder.append(line)
            } else {
                if (currentBody.isNotEmpty() && !currentBody.endsWith("\n\n")) currentBody.append(' ')
                currentBody.append(line)
            }
        }
        if (currentHeading != null) flushSection()

        return introBuilder.toString().trim() to sections
    }

    private fun formatWikiExplainer(
        article: WikiArticle,
        questionKeywords: List<String>,
        dictEntry: DictEntry?
    ): String = buildString {
        appendLine("# ${article.title}")
        if (article.description.isNotBlank()) {
            appendLine("*${article.description.replaceFirstChar { it.uppercase() }}*")
        }
        appendLine()

        if (dictEntry != null && dictEntry.meanings.isNotEmpty()) {
            val (pos, defs) = dictEntry.meanings.first()
            if (defs.isNotEmpty()) {
                appendLine("**Quick Definition (*$pos*):** ${defs.first()}")
                appendLine()
            }
        }

        appendLine("## Overview")
        appendLine(trimToCleanLength(article.intro, 900))
        appendLine()

        // Prioritize sections matching the student's question keywords
        val rankedSections = article.sections.sortedByDescending { sec ->
            val h = sec.heading.lowercase()
            val c = sec.content.lowercase().take(500)
            var score = 0
            questionKeywords.forEach { kw ->
                if (kw in h) score += 8
                if (kw in c) score += 1
            }
            if (h in setOf("overview", "history", "definition", "mechanism", "principles", "types", "applications", "uses", "causes", "structure", "properties", "examples")) {
                score += 2
            }
            score
        }.take(3)

        if (rankedSections.isNotEmpty()) {
            appendLine("## Detailed Explanation")
            appendLine()
            rankedSections.forEach { sec ->
                appendLine("### ${sec.heading}")
                appendLine(trimToCleanLength(sec.content, 650))
                appendLine()
            }
        }

        val keyPoints = extractKeyTakeaways(article.intro + "\n" + rankedSections.joinToString("\n") { it.content })
        if (keyPoints.isNotEmpty()) {
            appendLine("## Key Points for Exams")
            keyPoints.forEach { pt -> appendLine("- $pt") }
            appendLine()
        }

        if (article.relatedTitles.isNotEmpty()) {
            appendLine("## Related Topics")
            appendLine(article.relatedTitles.joinToString(" · "))
        }
    }.trim()

    private fun formatComparisonExplainer(a: WikiArticle, b: WikiArticle): String = buildString {
        appendLine("# ${a.title} vs ${b.title}")
        appendLine()
        appendLine("## ${a.title}")
        if (a.description.isNotBlank()) appendLine("*${a.description.replaceFirstChar { it.uppercase() }}*")
        appendLine(trimToCleanLength(a.intro, 550))
        appendLine()
        appendLine("## ${b.title}")
        if (b.description.isNotBlank()) appendLine("*${b.description.replaceFirstChar { it.uppercase() }}*")
        appendLine(trimToCleanLength(b.intro, 550))
        appendLine()
        appendLine("## Key Exam Takeaways")
        extractKeyTakeaways(a.intro, maxCount = 2).forEach { appendLine("- **${a.title}:** $it") }
        extractKeyTakeaways(b.intro, maxCount = 2).forEach { appendLine("- **${b.title}:** $it") }
    }.trim()

    // --- Free Dictionary API ---

    private fun fetchDictionary(rawWord: String): DictEntry? {
        val word = rawWord.trim().lowercase().replace(Regex("[^a-z\\-']"), "")
        if (word.length < 2) return null
        val body = httpGet("$DICT_API$word") ?: return null
        return runCatching {
            val arr = JSONArray(body)
            if (arr.length() == 0) return null
            val entry = arr.getJSONObject(0)
            val title = entry.optString("word", word)
            val phonetic = entry.optString("phonetic", "")
            val meaningsArr = entry.optJSONArray("meanings") ?: JSONArray()
            val meanings = mutableListOf<Pair<String, List<String>>>()
            var example: String? = null
            val synonyms = mutableSetOf<String>()

            for (i in 0 until meaningsArr.length().coerceAtMost(3)) {
                val m = meaningsArr.optJSONObject(i) ?: continue
                val pos = m.optString("partOfSpeech", "term")
                val defsArr = m.optJSONArray("definitions") ?: JSONArray()
                val defs = mutableListOf<String>()
                for (j in 0 until defsArr.length().coerceAtMost(3)) {
                    val dObj = defsArr.optJSONObject(j) ?: continue
                    val defText = dObj.optString("definition").trim()
                    if (defText.isNotBlank()) defs.add(defText)
                    if (example == null) {
                        val ex = dObj.optString("example").trim()
                        if (ex.isNotBlank()) example = ex
                    }
                }
                val synArr = m.optJSONArray("synonyms") ?: JSONArray()
                for (k in 0 until synArr.length().coerceAtMost(5)) {
                    val s = synArr.optString(k).trim()
                    if (s.isNotBlank()) synonyms.add(s)
                }
                if (defs.isNotEmpty()) meanings.add(pos to defs)
            }
            if (meanings.isEmpty()) return null
            DictEntry(title, phonetic, meanings, example, synonyms.toList().take(6))
        }.getOrNull()
    }

    private fun formatDictionaryExplainer(entry: DictEntry): String = buildString {
        append("# ${entry.word.replaceFirstChar { it.uppercase() }}")
        if (entry.phonetic.isNotBlank()) append("  ` ${entry.phonetic} `")
        appendLine()
        appendLine()
        appendLine("## Definitions & Usage")
        entry.meanings.forEach { (pos, defs) ->
            appendLine("### *$pos*")
            defs.forEach { d -> appendLine("- $d") }
            appendLine()
        }
        entry.example?.let {
            appendLine("## Example Sentence")
            appendLine("> $it")
            appendLine()
        }
        if (entry.synonyms.isNotEmpty()) {
            appendLine("## Synonyms")
            appendLine(entry.synonyms.joinToString(", "))
        }
    }.trim()

    // --- DuckDuckGo Instant Answer API ---

    private fun fetchDuckDuckGoExplainer(searchTerm: String, originalQuery: String): String? {
        val url = DDG_API.toHttpUrl().newBuilder()
            .addQueryParameter("q", searchTerm)
            .addQueryParameter("format", "json")
            .addQueryParameter("no_html", "1")
            .addQueryParameter("skip_disambig", "1")
            .build()

        val body = httpGet(url.toString()) ?: return null
        return runCatching {
            val json = JSONObject(body)
            val heading = json.optString("Heading").ifBlank { searchTerm.ifBlank { originalQuery } }
            val answer = json.optString("Answer").trim()
            val abstractText = json.optString("AbstractText").trim()
            val definition = json.optString("Definition").trim()

            val infoFacts = mutableListOf<String>()
            val infoContent = json.optJSONObject("Infobox")?.optJSONArray("content")
            if (infoContent != null) {
                for (i in 0 until infoContent.length().coerceAtMost(8)) {
                    val item = infoContent.optJSONObject(i) ?: continue
                    val label = item.optString("label").trim()
                    val value = item.optString("value").trim()
                    if (label.isNotBlank() && value.isNotBlank() && value.length < 120) {
                        infoFacts.add("- **$label:** $value")
                    }
                }
            }

            val relatedNotes = mutableListOf<String>()
            val relArr = json.optJSONArray("RelatedTopics")
            if (relArr != null) {
                for (i in 0 until relArr.length().coerceAtMost(6)) {
                    val item = relArr.optJSONObject(i) ?: continue
                    val text = item.optString("Text").trim()
                    if (text.length in 25..240) relatedNotes.add("- $text")
                }
            }

            if (answer.isBlank() && abstractText.isBlank() && definition.isBlank() && relatedNotes.isEmpty()) {
                return null
            }

            buildString {
                appendLine("# $heading")
                appendLine()
                if (answer.isNotBlank()) {
                    appendLine("## Direct Answer")
                    appendLine(answer)
                    appendLine()
                }
                if (abstractText.isNotBlank()) {
                    appendLine("## Overview")
                    appendLine(abstractText)
                    appendLine()
                }
                if (definition.isNotBlank()) {
                    appendLine("## Definition")
                    appendLine(definition)
                    appendLine()
                }
                if (infoFacts.isNotEmpty()) {
                    appendLine("## Quick Facts")
                    infoFacts.forEach { appendLine(it) }
                    appendLine()
                }
                if (relatedNotes.isNotEmpty()) {
                    appendLine("## Key Points & Related Concepts")
                    relatedNotes.forEach { appendLine(it) }
                }
            }.trim()
        }.getOrNull()
    }

    // --- Text Processing Helpers ---

    private fun httpGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string()
        }
    }.getOrNull()

    private fun cleanTopic(raw: String): String {
        var t = raw.trim().removeSuffix("?").removeSuffix(".").trim()
        repeat(3) {
            t = t.replace(CONVERSATIONAL_PREFIX, "").trim()
        }
        t = t.replace(CONVERSATIONAL_SUFFIX, "").trim()
        t = t.replace(Regex("^(?:a|an|the)\\s+", RegexOption.IGNORE_CASE), "").trim()
        return t
    }

    private fun disambiguateAcademicTopic(topic: String, originalQuery: String): String {
        val lower = topic.trim().lowercase()
        val origLower = originalQuery.lowercase()
        if (origLower.contains("comedy") || origLower.contains("monty") || origLower.contains("circus")) {
            return topic
        }
        EDUCATIONAL_ALIASES[lower]?.let { return it }
        val firstToken = lower.split(Regex("\\s+")).firstOrNull()
        if (firstToken == "python" && "snake" !in origLower && "monty" !in origLower) {
            return "Python (programming language)"
        }
        return topic
    }

    private fun buildGreetingReply(rawQuery: String): String {
        val lower = rawQuery.lowercase()
        return when {
            "thank" in lower -> "You're welcome! Ask me another question whenever you're ready."
            "who are you" in lower || "what can you do" in lower -> buildString {
                appendLine("I'm **Exam Mate**, your AI Tutor and NotebookLM study companion.")
                appendLine()
                appendLine("I can help you:")
                appendLine("- **Explain concepts** clearly (Python, HTML, Physics, Math, and more)")
                appendLine("- **Write working code** and step-by-step derivations")
                appendLine("- **Answer from your Notebook sources** with citations, study guides, flashcards, and quizzes")
            }.trim()
            else -> buildString {
                appendLine("Hi! I'm **Exam Mate**, your study tutor.")
                appendLine()
                appendLine("What would you like to learn today? For example, ask:")
                appendLine("- *\"Explain Python basics\"*")
                appendLine("- *\"Give me HTML boilerplate code\"*")
                appendLine("- *\"Solve x^2 - 5x + 6 = 0\"*")
                appendLine()
                appendLine("*Note: Live Gemini High-Thinking is currently unreachable on this build (install the signed release **ExamMate.apk** for full AI answers).*")
            }.trim()
        }
    }

    private fun tryBuildCodeHelp(rawQuery: String): String? {
        val lower = rawQuery.lowercase()
        if (!CODE_REQUEST_REGEX.containsMatchIn(lower)) return null
        val isAskForHtml = "html" in lower
        val isAskForPython = "python" in lower
        val isAskForCss = "css" in lower
        val isAskForJs = "javascript" in lower || Regex("\\bjs\\b").containsMatchIn(lower)
        val note = "\n\n---\n*Starter code generated by Reference Fallback because live Gemini was unreachable on this build. Install the signed release **ExamMate.apk** for custom Gemini High-Thinking code generation.*"
        return when {
            isAskForHtml -> """
                # HTML Starter Code

                ```html
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>My First Page</title>
                  <style>
                    body { font-family: system-ui, sans-serif; margin: 2rem; line-height: 1.6; }
                    h1 { color: #2d5166; }
                    button { padding: 8px 14px; border-radius: 6px; cursor: pointer; }
                  </style>
                </head>
                <body>
                  <h1>Hello, World!</h1>
                  <p>This is a clean, responsive HTML5 page.</p>
                  <button onclick="alert('Button clicked!')">Click me</button>
                </body>
                </html>
                ```

                ### Key parts
                - `<!DOCTYPE html>`: Declares HTML5.
                - `<head>`: Holds page metadata, title, and styles.
                - `<body>`: Holds everything visible on the webpage.$note
            """.trimIndent()
            isAskForPython -> """
                # Python Starter Code

                ```python
                # Variables, function, loop, and conditional in Python
                def greet(name):
                    return f"Hello, {name}! Welcome to Python."

                scores = [82, 91, 76, 95]
                average = sum(scores) / len(scores)

                print(greet("Student"))
                for i, score in enumerate(scores, start=1):
                    status = "Pass" if score >= 80 else "Review"
                    print(f"Test {i}: {score} ({status})")

                print(f"Average score: {average:.1f}")
                ```

                ### Key concepts shown
                - **Functions**: `def greet(name):` creates a reusable block.
                - **Lists & loops**: `for i, score in enumerate(scores, start=1):` iterates cleanly.
                - **f-strings**: `f"..."` embeds variables directly into text.$note
            """.trimIndent()
            isAskForCss -> """
                # CSS Starter Layout

                ```css
                * { box-sizing: border-box; margin: 0; padding: 0; }
                body {
                  font-family: system-ui, sans-serif;
                  background: #fafafa;
                  color: #111113;
                  padding: 24px;
                }
                .card {
                  max-width: 480px;
                  padding: 20px;
                  background: #ffffff;
                  border: 1px solid #e4e4e7;
                  border-radius: 12px;
                }
                ```$note
            """.trimIndent()
            isAskForJs -> """
                # JavaScript Starter Code

                ```javascript
                // Variables, arrow function, and array helpers
                const greet = (name) => `Hello, ${'$'}{name}!`;
                const scores = [82, 91, 76, 95];
                const average = scores.reduce((a, b) => a + b, 0) / scores.length;

                console.log(greet("Student"));
                console.log(`Average: ${'$'}{average.toFixed(1)}`);
                ```$note
            """.trimIndent()
            else -> null
        }
    }

    private fun extractKeywords(text: String): List<String> = text.lowercase()
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .split(Regex("\\s+"))
        .filter { it.length >= 3 && it !in STOP_WORDS }
        .distinct()

    private fun trimToCleanLength(text: String, maxChars: Int): String {
        val normalized = text.replace(Regex("[ \t]+"), " ").replace(Regex("\n{3,}"), "\n\n").trim()
        if (normalized.length <= maxChars) return normalized
        val slice = normalized.substring(0, maxChars)
        val lastPeriod = maxOf(slice.lastIndexOf(". "), slice.lastIndexOf(".\n"))
        return if (lastPeriod > maxChars / 2) slice.substring(0, lastPeriod + 1).trim() else slice.trim() + "…"
    }

    private fun extractKeyTakeaways(text: String, maxCount: Int = 5): List<String> {
        val sentences = text.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length in 45..220 && !it.startsWith("In popular culture", ignoreCase = true) }

        val highSignal = Regex(
            "\\b(is a|is an|is the|are|defined as|consists of|discovered|invented|proposed|states that|formula|equation|used for|causes|results in|known as|measures|converts|essential)\\b",
            RegexOption.IGNORE_CASE
        )

        val picked = mutableListOf<String>()
        for (s in sentences.sortedByDescending { if (highSignal.containsMatchIn(it)) 10 else 0 }) {
            if (picked.none { it.take(32).equals(s.take(32), ignoreCase = true) }) {
                picked.add(s)
            }
            if (picked.size >= maxCount) break
        }
        return picked
    }

    private data class ScoredSentence(val text: String, val sourceTitle: String, val score: Int)

    private fun extractAllSourceSentences(sources: List<NotebookSource>): List<ScoredSentence> {
        val list = mutableListOf<ScoredSentence>()
        sources.take(8).forEach { src ->
            src.content.split(Regex("(?<=[.!?\\n])\\s+"))
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.length in 25..320 }
                .forEach { list.add(ScoredSentence(it, src.title, 0)) }
        }
        return list
    }

    private fun rankSentences(query: String, sources: List<NotebookSource>): List<ScoredSentence> {
        val keywords = extractKeywords(query)
        if (keywords.isEmpty()) return extractAllSourceSentences(sources).take(5)
        return extractAllSourceSentences(sources)
            .map { s ->
                val lower = s.text.lowercase()
                var score = 0
                keywords.forEach { kw -> if (kw in lower) score += 2 }
                if (lower.contains(query.lowercase().take(24))) score += 4
                s.copy(score = score)
            }
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .distinctBy { it.text.take(40).lowercase() }
            .take(7)
    }

    private fun extractKeyTerms(sources: List<NotebookSource>): List<String> {
        val counts = mutableMapOf<String, Int>()
        sources.take(8).forEach { src ->
            src.content.split(Regex("[^A-Za-z0-9]+"))
                .filter { it.length in 4..24 && it.lowercase() !in STOP_WORDS }
                .forEach { token ->
                    val norm = token.lowercase()
                    counts[norm] = (counts[norm] ?: 0) + 1
                }
        }
        return counts.entries.sortedByDescending { it.value }.map { it.key }.take(16)
    }

    private fun extractDefinitionSentences(sentences: List<ScoredSentence>): List<Pair<String, String>> {
        val defRegex = Regex("^([A-Z][A-Za-z0-9\\s\\-]{1,28})\\s+(?:is|are|refers to|means|defined as)\\s+(.+)$")
        return sentences.mapNotNull { s ->
            defRegex.matchEntire(s.text)?.let { m ->
                m.groupValues[1].trim() to "${m.groupValues[2].trim()} [${s.sourceTitle}]"
            }
        }.distinctBy { it.first.lowercase() }
    }
}
