package com.example.ai

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Zero-API-Key, Zero-Login public encyclopedia lookup using Wikipedia's open REST API.
 * Never requires an email, account, OAuth token, API key, or Gemini quota.
 * Only used as a fallback when a question is not answered by the offline math solver,
 * built-in academic knowledge base, or the student's local notebooks.
 */
object PublicEncyclopediaLookup {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "ExamMateStudentApp/1.0 (Educational Android Study Client)"

    private val stripPhrases = Regex(
        """^(what is|what are|who is|who was|tell me about|explain|define|meaning of|history of|overview of|can you explain|please explain|write about|notes on|about|describe)\s+""",
        RegexOption.IGNORE_CASE
    )

    private fun extractQueryTopic(raw: String): String {
        var q = raw.trim()
            .replace(Regex("[?!.]+$"), "")
            .replace(Regex("\\s+(in simple words|simply|briefly|for exam|for students|please|bro|brother)$", RegexOption.IGNORE_CASE), "")
            .trim()
        q = q.replace(stripPhrases, "").trim()
        q = q.replace(Regex("^(a|an|the)\\s+", RegexOption.IGNORE_CASE), "").trim()
        return q
    }

    fun lookup(rawPrompt: String): LocalTutorResult? {
        val topic = extractQueryTopic(rawPrompt)
        if (topic.length < 2 || topic.length > 80) return null

        // 1) Try direct summary fetch for crisp titles
        val directSlug = URLEncoder.encode(topic.replace(" ", "_"), "UTF-8")
        fetchSummaryBySlug(directSlug)?.let { return it }

        // 2) Fallback: search Wikipedia for best matching article title
        val searchEncoded = URLEncoder.encode(topic, "UTF-8")
        val searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=1&srsearch=$searchEncoded"
        val bestTitle = runCatching {
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string() ?: return@runCatching null
                val results = JSONObject(body)
                    .optJSONObject("query")
                    ?.optJSONArray("search")
                if (results != null && results.length() > 0) {
                    results.getJSONObject(0).optString("title").takeIf { it.isNotBlank() }
                } else null
            }
        }.getOrNull() ?: return null

        val matchedSlug = URLEncoder.encode(bestTitle.replace(" ", "_"), "UTF-8")
        return fetchSummaryBySlug(matchedSlug)
    }

    private fun fetchSummaryBySlug(encodedSlug: String): LocalTutorResult? {
        val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedSlug"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string() ?: return@runCatching null
                val json = JSONObject(body)
                val type = json.optString("type")
                if (type == "disambiguation") return@runCatching null

                val title = json.optString("title").trim()
                val description = json.optString("description").trim()
                val extract = json.optString("extract").trim()
                val pageUrl = json.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page")
                    .orEmpty()

                if (title.isBlank() || extract.isBlank()) return@runCatching null

                val formatted = buildString {
                    appendLine("**$title**")
                    if (description.isNotBlank()) {
                        appendLine("*${description.replaceFirstChar { it.uppercase() }}*")
                    }
                    appendLine()
                    appendLine(extract)
                    appendLine()
                    appendLine("**Quick Study Actions:**")
                    appendLine("• Save this explanation into a **Notebook** to build flashcards & quizzes offline.")
                    if (pageUrl.isNotBlank()) {
                        appendLine("• Reference: $pageUrl")
                    }
                }
                LocalTutorResult(
                    answer = formatted,
                    citations = listOf("Wikipedia: $title"),
                    engineBadge = "Free Public Encyclopedia • 0 API Key"
                )
            }
        }.getOrNull()
    }
}
