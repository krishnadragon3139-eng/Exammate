package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

data class VideoMetadata(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val thumbnail: Bitmap?
)

data class AudioMetadata(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long
)

object MediaExportHelper {
    const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // Stay safely below Gemini 20MB inline limit

    fun exportsDir(context: Context): File =
        File(context.cacheDir, "studio_exports").apply { mkdirs() }

    fun queryDisplayName(context: Context, uri: Uri, fallback: String): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
                }
        }.getOrNull() ?: fallback
    }

    fun querySizeBytes(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getLong(0) else -1L
                }
        }.getOrNull()?.takeIf { it >= 0L } ?: runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
    }

    suspend fun inspectVideo(context: Context, uri: Uri): VideoMetadata = withContext(Dispatchers.IO) {
        val name = queryDisplayName(context, uri, "video.mp4")
        val mime = context.contentResolver.getType(uri) ?: "video/mp4"
        val size = querySizeBytes(context, uri)
        val retriever = MediaMetadataRetriever()
        var duration = 0L
        var width = 0
        var height = 0
        var thumb: Bitmap? = null
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rawThumb = retriever.getFrameAtTime(min(1_000_000L, duration * 500L), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            thumb = rawThumb?.let { scaleDown(it, 720) }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        VideoMetadata(uri, name, mime, duration, size, width, height, thumb)
    }

    suspend fun inspectAudio(context: Context, uri: Uri): AudioMetadata = withContext(Dispatchers.IO) {
        val name = queryDisplayName(context, uri, "audio.m4a")
        val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
        val size = querySizeBytes(context, uri)
        val retriever = MediaMetadataRetriever()
        var duration = 0L
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        AudioMetadata(uri, name, mime, duration, size)
    }

    suspend fun readUriBytesIfSmall(
        context: Context,
        uri: Uri,
        maxBytes: Int = MAX_INLINE_BYTES
    ): ByteArray? = withContext(Dispatchers.IO) {
        val declaredSize = querySizeBytes(context, uri)
        if (declaredSize > maxBytes) return@withContext null
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@withContext null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    suspend fun extractVideoKeyframes(
        context: Context,
        uri: Uri,
        maxFrames: Int = 6
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val frames = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) return@withContext emptyList()
            val count = maxFrames.coerceIn(1, 8)
            for (i in 0 until count) {
                val frac = (i + 0.5) / count.toDouble()
                val timeUs = (durationMs * 1000.0 * frac).toLong()
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) frames.add(scaleDown(frame, 800))
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxEdge: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sample = 1
                val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                while (largest / sample > maxEdge * 2) sample *= 2
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null
                scaleDown(bmp, maxEdge)
            }.getOrNull()
        }

    fun scaleDown(src: Bitmap, maxEdge: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxEdge || largest <= 0) return src
        val ratio = maxEdge.toFloat() / largest.toFloat()
        val targetW = (src.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    fun writeBitmapPng(context: Context, bitmap: Bitmap, fileName: String): File {
        val outFile = File(exportsDir(context), fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        return outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = displayName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(40).ifBlank { "exammate_art" }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ExamMate")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create gallery entry.")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    } ?: error("Could not write image file.")
                    "Saved to Pictures/ExamMate/$safeName.png"
                } else {
                    val file = writeBitmapPng(context, bitmap, "$safeName.png")
                    shareFile(context, file, "image/png", "Save or share image")
                    "Ready to save or share."
                }
            }
        }

    suspend fun saveVideoToGallery(context: Context, videoFile: File, displayName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = displayName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(40).ifBlank { "exammate_video" }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, "$safeName.mp4")
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ExamMate")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create video entry.")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        videoFile.inputStream().use { it.copyTo(out) }
                    } ?: error("Could not write video file.")
                    "Saved to Movies/ExamMate/$safeName.mp4"
                } else {
                    shareFile(context, videoFile, "video/mp4", "Save or share video")
                    "Ready to save or share."
                }
            }
        }

    suspend fun saveAudioToDownloads(context: Context, audioFile: File, displayName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = displayName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(40).ifBlank { "exammate_audio" }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, "$safeName.m4a")
                        put(MediaStore.Downloads.MIME_TYPE, "audio/mp4")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ExamMate")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create download entry.")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        audioFile.inputStream().use { it.copyTo(out) }
                    } ?: error("Could not write audio file.")
                    "Saved to Downloads/ExamMate/$safeName.m4a"
                } else {
                    shareFile(context, audioFile, "audio/mp4", "Save or share audio")
                    "Ready to save or share."
                }
            }
        }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSec = ms / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%d:%02d".format(min, sec)
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) "%.1f MB".format(mb) else "${kb.toInt()} KB"
    }
}
