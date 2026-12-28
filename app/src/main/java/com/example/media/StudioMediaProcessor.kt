package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.ai.StoryboardScene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

data class ExtractedAudioResult(
    val file: File,
    val mimeType: String,
    val durationMs: Long,
    val sampleRate: Int,
    val channelCount: Int
)

/**
 * Real on-device Android media processor:
 * - Video -> Audio extraction using MediaExtractor + MediaMuxer (.m4a)
 * - Spoken narration synthesis using Android TextToSpeech (.wav)
 * - Text -> Video & Audio -> Video MP4 encoding using MediaCodec (H.264 Surface + AAC) + MediaMuxer
 */
object StudioMediaProcessor {

    private const val VIDEO_MIME = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val AUDIO_MIME = MediaFormat.MIMETYPE_AUDIO_AAC
    private const val TIMEOUT_US = 10_000L

    /**
     * Extracts the real audio track from any video URI into a playable .m4a file.
     * Supports direct lossless AAC copy when the source track is already MP4-compatible AAC.
     */
    suspend fun extractAudioFromVideo(
        context: Context,
        videoUri: Uri,
        outputFile: File
    ): ExtractedAudioResult = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                throw IllegalStateException("This video does not contain an audio track.")
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            val sampleRate = audioFormat.optInt(MediaFormat.KEY_SAMPLE_RATE, 44100)
            val channels = audioFormat.optInt(MediaFormat.KEY_CHANNEL_COUNT, 1)
            val durationUs = audioFormat.optLong(MediaFormat.KEY_DURATION, 0L)

            extractor.selectTrack(audioTrackIndex)
            if (outputFile.exists()) outputFile.delete()

