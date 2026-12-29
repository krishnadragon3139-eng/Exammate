package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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

enum class VideoGenre(
    val id: String,
    val label: String,
    val shortDesc: String,
    val promptDirective: String
) {
    COMIC(
        id = "COMIC",
        label = "Comic",
        shortDesc = "Bold ink panels & halftone",
        promptDirective = "Classic comic book illustration style, crisp black ink outlines, halftone dot shading, expressive dynamic framing, vivid balanced colors, no random garbled text"
    ),
    ANIME(
        id = "ANIME",
        label = "Anime",
        shortDesc = "Cel-shaded Japanese style",
        promptDirective = "High-quality anime illustration style, crisp cel shading, expressive cinematic lighting, clean linework, rich atmospheric background, educational storytelling mood, no text watermarks"
    ),
    WHITEBOARD(
        id = "WHITEBOARD",
        label = "Whiteboard",
        shortDesc = "Marker sketch explainer",
        promptDirective = "Clean educational whiteboard explainer illustration, hand-drawn black and slate-blue marker doodles and arrows on crisp pure white board, minimalist visual metaphor, neat classroom clarity"
    ),
    WATERCOLOR(
        id = "WATERCOLOR",
        label = "Watercolor",
        shortDesc = "Soft storybook painting",
        promptDirective = "Editorial watercolor storybook illustration, soft paper texture, gentle layered washes, warm natural daylight, poetic educational scene, clean composition"
    ),
    CARTOON_3D(
        id = "CARTOON_3D",
        label = "3D Cartoon",
        shortDesc = "Stylized animated studio",
        promptDirective = "Charming stylized 3D animated film still, soft global illumination, tactile matte materials, friendly educational diorama lighting, clean depth of field"
    ),
    CHALKBOARD(
        id = "CHALKBOARD",
        label = "Chalkboard",
        shortDesc = "Vintage classroom slate",
        promptDirective = "Classic dark charcoal classroom chalkboard illustration, crisp white and pastel chalk sketches, geometric diagrams and arrows, cozy academic aesthetic"
    ),
    EDITORIAL(
        id = "EDITORIAL",
        label = "Editorial",
        shortDesc = "Minimalist Swiss vector",
        promptDirective = "Hyper-minimalist editorial flat vector illustration, Swiss graphic design grid, neutral off-white and charcoal palette with muted slate-blue accent, crisp geometric clarity"
    ),
    CINEMATIC(
        id = "CINEMATIC",
        label = "Cinematic",
        shortDesc = "Documentary film frame",
        promptDirective = "Widescreen documentary film frame, realistic natural lighting, thoughtful shallow depth of field, atmospheric editorial composition, high visual clarity"
    )
}

enum class StudioAspect(val label: String, val ratio: AspectRatio) {
    LANDSCAPE("16:9", AspectRatio.LANDSCAPE_16x9),
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    PORTRAIT("9:16", AspectRatio.PORTRAIT_9x16)
}

data class StoryboardScene(
    val sceneTitle: String,
    val narration: String,
    val visualPrompt: String,
    val caption: String
)

data class VideoStoryboard(
    val title: String,
    val summary: String,
    val scenes: List<StoryboardScene>
)

/**
 * Multimodal AI engine powering ExamMate Media Studio:
 * - Image-to-Text (OCR / diagram explanation / step-by-step solving)
 * - Video-to-Text (inline video <= 18MB or multi-keyframe fallback)
 * - Audio-to-Text / Audio-to-Storyboard (inline audio <= 18MB)
 * - Text-to-Storyboard (NotebookLM-style structured video script JSON)
 * - Text-to-Image & Image Editing via `gemini-nano-banana-2.1`
 */
