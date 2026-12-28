package com.example.ui.screens.studio

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.StudioAspect
import com.example.ai.VideoGenre
import com.example.media.MediaExportHelper
import com.example.media.VideoMetadata
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.LoadingBanner
import com.example.ui.viewmodel.StudioAudioExtractState
import com.example.ui.viewmodel.StudioImageState
import com.example.ui.viewmodel.StudioTextResultState
import java.io.File

@Composable
fun VideoToTextPanel(
    videoMeta: VideoMetadata?,
    state: StudioTextResultState,
    onPickVideo: (android.net.Uri) -> Unit,
    onAnalyze: (String) -> Unit,
    onSaveToNotebook: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var mode by rememberSaveable { mutableStateOf("Summary") }
    val modes = listOf("Summary", "Notes", "Scenes", "Quiz Ideas")

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPickVideo)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Video to Text", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Pick any video to extract its transcript, scene breakdown, or study notes. Videos over 18 MB automatically switch to keyframe analysis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_pick_video_btn"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Outlined.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (videoMeta == null) "Select Video" else "Change Video")
                }

                if (videoMeta != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        videoMeta.thumbnail?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Video thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 88.dp, height = 56.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(videoMeta.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${MediaExportHelper.formatDuration(videoMeta.durationMs)} · ${MediaExportHelper.formatSize(videoMeta.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                Button(
                    onClick = { onAnalyze(mode) },
                    enabled = videoMeta != null && state !is StudioTextResultState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_video_to_text_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Extract Text & Notes")
                }
            }
        }

        StudioTextOutputCard(
            state = state,
            defaultTitle = videoMeta?.displayName?.substringBeforeLast('.') ?: "Video Notes",
            onCopy = {
                clipboard.setText(AnnotatedString(it))
                onNotify("Copied to clipboard")
            },
            onSaveToNotebook = onSaveToNotebook
        )
    }
}

@Composable
fun ImageToTextPanel(
    bitmap: Bitmap?,
    state: StudioTextResultState,
    onPickImage: (android.net.Uri) -> Unit,
    onAnalyze: (String) -> Unit,
    onSaveToNotebook: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var mode by rememberSaveable { mutableStateOf("Explain") }
    val modes = listOf("Explain", "OCR", "Solve", "Summary")

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPickImage)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Image to Text", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Scan handwritten notes, textbook pages, diagrams, or exam questions into structured Markdown text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_pick_image_btn"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (bitmap == null) "Select Image" else "Change Image")
                }

                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected image preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                Button(
                    onClick = { onAnalyze(mode) },
                    enabled = bitmap != null && state !is StudioTextResultState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_image_to_text_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (mode == "OCR") "Extract Text" else "Analyze Image")
                }
            }
        }

        StudioTextOutputCard(
            state = state,
            defaultTitle = "Image $mode Notes",
            onCopy = {
                clipboard.setText(AnnotatedString(it))
                onNotify("Copied to clipboard")
            },
            onSaveToNotebook = onSaveToNotebook
        )
    }
}