            if (mime == AUDIO_MIME) {
                // Fast lossless AAC extraction directly into M4A container
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val dstTrack = muxer.addTrack(audioFormat)
                muxer.start()

                val maxInput = audioFormat.optInt(MediaFormat.KEY_MAX_INPUT_SIZE, 256 * 1024).coerceAtLeast(64 * 1024)
                val buffer = ByteBuffer.allocate(maxInput)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else 0
                    muxer.writeSampleData(dstTrack, buffer, info)
                    extractor.advance()
                }
                muxer.stop()
                muxer.release()
                muxer = null
            } else {
                // Transcode non-AAC audio (e.g. PCM/Opus/MP3/Vorbis) to AAC-LC inside M4A
                val pcm = decodeAudioTrackToPcm(extractor, audioFormat)
                encodePcmToM4a(pcm.samples, pcm.sampleRate, pcm.channels, outputFile)
            }

            ExtractedAudioResult(
                file = outputFile,
                mimeType = "audio/mp4",
                durationMs = (durationUs / 1000L).coerceAtLeast(0L),
                sampleRate = sampleRate,
                channelCount = channels
            )
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Synthesizes spoken narration for a single scene into a WAV file using on-device TTS.
     * Returns true when a valid non-empty WAV file was written.
     */
    suspend fun synthesizeNarrationWav(
        context: Context,
        text: String,
        outputFile: File
    ): Boolean {
        val clean = text.trim()
        if (clean.isBlank()) return false
        return withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine { cont ->
                var ttsRef: TextToSpeech? = null
                val utteranceId = UUID.randomUUID().toString()
                fun cleanup() {
                    runCatching { ttsRef?.stop() }
                    runCatching { ttsRef?.shutdown() }
                    ttsRef = null
                }
                cont.invokeOnCancellation { cleanup() }
                try {
                    ttsRef = TextToSpeech(context.applicationContext) { status ->
                        if (status != TextToSpeech.SUCCESS) {
                            cleanup()
                            if (cont.isActive) cont.resume(false)
                            return@TextToSpeech
                        }
                        val tts = ttsRef ?: run {
                            if (cont.isActive) cont.resume(false)
                            return@TextToSpeech
                        }
                        tts.language = Locale.US
                        tts.setSpeechRate(0.98f)
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) {}
                            override fun onDone(id: String?) {
                                if (id == utteranceId) {
                                    val ok = outputFile.exists() && outputFile.length() > 1024L
                                    cleanup()
                                    if (cont.isActive) cont.resume(ok)
                                }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(id: String?) {
                                if (id == utteranceId) {
                                    cleanup()
                                    if (cont.isActive) cont.resume(false)
                                }
                            }
                            override fun onError(id: String?, errorCode: Int) {
                                if (id == utteranceId) {
                                    cleanup()
                                    if (cont.isActive) cont.resume(false)
                                }
                            }
                        })
                        if (outputFile.exists()) outputFile.delete()
                        val res = tts.synthesizeToFile(clean, null, outputFile, utteranceId)
                        if (res != TextToSpeech.SUCCESS) {
                            cleanup()
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                } catch (_: Exception) {
                    cleanup()
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    /**
     * Assembles scenes + real bitmaps + optional narration WAVs OR an external audio URI
     * into a playable H.264 + AAC MP4 file using MediaCodec (Surface input) + MediaMuxer.
     */
    suspend fun assembleMp4Video(
        context: Context,
        scenes: List<StoryboardScene>,
        bitmaps: List<Bitmap>,
        narrationWavs: List<File?> = emptyList(),
        externalAudioUri: Uri? = null,
        outputFile: File,
        width: Int = 960,
        height: Int = 540,
        fps: Int = 18,
        onProgress: (String) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        require(scenes.isNotEmpty() && bitmaps.size == scenes.size) {
            "Each storyboard scene must have a matching frame image."
        }
        if (outputFile.exists()) outputFile.delete()

        // 1. Prepare audio track (either concatenated TTS narration WAVs OR extracted external audio)
        val tempAudioFile = File(outputFile.parentFile, "tmp_audio_${System.currentTimeMillis()}.m4a")
        var hasAudio = false
        val sceneDurationsMs: List<Long>

        if (externalAudioUri != null) {
            onProgress("Preparing audio track…")
            val extracted = runCatching {
                extractAudioFromVideo(context, externalAudioUri, tempAudioFile)
            }.getOrNull()
            if (extracted != null && tempAudioFile.exists() && tempAudioFile.length() > 1024L) {
                hasAudio = true
                val totalMs = extracted.durationMs.coerceIn(scenes.size * 2500L, 180_000L)
                val perScene = (totalMs / scenes.size).coerceAtLeast(2500L)
                sceneDurationsMs = List(scenes.size) { perScene }
            } else {
                sceneDurationsMs = List(scenes.size) { 4500L }
            }
        } else if (narrationWavs.any { it != null && it.exists() && it.length() > 1024L }) {
            onProgress("Combining narration audio…")
            val parsedWavs = narrationWavs.map { wav -> wav?.let { parseWavPcm(it) } }
            val targetRate = parsedWavs.firstNotNullOfOrNull { it?.sampleRate } ?: 22050
            val targetChannels = 1
            val combinedPcm = ByteArrayOutputStream()
            val durations = mutableListOf<Long>()

            parsedWavs.forEach { wav ->
                val minBytesPerSec = targetRate * targetChannels * 2
                val targetDurMs: Long
                if (wav != null && wav.samples.isNotEmpty()) {
                    val mono = toMonoPcm(wav.samples, wav.channels)
                    val resampled = if (wav.sampleRate != targetRate) {
                        resamplePcm16(mono, wav.sampleRate, targetRate)
                    } else mono
                    val durMs = (resampled.size.toLong() * 1000L) / minBytesPerSec
                    val padDurMs = (durMs + 450L).coerceIn(3200L, 16_000L)
                    targetDurMs = padDurMs
                    combinedPcm.write(resampled)
                    val targetBytes = ((padDurMs * minBytesPerSec) / 1000L).toInt()
                    val padBytes = (targetBytes - resampled.size).coerceAtLeast(0)
                    if (padBytes > 0) combinedPcm.write(ByteArray(padBytes))
                } else {
                    targetDurMs = 4000L
                    combinedPcm.write(ByteArray(((targetDurMs * minBytesPerSec) / 1000L).toInt()))
                }
                durations.add(targetDurMs)
            }
            sceneDurationsMs = durations
            runCatching {
                encodePcmToM4a(combinedPcm.toByteArray(), targetRate, targetChannels, tempAudioFile)
                hasAudio = tempAudioFile.exists() && tempAudioFile.length() > 1024L
            }
        } else {
            sceneDurationsMs = List(scenes.size) { 4500L }
        }

        // 2. Encode silent video track first (H.264 via Surface input)
        val tempVideoFile = if (hasAudio) {
            File(outputFile.parentFile, "tmp_video_${System.currentTimeMillis()}.mp4")
        } else outputFile

        onProgress("Encoding HD video frames…")
        encodeScenesToH264Mp4(
            scenes = scenes,
            bitmaps = bitmaps,
            sceneDurationsMs = sceneDurationsMs,
            outputFile = tempVideoFile,
            width = width,
            height = height,
            fps = fps,
            onProgress = onProgress
        )

        // 3. Mux video + audio cleanly into final MP4
        if (hasAudio) {
            try {
                onProgress("Muxing video and audio…")
                muxVideoAndAudio(tempVideoFile, tempAudioFile, outputFile)
            } finally {
                runCatching { tempVideoFile.delete() }
                runCatching { tempAudioFile.delete() }
            }
        }
        outputFile
    }

    private fun encodeScenesToH264Mp4(
        scenes: List<StoryboardScene>,
        bitmaps: List<Bitmap>,
        sceneDurationsMs: List<Long>,
        outputFile: File,
        width: Int,
        height: Int,
        fps: Int,
        onProgress: (String) -> Unit
    ) {
        val videoFormat = MediaFormat.createVideoFormat(VIDEO_MIME, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val encoder = MediaCodec.createEncoderByType(VIDEO_MIME)
        encoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        encoder.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) encoder.signalEndOfInputStream()
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) throw IllegalStateException("Output format changed twice")
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIndex >= 0 -> {
                        val encoded = encoder.getOutputBuffer(outIndex)
                        if (encoded != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            if (muxerStarted) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                        }
                        encoder.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(188, 12, 12, 16) }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 20, 20, 24) }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 210, 228)
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        try {
            scenes.forEachIndexed { sIdx, scene ->
                onProgress("Rendering scene ${sIdx + 1} of ${scenes.size}…")
                val srcBitmap = bitmaps[sIdx]
                val durationMs = sceneDurationsMs.getOrElse(sIdx) { 4500L }
                val totalFrames = ((durationMs * fps) / 1000L).toInt().coerceAtLeast(fps * 2)
                val captionText = scene.caption.ifBlank { scene.sceneTitle }
                val layout = StaticLayout.Builder
                    .obtain(captionText, 0, captionText.length, captionPaint, width - 88)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(2)
                    .build()

                for (f in 0 until totalFrames) {
                    val t = f.toFloat() / totalFrames.toFloat().coerceAtLeast(1f)
                    val zoom = 1.0f + 0.065f * t // Smooth Ken Burns subtle push-in
                    val canvas: Canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawColor(Color.BLACK)
                        drawCenterCropZoomed(canvas, srcBitmap, width, height, zoom, bitmapPaint)

                        // Top-left scene counter pill
                        val badge = String.format(Locale.US, "%02d / %02d", sIdx + 1, scenes.size)
                        val badgeW = pillTextPaint.measureText(badge) + 34f
                        canvas.drawRoundRect(RectF(28f, 24f, 28f + badgeW, 64f), 10f, 10f, pillPaint)
                        canvas.drawText(badge, 45f, 51f, pillTextPaint)

                        // Crisp bottom caption strip
                        val stripTop = height - 118f
                        canvas.drawRect(0f, stripTop, width.toFloat(), height.toFloat(), scrimPaint)
                        canvas.drawText(scene.sceneTitle.uppercase(Locale.US), 44f, stripTop + 34f, titlePaint)
                        canvas.save()
                        canvas.translate(44f, stripTop + 44f)
                        layout.draw(canvas)
                        canvas.restore()

                        // Subtle fade-in on first 8 frames of each scene
                        if (f < 8) {
                            val alpha = ((1f - f / 8f) * 200f).toInt().coerceIn(0, 200)
                            canvas.drawColor(Color.argb(alpha, 10, 10, 12))
                        }
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drainEncoder(false)
                }
            }
            drainEncoder(true)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun drawCenterCropZoomed(
        canvas: Canvas,
        bmp: Bitmap,
        canvasW: Int,
        canvasH: Int,
        zoom: Float,
        paint: Paint
    ) {
        val bw = bmp.width.toFloat().coerceAtLeast(1f)
        val bh = bmp.height.toFloat().coerceAtLeast(1f)
        val scale = max(canvasW / bw, canvasH / bh) * zoom
        val drawW = bw * scale
        val drawH = bh * scale
        val left = (canvasW - drawW) / 2f
        val top = (canvasH - drawH) / 2f
        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun muxVideoAndAudio(videoFile: File, audioFile: File, outputFile: File) {
        val vExt = MediaExtractor()
        val aExt = MediaExtractor()
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            vExt.setDataSource(videoFile.absolutePath)
            aExt.setDataSource(audioFile.absolutePath)

            var vFormat: MediaFormat? = null
            var vSrcIdx = -1
            for (i in 0 until vExt.trackCount) {
                val f = vExt.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")) {
                    vSrcIdx = i
                    vFormat = f
                    break
                }
            }
            var aFormat: MediaFormat? = null
            var aSrcIdx = -1
            for (i in 0 until aExt.trackCount) {
                val f = aExt.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    aSrcIdx = i
                    aFormat = f
                    break
                }
            }
            require(vSrcIdx >= 0 && vFormat != null) { "Encoded video track missing." }
            vExt.selectTrack(vSrcIdx)
            val vDst = muxer.addTrack(vFormat)
            val aDst = if (aSrcIdx >= 0 && aFormat != null) {
                aExt.selectTrack(aSrcIdx)
                muxer.addTrack(aFormat)
            } else -1

            val maxVideoDurationUs = vFormat.optLong(MediaFormat.KEY_DURATION, Long.MAX_VALUE)
            muxer.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val sz = vExt.readSampleData(buffer, 0)
                if (sz < 0) break
                info.offset = 0
                info.size = sz
                info.presentationTimeUs = vExt.sampleTime.coerceAtLeast(0L)
                info.flags = if ((vExt.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(vDst, buffer, info)
                vExt.advance()
            }

            if (aDst >= 0) {
                while (true) {
                    val sz = aExt.readSampleData(buffer, 0)
                    if (sz < 0) break
                    val pts = aExt.sampleTime.coerceAtLeast(0L)
                    if (pts > maxVideoDurationUs + 500_000L) break
                    info.offset = 0
                    info.size = sz
                    info.presentationTimeUs = pts
                    info.flags = if ((aExt.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else 0
                    muxer.writeSampleData(aDst, buffer, info)
                    aExt.advance()
                }
            }
        } finally {
            runCatching { muxer.stop() }
            runCatching { muxer.release() }
            runCatching { vExt.release() }
            runCatching { aExt.release() }
        }
    }

    // --- PCM / WAV / AAC helpers ---

    private data class PcmData(val samples: ByteArray, val sampleRate: Int, val channels: Int)

    private fun parseWavPcm(wavFile: File): PcmData? = runCatching {
        val bytes = wavFile.readBytes()
        if (bytes.size < 44) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4)
        val wave = String(bytes, 8, 4)
        if (riff != "RIFF" || wave != "WAVE") return null
        var channels = 1
        var sampleRate = 22050
        var offset = 12
        var dataOffset = -1
        var dataSize = 0
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4)
            val chunkSize = bb.getInt(offset + 4)
            if (id == "fmt " && offset + 24 <= bytes.size) {
                channels = bb.getShort(offset + 10).toInt().coerceAtLeast(1)
                sampleRate = bb.getInt(offset + 12).coerceAtLeast(8000)
            } else if (id == "data") {
                dataOffset = offset + 8
                dataSize = min(chunkSize.coerceAtLeast(0), bytes.size - dataOffset)
                break
            }
            offset += 8 + chunkSize + (chunkSize % 2)
        }
        if (dataOffset < 0 || dataSize <= 0) return null
        PcmData(bytes.copyOfRange(dataOffset, dataOffset + dataSize), sampleRate, channels)
    }.getOrNull()

    private fun toMonoPcm(pcm: ByteArray, channels: Int): ByteArray {
        if (channels <= 1) return pcm
        val src = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        val frames = pcm.size / (2 * channels)
        val out = ByteBuffer.allocate(frames * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            var sum = 0
            for (c in 0 until channels) sum += src.short.toInt()
            out.putShort((sum / channels).toShort())
        }
        return out.array()
    }

    private fun resamplePcm16(mono: ByteArray, srcRate: Int, dstRate: Int): ByteArray {
        if (srcRate == dstRate || mono.size < 2) return mono
        val srcSamples = mono.size / 2
        val dstSamples = ((srcSamples.toLong() * dstRate) / srcRate).toInt().coerceAtLeast(1)
        val inBuf = ByteBuffer.wrap(mono).order(ByteOrder.LITTLE_ENDIAN)
        val outBuf = ByteBuffer.allocate(dstSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until dstSamples) {
            val srcPos = (i.toDouble() * srcRate) / dstRate
            val idx = srcPos.toInt().coerceIn(0, srcSamples - 1)
            outBuf.putShort(inBuf.getShort(idx * 2))
        }
        return outBuf.array()
    }

    private fun decodeAudioTrackToPcm(extractor: MediaExtractor, format: MediaFormat): PcmData {
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        val decoder = MediaCodec.createDecoderByType(mime)
        decoder.configure(format, null, null, 0)
        decoder.start()

        val pcmOut = ByteArrayOutputStream()
        var outSampleRate = format.optInt(MediaFormat.KEY_SAMPLE_RATE, 44100)
        var outChannels = format.optInt(MediaFormat.KEY_CHANNEL_COUNT, 1)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false

        try {
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val read = extractor.readSampleData(inBuf, 0)
                            if (read < 0) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, read, extractor.sampleTime.coerceAtLeast(0L), 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val nf = decoder.outputFormat
                        outSampleRate = nf.optInt(MediaFormat.KEY_SAMPLE_RATE, outSampleRate)
                        outChannels = nf.optInt(MediaFormat.KEY_CHANNEL_COUNT, outChannels)
                    }
                    outIdx >= 0 -> {
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk, 0, info.size)
                            pcmOut.write(chunk)
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
                // Safety cap (~3 min of uncompressed audio)
                if (pcmOut.size() > 32 * 1024 * 1024) break
            }
        } finally {
            runCatching { decoder.stop() }
            runCatching { decoder.release() }
        }
        return PcmData(pcmOut.toByteArray(), outSampleRate, outChannels)
    }

    private fun encodePcmToM4a(pcm: ByteArray, sampleRate: Int, channels: Int, outputFile: File) {
        val safeChannels = channels.coerceIn(1, 2)
        val encFormat = MediaFormat.createAudioFormat(AUDIO_MIME, sampleRate, safeChannels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32 * 1024)
        }
        val encoder = MediaCodec.createEncoderByType(AUDIO_MIME)
        encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        if (outputFile.exists()) outputFile.delete()
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIdx = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        val bytesPerFrame = safeChannels * 2
        var offset = 0
        var inputDone = false
        var outputDone = false

        try {
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = pcm.size - offset
                            if (remaining <= 0) {
                                encoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val toCopy = min(remaining, inBuf.capacity())
                                inBuf.put(pcm, offset, toCopy)
                                val ptsUs = ((offset / bytesPerFrame).toLong() * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, toCopy, ptsUs, 0)
                                offset += toCopy
                            }
                        }
                    }
                }
                val outIdx = encoder.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIdx = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIdx, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun MediaFormat.optInt(key: String, default: Int): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(default) else default

    private fun MediaFormat.optLong(key: String, default: Long): Long =
        if (containsKey(key)) runCatching { getLong(key) }.getOrDefault(default) else default
}