class MediaAiEngine {
    companion object {
        private const val TAG = "MediaAiEngine"
        const val MODEL_HYDROGEN = "gemini-4-hydrogen"
        const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"
        const val MODEL_IMAGE = "gemini-nano-banana-2.1"

        private const val PRIMARY_TIMEOUT_MS = 28_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private fun createTextModel(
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

    private fun createImageModel(aspectRatio: AspectRatio?): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                if (aspectRatio != null) {
                    imageConfig = ImageConfig.builder()
                        .setAspectRatio(aspectRatio)
                        .setImageSize(ImageSize.SIZE_1K)
                        .build()
                }
            }
        )

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Crisp video title"),
            "summary" to Schema.string(description = "One-paragraph overview or transcript summary"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneTitle" to Schema.string(description = "Short 2-5 word heading"),
                        "narration" to Schema.string(description = "Clear spoken narrator script for this scene (18-35 words)"),
                        "visualPrompt" to Schema.string(description = "Detailed scene description depicting the concept visually without embedded text"),
                        "caption" to Schema.string(description = "Punchy subtitle caption under 12 words")
                    )
                ),
                description = "Ordered sequence of educational storyboard scenes"
            )
        )
    )

    private val primaryTextModel by lazy { createTextModel(MODEL_HYDROGEN, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL) }

    private val primaryStoryboardModel by lazy {
        createTextModel(MODEL_HYDROGEN, ThinkingLevel.LOW, maxOutput = 4096, schema = storyboardSchema)
    }
    private val fallbackStoryboardModel by lazy {
        createTextModel(MODEL_FLASH_LITE, ThinkingLevel.MINIMAL, maxOutput = 4096, schema = storyboardSchema)
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, MODEL_HYDROGEN) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $MODEL_FLASH_LITE", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $MODEL_FLASH_LITE", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, MODEL_FLASH_LITE) }
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        taskPrompt: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val input = content {
            image(bitmap)
            text(
                buildString {
                    appendLine(taskPrompt)
                    appendLine("Format output cleanly in Markdown with headings, bold terms, and bullet points.")
                }
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model, modelName ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onChunk(buf.toString())
                }
            }
            val text = buf.toString().trim()
            if (text.isBlank()) throw IllegalStateException("No text was extracted from this image.")
            AiReplyResult(text = text, modelUsed = modelName)
        }
    }

    suspend fun analyzeVideoInline(
        videoBytes: ByteArray,
        mimeType: String,
        taskPrompt: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val input = content {
            inlineData(videoBytes, mimeType)
            text(
                buildString {
                    appendLine(taskPrompt)
                    appendLine("Include any spoken narration/transcript points, visible on-screen text, and a structured Markdown study summary.")
                }
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model, modelName ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onChunk(buf.toString())
                }
            }
            val text = buf.toString().trim()
            if (text.isBlank()) throw IllegalStateException("No analysis was returned for this video.")
            AiReplyResult(text = text, modelUsed = modelName)
        }
    }

    suspend fun analyzeVideoKeyframes(
        frames: List<Bitmap>,
        durationSeconds: Long,
        taskPrompt: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val input = content {
            frames.forEach { bmp -> image(bmp) }
            text(
                buildString {
                    appendLine("These ${frames.size} evenly spaced keyframes were extracted from a ${durationSeconds}s video (file exceeded 18 MB inline upload limit).")
                    appendLine(taskPrompt)
                    appendLine("Clearly base your visual analysis and Markdown notes on what is visible across the frames, and note that audio transcription requires a smaller video or extracted audio file via Video → Audio.")
                }
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model, modelName ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onChunk(buf.toString())
                }
            }
            val text = buf.toString().trim()
            if (text.isBlank()) throw IllegalStateException("No keyframe analysis was returned.")
            AiReplyResult(text = text, modelUsed = "$modelName · Keyframes")
        }
    }

    suspend fun analyzeAudioInline(
        audioBytes: ByteArray,
        mimeType: String,
        taskPrompt: String,
        onChunk: (String) -> Unit
    ): AiReplyResult {
        val input = content {
            inlineData(audioBytes, mimeType)
            text(
                buildString {
                    appendLine(taskPrompt)
                    appendLine("Provide a clean transcript and structured Markdown study notes.")
                }
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model, modelName ->
            val buf = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onChunk(buf.toString())
                }
            }
            val text = buf.toString().trim()
            if (text.isBlank()) throw IllegalStateException("No transcript was returned for this audio.")
            AiReplyResult(text = text, modelUsed = modelName)
        }
    }

    suspend fun generateStoryboardFromText(
        topicOrNotes: String,
        genre: VideoGenre,
        sceneCount: Int
    ): VideoStoryboard {
        val prompt = buildString {
            appendLine("Create a NotebookLM-style educational video explainer storyboard in the '${genre.label}' visual genre.")
            appendLine("Visual style guide: ${genre.promptDirective}")
            appendLine("Generate exactly $sceneCount engaging, logically ordered scenes.")
            appendLine("Keep each scene's narration crisp (18-35 words) so it sounds natural when spoken aloud.")
            appendLine("Topic / Source Material:")
            appendLine(topicOrNotes.take(7500))
        }
        return try {
            parseStoryboardResponse(
                runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model, _ ->
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                    buf.toString()
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Storyboard Gemini call fell back to structured note splitter", e)
            buildStoryboardFallback(topicOrNotes, genre, sceneCount)
        }
    }

    private fun buildStoryboardFallback(
        topicOrNotes: String,
        genre: VideoGenre,
        sceneCount: Int
    ): VideoStoryboard {
        val sentences = topicOrNotes
            .replace(Regex("\\[[^\\]]+\\]"), " ")
            .split(Regex("(?<=[.!?\\n])\\s+"))
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 18 }
        val title = sentences.firstOrNull()?.take(42)?.trimEnd('.', ':', ';')
            ?.ifBlank { "Exam Mate Video Overview" } ?: "Exam Mate Video Overview"
        val count = sceneCount.coerceIn(3, 5)
        val scenes = (0 until count).map { idx ->
            val chunk = if (sentences.isNotEmpty()) {
                sentences.drop(idx * maxOf(1, sentences.size / count))
                    .take(maxOf(1, sentences.size / count))
                    .joinToString(" ")
                    .take(210)
            } else {
                "Key concept ${idx + 1} exploring ${topicOrNotes.take(80)}."
            }
            val heading = when (idx) {
                0 -> "Introduction"
                count - 1 -> "Key Takeaway"
                else -> "Core Concept ${idx}"
            }
            StoryboardScene(
                sceneTitle = heading,
                narration = chunk.ifBlank { "Let's explore $heading in ${genre.label} style." },
                visualPrompt = "Educational diagram illustrating: $chunk",
                caption = chunk.take(64)
            )
        }
        return VideoStoryboard(
            title = title,
            summary = sentences.take(2).joinToString(" ").ifBlank { topicOrNotes.take(220) },
            scenes = scenes
        )
    }

    suspend fun generateStoryboardFromAudio(
        audioBytes: ByteArray,
        mimeType: String,
        topicHint: String,
        genre: VideoGenre,
        sceneCount: Int
    ): VideoStoryboard {
        val input = content {
            inlineData(audioBytes, mimeType)
            text(
                buildString {
                    appendLine("Listen carefully to this audio recording and turn it into an engaging $sceneCount-scene visual explainer storyboard in the '${genre.label}' genre.")
                    if (topicHint.isNotBlank()) appendLine("Topic hint: $topicHint")
                    appendLine("Visual style guide: ${genre.promptDirective}")
                    appendLine("Put a concise transcript/overview inside 'summary', and map the progression of the audio evenly into $sceneCount scenes.")
                }
            )
        }
        return parseStoryboardResponse(
            runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model, _ ->
                val buf = StringBuilder()
                model.generateContentStream(input).collect { buf.append(it.text.orEmpty()) }
                buf.toString()
            }
        )
    }

    private fun parseStoryboardResponse(rawJson: String): VideoStoryboard {
        if (rawJson.isBlank()) throw IllegalStateException("Storyboard generation returned empty JSON.")
        val json = JSONObject(rawJson)
        val title = json.optString("title", "Explainer Video").trim().ifBlank { "Explainer Video" }
        val summary = json.optString("summary", "").trim()
        val arr = json.getJSONArray("scenes")
        val scenes = (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            StoryboardScene(
                sceneTitle = o.optString("sceneTitle", "Scene ${idx + 1}").trim(),
                narration = o.optString("narration", "").trim(),
                visualPrompt = o.optString("visualPrompt", "").trim(),
                caption = o.optString("caption", o.optString("sceneTitle", "")).trim()
            )
        }
        if (scenes.isEmpty()) throw IllegalStateException("No storyboard scenes were generated.")
        return VideoStoryboard(title = title, summary = summary, scenes = scenes)
    }

    /**
     * Generates a real bitmap using `gemini-nano-banana-2.1`.
     * Never catches exceptions to return mock/procedural drawings.
     */
    suspend fun generateImage(
        prompt: String,
        genre: VideoGenre,
        aspectRatio: StudioAspect = StudioAspect.SQUARE
    ): Bitmap {
        val fullPrompt = "${genre.promptDirective}. Subject: ${prompt.trim()}"
        val model = createImageModel(aspectRatio.ratio)
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(fullPrompt)
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        }
        return bitmap ?: throw IllegalStateException(
            "No image was returned by $MODEL_IMAGE. Ensure Firebase Blaze billing and App Check are enabled for image generation."
        )
    }

    suspend fun editImage(
        inputBitmap: Bitmap,
        instruction: String,
        genre: VideoGenre
    ): Bitmap {
        val model = createImageModel(null)
        val input = content {
            image(inputBitmap)
            text("${genre.promptDirective}. Edit instruction: ${instruction.trim()}")
        }
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(input)
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        }
        return bitmap ?: throw IllegalStateException("No edited image was returned by $MODEL_IMAGE.")
    }
}