@Composable
fun TextToImagePanel(
    state: StudioImageState,
    refBitmap: Bitmap?,
    onPickRefImage: (android.net.Uri?) -> Unit,
    onGenerate: (String, VideoGenre, StudioAspect) -> Unit,
    onSave: (Bitmap, String) -> Unit
) {
    val context = LocalContext.current
    var prompt by rememberSaveable { mutableStateOf("") }
    var genre by rememberSaveable { mutableStateOf(VideoGenre.WHITEBOARD) }
    var aspect by rememberSaveable { mutableStateOf(StudioAspect.LANDSCAPE) }

    val refPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        onPickRefImage(uri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Text to Image", style = MaterialTheme.typography.titleMedium)
                    EditorialTag(text = "Nano Banana 2.1")
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Describe diagram, scene, or illustration") },
                    placeholder = { Text("Photosynthesis light cycle inside a leaf cell") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("studio_image_prompt_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                GenrePickerRow(selected = genre, onSelect = { genre = it })

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ASPECT RATIO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioAspect.entries.forEach { ar ->
                            FilterChip(
                                selected = aspect == ar,
                                onClick = { aspect = ar },
                                label = { Text(ar.label) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            refPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(if (refBitmap == null) "Optional: Edit Photo" else "Change Ref Photo")
                    }
                    if (refBitmap != null) {
                        IconButton(onClick = { onPickRefImage(null) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove reference image")
                        }
                    }
                }

                Button(
                    onClick = { onGenerate(prompt, genre, aspect) },
                    enabled = prompt.isNotBlank() && state !is StudioImageState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_text_to_image_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (refBitmap != null) "Edit Image" else "Generate Image")
                }
            }
        }

        when (state) {
            StudioImageState.Idle -> Unit
            StudioImageState.Loading -> LoadingBanner(label = "Generating ${genre.label} artwork (may take 30–60s)…")
            is StudioImageState.Error -> EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is StudioImageState.Success -> EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Generated Artwork", style = MaterialTheme.typography.titleSmall)
                        EditorialTag(text = state.genre.label)
                    }
                    Image(
                        bitmap = state.bitmap.asImageBitmap(),
                        contentDescription = state.prompt,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSave(state.bitmap, "exammate_${state.genre.id.lowercase()}_${System.currentTimeMillis()}") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = MediaExportHelper.writeBitmapPng(context, state.bitmap, "share_${System.currentTimeMillis()}.png")
                                MediaExportHelper.shareFile(context, file, "image/png", "Share artwork")
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoToAudioPanel(
    videoMeta: VideoMetadata?,
    state: StudioAudioExtractState,
    onPickVideo: (android.net.Uri) -> Unit,
    onExtract: () -> Unit,
    onSaveAudio: (File, String) -> Unit,
    onTranscribe: (File) -> Unit,
    onUseInAudioToVideo: (File, String) -> Unit
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPickVideo)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Video to Audio", style = MaterialTheme.typography.titleMedium)
                    EditorialTag(text = "On-Device M4A")
                }
                Text(
                    "Extract the real audio track from any lecture or clip into a playable M4A file right on your device — works offline and uses zero API quota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_v2a_pick_btn"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (videoMeta == null) "Select Video" else videoMeta.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onExtract,
                    enabled = videoMeta != null && state !is StudioAudioExtractState.Extracting,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_v2a_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) {
                    Text("Extract Audio Track")
                }
            }
        }

        when (state) {
            StudioAudioExtractState.Idle -> Unit
            StudioAudioExtractState.Extracting -> LoadingBanner(label = "Extracting audio track to M4A…")
            is StudioAudioExtractState.Error -> EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is StudioAudioExtractState.Success -> {
                val res = state.result
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioAudioPlayerCard(
                        audioFile = res.file,
                        subtitle = "${MediaExportHelper.formatDuration(res.durationMs)} · ${res.sampleRate} Hz · ${MediaExportHelper.formatSize(res.file.length())}",
                        onSave = { onSaveAudio(res.file, res.file.nameWithoutExtension) },
                        onShare = { MediaExportHelper.shareFile(context, res.file, "audio/mp4", "Share extracted audio") },
                        extraActionLabel = "Transcribe with Gemini",
                        onExtraAction = { onTranscribe(res.file) }
                    )
                    OutlinedButton(
                        onClick = { onUseInAudioToVideo(res.file, res.file.name) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text("Turn into Video in Audio → Video")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTextOutputCard(
    state: StudioTextResultState,
    defaultTitle: String,
    onCopy: (String) -> Unit,
    onSaveToNotebook: (String, String) -> Unit
) {
    when (state) {
        StudioTextResultState.Idle -> Unit
        is StudioTextResultState.Loading -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LoadingBanner(label = state.status)
            if (state.partial.isNotBlank()) {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        FormattedTutorText(markdown = state.partial)
                    }
                }
            }
        }
        is StudioTextResultState.Error -> EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                state.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
        is StudioTextResultState.Success -> EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Result", style = MaterialTheme.typography.titleMedium)
                    EditorialTag(text = state.modelUsed)
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    FormattedTutorText(markdown = state.text)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopy(state.text) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { onSaveToNotebook(defaultTitle, state.text) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Note")
                    }
                }
            }
        }
    }
}
