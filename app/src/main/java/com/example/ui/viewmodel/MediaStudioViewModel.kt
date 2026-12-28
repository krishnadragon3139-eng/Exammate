package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MediaAiEngine
import com.example.ai.StudioAspect
import com.example.ai.VideoGenre
import com.example.ai.VideoStoryboard
import com.example.media.AudioMetadata
import com.example.media.ExtractedAudioResult
import com.example.media.MediaExportHelper
import com.example.media.StudioMediaProcessor
import com.example.media.VideoMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface StudioTextResultState {
    data object Idle : StudioTextResultState
    data class Loading(val status: String, val partial: String = "") : StudioTextResultState
    data class Success(val text: String, val modelUsed: String) : StudioTextResultState
    data class Error(val message: String) : StudioTextResultState
}

sealed interface StudioImageState {
    data object Idle : StudioImageState
    data object Loading : StudioImageState
    data class Success(val bitmap: Bitmap, val prompt: String, val genre: VideoGenre) : StudioImageState
    data class Error(val message: String) : StudioImageState
}

sealed interface StudioAudioExtractState {
    data object Idle : StudioAudioExtractState
    data object Extracting : StudioAudioExtractState
    data class Success(val result: ExtractedAudioResult) : StudioAudioExtractState
    data class Error(val message: String) : StudioAudioExtractState
}

sealed interface StudioVideoGenState {
    data object Idle : StudioVideoGenState
    data class Working(
        val stepMessage: String,
        val storyboard: VideoStoryboard? = null,
        val completedFrames: Int = 0,
        val totalFrames: Int = 0
    ) : StudioVideoGenState
    data class Success(
        val mp4File: File,
        val storyboard: VideoStoryboard,
        val framePreviews: List<Bitmap>,
        val genre: VideoGenre
    ) : StudioVideoGenState
    data class Error(val message: String, val storyboard: VideoStoryboard? = null) : StudioVideoGenState
}

class MediaStudioViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val tag = "MediaStudioVM"
    private val ai = MediaAiEngine()

    // Selected media metadata
    private val _pickedVideoMeta = MutableStateFlow<VideoMetadata?>(null)
    val pickedVideoMeta: StateFlow<VideoMetadata?> = _pickedVideoMeta.asStateFlow()

    private val _pickedAudioMeta = MutableStateFlow<AudioMetadata?>(null)
    val pickedAudioMeta: StateFlow<AudioMetadata?> = _pickedAudioMeta.asStateFlow()

    private val _pickedImageBitmap = MutableStateFlow<Bitmap?>(null)
    val pickedImageBitmap: StateFlow<Bitmap?> = _pickedImageBitmap.asStateFlow()

    private val _pickedEditRefBitmap = MutableStateFlow<Bitmap?>(null)
    val pickedEditRefBitmap: StateFlow<Bitmap?> = _pickedEditRefBitmap.asStateFlow()

    private val _userSlideshowBitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val userSlideshowBitmaps: StateFlow<List<Bitmap>> = _userSlideshowBitmaps.asStateFlow()

    // Tool states
    private val _videoToTextState = MutableStateFlow<StudioTextResultState>(StudioTextResultState.Idle)
    val videoToTextState: StateFlow<StudioTextResultState> = _videoToTextState.asStateFlow()

    private val _imageToTextState = MutableStateFlow<StudioTextResultState>(StudioTextResultState.Idle)
    val imageToTextState: StateFlow<StudioTextResultState> = _imageToTextState.asStateFlow()

    private val _textToImageState = MutableStateFlow<StudioImageState>(StudioImageState.Idle)
    val textToImageState: StateFlow<StudioImageState> = _textToImageState.asStateFlow()

    private val _videoToAudioState = MutableStateFlow<StudioAudioExtractState>(StudioAudioExtractState.Idle)
    val videoToAudioState: StateFlow<StudioAudioExtractState> = _videoToAudioState.asStateFlow()

    private val _textToVideoState = MutableStateFlow<StudioVideoGenState>(StudioVideoGenState.Idle)
    val textToVideoState: StateFlow<StudioVideoGenState> = _textToVideoState.asStateFlow()

    private val _audioToVideoState = MutableStateFlow<StudioVideoGenState>(StudioVideoGenState.Idle)
    val audioToVideoState: StateFlow<StudioVideoGenState> = _audioToVideoState.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    fun consumeToast() { _toast.value = null }

    fun selectVideo(uri: Uri) {
        viewModelScope.launch {
            val meta = MediaExportHelper.inspectVideo(getApplication(), uri)
            _pickedVideoMeta.value = meta
            _videoToTextState.value = StudioTextResultState.Idle
            _videoToAudioState.value = StudioAudioExtractState.Idle
        }
    }

    fun selectAudio(uri: Uri) {
        viewModelScope.launch {
            val meta = MediaExportHelper.inspectAudio(getApplication(), uri)
            _pickedAudioMeta.value = meta
            _audioToVideoState.value = StudioVideoGenState.Idle
        }
    }

    fun selectImageForOcr(uri: Uri) {
        viewModelScope.launch {
            val bmp = MediaExportHelper.loadScaledBitmap(getApplication(), uri, 1280)
            if (bmp == null) {
                _toast.value = "Could not load selected image."
                return@launch
            }
            _pickedImageBitmap.value = bmp
            _imageToTextState.value = StudioTextResultState.Idle
        }
    }

    fun selectEditReferenceImage(uri: Uri?) {
        if (uri == null) {
            _pickedEditRefBitmap.value = null
            return
        }
        viewModelScope.launch {
            val bmp = MediaExportHelper.loadScaledBitmap(getApplication(), uri, 1024)
            _pickedEditRefBitmap.value = bmp
            if (bmp == null) _toast.value = "Could not load reference image."
        }
    }

    fun addSlideshowPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loaded = uris.take(6).mapNotNull { MediaExportHelper.loadScaledBitmap(getApplication(), it, 1080) }
            if (loaded.isEmpty()) {
                _toast.value = "Could not load selected photos."
                return@launch
            }
            _userSlideshowBitmaps.value = loaded
        }
    }

    fun clearSlideshowPhotos() {
        _userSlideshowBitmaps.value = emptyList()
    }

    // --- 1. Image -> Text ---
    fun runImageToText(modeLabel: String) {
        val bmp = _pickedImageBitmap.value ?: run {
            _toast.value = "Pick an image first."
            return
        }
        val prompt = when (modeLabel) {
            "OCR" -> "Transcribe ALL visible text, formulas, and labels from this image accurately, preserving structure."
            "Solve" -> "Read the problem or equation shown in this image and solve it step by step with the final answer clearly highlighted."
            "Summary" -> "Summarize the handwritten or printed notes in this image into crisp bullet-point revision notes."
            else -> "Explain every concept, diagram, label, and relationship shown in this image in clear student-friendly Markdown."
        }
        viewModelScope.launch {
            _imageToTextState.value = StudioTextResultState.Loading("Analyzing image…")
            try {
                val res = ai.analyzeImage(bmp, prompt) { partial ->
                    _imageToTextState.value = StudioTextResultState.Loading("Streaming analysis…", partial)
                }
                _imageToTextState.value = StudioTextResultState.Success(res.text, res.modelUsed)
            } catch (e: TimeoutCancellationException) {
                _imageToTextState.value = StudioTextResultState.Error("Image analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Image->Text failed", e)
                _imageToTextState.value = StudioTextResultState.Error(e.localizedMessage ?: "Image analysis failed.")
            }
        }
    }

    // --- 2. Video -> Text ---
    fun runVideoToText(modeLabel: String) {
        val meta = _pickedVideoMeta.value ?: run {
            _toast.value = "Pick a video first."
            return
        }
        val prompt = when (modeLabel) {
            "Notes" -> "Convert this video into structured, exam-ready study notes with headings, definitions, and key formulas."
            "Scenes" -> "Create a clear scene-by-scene breakdown describing what happens and what key points are taught."
            "Quiz Ideas" -> "Extract key concepts from this video and propose 5 high-yield multiple-choice quiz questions with answers."
            else -> "Provide an accurate transcript summary covering spoken points, visible text, and core takeaways from this video."
        }
        viewModelScope.launch {
            _videoToTextState.value = StudioTextResultState.Loading("Reading video…")
            try {
                val ctx = getApplication<Application>()
                val inlineBytes = MediaExportHelper.readUriBytesIfSmall(ctx, meta.uri)
                val res = if (inlineBytes != null) {
                    _videoToTextState.value = StudioTextResultState.Loading("Analyzing video with Gemini…")
                    ai.analyzeVideoInline(inlineBytes, meta.mimeType, prompt) { partial ->
                        _videoToTextState.value = StudioTextResultState.Loading("Transcribing & summarizing…", partial)
                    }
                } else {
                    _videoToTextState.value = StudioTextResultState.Loading("Video > 18 MB — extracting keyframes…")
                    val frames = MediaExportHelper.extractVideoKeyframes(ctx, meta.uri, maxFrames = 6)
                    if (frames.isEmpty()) throw IllegalStateException("Could not extract frames from this video.")
                    ai.analyzeVideoKeyframes(frames, meta.durationMs / 1000L, prompt) { partial ->
                        _videoToTextState.value = StudioTextResultState.Loading("Analyzing keyframes…", partial)
                    }
                }
                _videoToTextState.value = StudioTextResultState.Success(res.text, res.modelUsed)
            } catch (e: TimeoutCancellationException) {
                _videoToTextState.value = StudioTextResultState.Error("Video analysis timed out. Try a shorter clip.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Video->Text failed", e)
                _videoToTextState.value = StudioTextResultState.Error(e.localizedMessage ?: "Video analysis failed.")
            }
        }
    }

    // --- 3. Text -> Image (gemini-nano-banana-2.1) ---
    fun generateImage(prompt: String, genre: VideoGenre, aspect: StudioAspect) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _toast.value = "Describe the image you want to generate."
            return
        }
        val refBitmap = _pickedEditRefBitmap.value
        viewModelScope.launch {
            _textToImageState.value = StudioImageState.Loading
            try {
                val bmp = if (refBitmap != null) {
                    ai.editImage(refBitmap, clean, genre)
                } else {
                    ai.generateImage(clean, genre, aspect)
                }
                _textToImageState.value = StudioImageState.Success(bmp, clean, genre)
            } catch (e: TimeoutCancellationException) {
                _textToImageState.value = StudioImageState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Text->Image failed", e)
                _textToImageState.value = StudioImageState.Error(
                    e.localizedMessage ?: "Image generation failed. Check App Check and Firebase Blaze billing."
                )
            }
        }
    }

    // --- 4. Video -> Audio (.m4a via MediaExtractor + MediaMuxer) ---
    fun extractAudio() {
        val meta = _pickedVideoMeta.value ?: run {
            _toast.value = "Pick a video first."
            return
        }
        viewModelScope.launch {
            _videoToAudioState.value = StudioAudioExtractState.Extracting
            try {
                val ctx = getApplication<Application>()
                val baseName = meta.displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(28)
                val outFile = File(MediaExportHelper.exportsDir(ctx), "${baseName}_${System.currentTimeMillis()}.m4a")
                val result = StudioMediaProcessor.extractAudioFromVideo(ctx, meta.uri, outFile)
                _videoToAudioState.value = StudioAudioExtractState.Success(result)
                _toast.value = "Audio extracted to M4A."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Video->Audio failed", e)
                _videoToAudioState.value = StudioAudioExtractState.Error(
                    e.localizedMessage ?: "Could not extract audio from this video."
                )
            }
        }
    }

    fun transcribeExtractedAudio(audioFile: File) {
        viewModelScope.launch {
            _videoToTextState.value = StudioTextResultState.Loading("Transcribing extracted audio…")
            try {
                val bytes = audioFile.readBytes()
                if (bytes.size > MediaExportHelper.MAX_INLINE_BYTES) {
                    throw IllegalStateException("Audio exceeds the 18 MB inline limit. Try a shorter clip.")
                }
                val res = ai.analyzeAudioInline(
                    audioBytes = bytes,
                    mimeType = "audio/mp4",
                    taskPrompt = "Transcribe the spoken content and summarize key study takeaways."
                ) { partial ->
                    _videoToTextState.value = StudioTextResultState.Loading("Transcribing audio…", partial)
                }
                _videoToTextState.value = StudioTextResultState.Success(res.text, res.modelUsed)
                _toast.value = "Transcript ready under Video → Text."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Audio transcribe failed", e)
                _videoToTextState.value = StudioTextResultState.Error(e.localizedMessage ?: "Audio transcription failed.")
            }
        }
    }

    // --- 5. Text -> Video (NotebookLM-style narrated genre MP4) ---
    fun generateTextToVideo(
        topicOrNotes: String,
        genre: VideoGenre,
        sceneCount: Int,
        useUserPhotos: Boolean
    ) {
        val clean = topicOrNotes.trim()
        if (clean.isBlank()) {
            _toast.value = "Enter a topic or import notebook notes first."
            return
        }
        val customPhotos = _userSlideshowBitmaps.value
        if (useUserPhotos && customPhotos.isEmpty()) {
            _toast.value = "Pick at least one photo for Photo Slideshow mode."
            return
        }

        viewModelScope.launch {
            val ctx = getApplication<Application>()
            var storyboard: VideoStoryboard? = null
            try {
                val count = if (useUserPhotos) customPhotos.size.coerceIn(1, 5) else sceneCount.coerceIn(3, 5)
                _textToVideoState.value = StudioVideoGenState.Working("Writing ${genre.label} storyboard with Gemini…")
                storyboard = ai.generateStoryboardFromText(clean, genre, count)

                val frames = mutableListOf<Bitmap>()
                if (useUserPhotos) {
                    storyboard.scenes.forEachIndexed { i, _ ->
                        frames.add(customPhotos[i % customPhotos.size])
                    }
                } else {
                    storyboard.scenes.forEachIndexed { idx, scene ->
                        _textToVideoState.value = StudioVideoGenState.Working(
                            stepMessage = "Generating ${genre.label} scene ${idx + 1}/${storyboard.scenes.size} (may take 30–60s)…",
                            storyboard = storyboard,
                            completedFrames = idx,
                            totalFrames = storyboard.scenes.size
                        )
                        // Real Gemini image generation — errors propagate visibly (strict mock ban)
                        val img = ai.generateImage(scene.visualPrompt, genre, StudioAspect.LANDSCAPE)
                        frames.add(img)
                    }
                }

                // Synthesize real spoken narration via Android TTS
                val wavFiles = mutableListOf<File?>()
                storyboard.scenes.forEachIndexed { idx, scene ->
                    _textToVideoState.value = StudioVideoGenState.Working(
                        stepMessage = "Synthesizing voice narration ${idx + 1}/${storyboard.scenes.size}…",
                        storyboard = storyboard,
                        completedFrames = frames.size,
                        totalFrames = storyboard.scenes.size
                    )
                    val wav = File(MediaExportHelper.exportsDir(ctx), "tts_${System.currentTimeMillis()}_$idx.wav")
                    val ok = StudioMediaProcessor.synthesizeNarrationWav(ctx, scene.narration, wav)
                    wavFiles.add(if (ok) wav else null)
                }

                val outMp4 = File(MediaExportHelper.exportsDir(ctx), "exammate_${genre.id.lowercase()}_${System.currentTimeMillis()}.mp4")
                StudioMediaProcessor.assembleMp4Video(
                    context = ctx,
                    scenes = storyboard.scenes,
                    bitmaps = frames,
                    narrationWavs = wavFiles,
                    outputFile = outMp4,
                    onProgress = { msg ->
                        _textToVideoState.value = StudioVideoGenState.Working(
                            stepMessage = msg,
                            storyboard = storyboard,
                            completedFrames = frames.size,
                            totalFrames = storyboard.scenes.size
                        )
                    }
                )
                wavFiles.forEach { runCatching { it?.delete() } }

                _textToVideoState.value = StudioVideoGenState.Success(
                    mp4File = outMp4,
                    storyboard = storyboard,
                    framePreviews = frames,
                    genre = genre
                )
                _toast.value = "Video ready! Preview, share, or save."
            } catch (e: TimeoutCancellationException) {
                _textToVideoState.value = StudioVideoGenState.Error("Generation timed out. Try fewer scenes.", storyboard)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Text->Video failed", e)
                _textToVideoState.value = StudioVideoGenState.Error(
                    e.localizedMessage ?: "Video generation failed.",
                    storyboard
                )
            }
        }
    }

    // --- 6. Audio -> Video (Real original audio muxed with AI genre storyboard) ---
    fun generateAudioToVideo(
        topicHint: String,
        genre: VideoGenre,
        sceneCount: Int,
        useUserPhotos: Boolean
    ) {
        val audioMeta = _pickedAudioMeta.value ?: run {
            _toast.value = "Pick an audio file first."
            return
        }
        val customPhotos = _userSlideshowBitmaps.value
        if (useUserPhotos && customPhotos.isEmpty()) {
            _toast.value = "Pick at least one photo for Photo Slideshow mode."
            return
        }

        viewModelScope.launch {
            val ctx = getApplication<Application>()
            var storyboard: VideoStoryboard? = null
            try {
                _audioToVideoState.value = StudioVideoGenState.Working("Listening to audio & building storyboard…")
                val audioBytes = MediaExportHelper.readUriBytesIfSmall(ctx, audioMeta.uri)
                    ?: throw IllegalStateException("Audio file exceeds 18 MB limit. Please select a shorter recording.")

                val count = if (useUserPhotos) customPhotos.size.coerceIn(1, 5) else sceneCount.coerceIn(3, 5)
                storyboard = ai.generateStoryboardFromAudio(audioBytes, audioMeta.mimeType, topicHint, genre, count)

                val frames = mutableListOf<Bitmap>()
                if (useUserPhotos) {
                    storyboard.scenes.forEachIndexed { i, _ ->
                        frames.add(customPhotos[i % customPhotos.size])
                    }
                } else {
                    storyboard.scenes.forEachIndexed { idx, scene ->
                        _audioToVideoState.value = StudioVideoGenState.Working(
                            stepMessage = "Generating ${genre.label} scene ${idx + 1}/${storyboard.scenes.size} (may take 30–60s)…",
                            storyboard = storyboard,
                            completedFrames = idx,
                            totalFrames = storyboard.scenes.size
                        )
                        val img = ai.generateImage(scene.visualPrompt, genre, StudioAspect.LANDSCAPE)
                        frames.add(img)
                    }
                }

                val outMp4 = File(MediaExportHelper.exportsDir(ctx), "exammate_a2v_${genre.id.lowercase()}_${System.currentTimeMillis()}.mp4")
                StudioMediaProcessor.assembleMp4Video(
                    context = ctx,
                    scenes = storyboard.scenes,
                    bitmaps = frames,
                    externalAudioUri = audioMeta.uri,
                    outputFile = outMp4,
                    onProgress = { msg ->
                        _audioToVideoState.value = StudioVideoGenState.Working(
                            stepMessage = msg,
                            storyboard = storyboard,
                            completedFrames = frames.size,
                            totalFrames = storyboard.scenes.size
                        )
                    }
                )

                _audioToVideoState.value = StudioVideoGenState.Success(
                    mp4File = outMp4,
                    storyboard = storyboard,
                    framePreviews = frames,
                    genre = genre
                )
                _toast.value = "Audio-to-Video MP4 ready!"
            } catch (e: TimeoutCancellationException) {
                _audioToVideoState.value = StudioVideoGenState.Error("Audio-to-Video timed out. Try fewer scenes.", storyboard)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Audio->Video failed", e)
                _audioToVideoState.value = StudioVideoGenState.Error(
                    e.localizedMessage ?: "Audio-to-Video failed.",
                    storyboard
                )
            }
        }
    }

    fun sendAudioFileToAudioToVideo(file: File, displayName: String) {
        selectAudio(Uri.fromFile(file))
        _toast.value = "Loaded $displayName into Audio → Video."
    }

    fun saveImage(bitmap: Bitmap, name: String) {
        viewModelScope.launch {
            MediaExportHelper.saveBitmapToGallery(getApplication(), bitmap, name)
                .onSuccess { _toast.value = it }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not save image." }
        }
    }

    fun saveVideo(file: File, name: String) {
        viewModelScope.launch {
            MediaExportHelper.saveVideoToGallery(getApplication(), file, name)
                .onSuccess { _toast.value = it }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not save video." }
        }
    }

    fun saveAudio(file: File, name: String) {
        viewModelScope.launch {
            MediaExportHelper.saveAudioToDownloads(getApplication(), file, name)
                .onSuccess { _toast.value = it }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not save audio." }
        }
    }
}
