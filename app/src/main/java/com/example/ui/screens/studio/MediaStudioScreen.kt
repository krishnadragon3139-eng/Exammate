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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.VideoGenre
import com.example.data.model.Notebook
import com.example.data.model.NotebookSource
import com.example.media.AudioMetadata
import com.example.media.MediaExportHelper
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LoadingBanner
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.MediaStudioViewModel
import com.example.ui.viewmodel.StudioVideoGenState

enum class StudioMode(val label: String) {
    TEXT_TO_VIDEO("Text → Video"),
    AUDIO_TO_VIDEO("Audio → Video"),
    VIDEO_TO_TEXT("Video → Text"),
    IMAGE_TO_TEXT("Image → Text"),
    TEXT_TO_IMAGE("Text → Image"),
    VIDEO_TO_AUDIO("Video → Audio")
}

@Composable
fun MediaStudioScreen(
    notebooks: List<Notebook>,
    activeNotebookId: String?,
    activeSources: List<NotebookSource>,
    pendingVideoTopic: String? = null,
    onConsumePendingVideoTopic: () -> Unit = {},
    onSelectNotebook: (String?) -> Unit,
    onSaveNoteToNotebook: (notebookId: String, title: String, content: String) -> Unit,
    onNotify: (String) -> Unit,
    studioVm: MediaStudioViewModel = viewModel()
) {
    var mode by rememberSaveable { mutableStateOf(StudioMode.TEXT_TO_VIDEO) }

    LaunchedEffect(pendingVideoTopic) {
        if (!pendingVideoTopic.isNullOrBlank()) {
            mode = StudioMode.TEXT_TO_VIDEO
        }
    }

    val pickedVideoMeta by studioVm.pickedVideoMeta.collectAsStateWithLifecycle()
    val pickedAudioMeta by studioVm.pickedAudioMeta.collectAsStateWithLifecycle()
    val pickedImageBitmap by studioVm.pickedImageBitmap.collectAsStateWithLifecycle()
    val pickedEditRefBitmap by studioVm.pickedEditRefBitmap.collectAsStateWithLifecycle()
    val userSlideshowBitmaps by studioVm.userSlideshowBitmaps.collectAsStateWithLifecycle()

    val videoToTextState by studioVm.videoToTextState.collectAsStateWithLifecycle()
    val imageToTextState by studioVm.imageToTextState.collectAsStateWithLifecycle()
    val textToImageState by studioVm.textToImageState.collectAsStateWithLifecycle()
    val videoToAudioState by studioVm.videoToAudioState.collectAsStateWithLifecycle()
    val textToVideoState by studioVm.textToVideoState.collectAsStateWithLifecycle()
    val audioToVideoState by studioVm.audioToVideoState.collectAsStateWithLifecycle()
    val toast by studioVm.toast.collectAsStateWithLifecycle()

    LaunchedEffect(toast) {
        toast?.let {
            onNotify(it)
            studioVm.consumeToast()
        }
    }

    val saveNoteHandler: (String, String) -> Unit = { title, text ->
        val targetId = activeNotebookId ?: notebooks.firstOrNull()?.id
        if (targetId == null) {
            onNotify("Create a Notebook first to save extracted notes.")
        } else {
            onSaveNoteToNotebook(targetId, title, text)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionHeader(
                title = "Media Studio",
                subtitle = "Create narrated genre videos, convert audio & video, scan diagrams, and generate artwork."
            )
        }

        // Clean horizontal mode strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioMode.entries.forEach { m ->
                val selected = m == mode
                FilterChip(
                    selected = selected,
                    onClick = { mode = m },
                    label = {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("studio_tab_${m.name.lowercase()}")
                )
            }
        }

        HairlineDivider()

        when (mode) {
            StudioMode.TEXT_TO_VIDEO -> TextToVideoPanel(
                notebooks = notebooks,
                activeSources = activeSources,
                pendingVideoTopic = pendingVideoTopic,
                onConsumePendingVideoTopic = onConsumePendingVideoTopic,
                onSelectNotebook = onSelectNotebook,
                userPhotos = userSlideshowBitmaps,
                onPickPhotos = studioVm::addSlideshowPhotos,
                onClearPhotos = studioVm::clearSlideshowPhotos,
                state = textToVideoState,
                onGenerate = studioVm::generateTextToVideo,
                onSaveVideo = studioVm::saveVideo,
                onNotify = onNotify
            )

            StudioMode.AUDIO_TO_VIDEO -> AudioToVideoPanel(
                audioMeta = pickedAudioMeta,
                userPhotos = userSlideshowBitmaps,
                onPickAudio = studioVm::selectAudio,
                onPickPhotos = studioVm::addSlideshowPhotos,
                onClearPhotos = studioVm::clearSlideshowPhotos,
                state = audioToVideoState,
                onGenerate = studioVm::generateAudioToVideo,
                onSaveVideo = studioVm::saveVideo,
                onNotify = onNotify
            )

            StudioMode.VIDEO_TO_TEXT -> VideoToTextPanel(
                videoMeta = pickedVideoMeta,
                state = videoToTextState,
                onPickVideo = studioVm::selectVideo,
                onAnalyze = studioVm::runVideoToText,
                onSaveToNotebook = saveNoteHandler,
                onNotify = onNotify
            )

            StudioMode.IMAGE_TO_TEXT -> ImageToTextPanel(
                bitmap = pickedImageBitmap,
                state = imageToTextState,
                onPickImage = studioVm::selectImageForOcr,
                onAnalyze = studioVm::runImageToText,
                onSaveToNotebook = saveNoteHandler,
                onNotify = onNotify
            )

            StudioMode.TEXT_TO_IMAGE -> TextToImagePanel(
                state = textToImageState,
                refBitmap = pickedEditRefBitmap,
                onPickRefImage = studioVm::selectEditReferenceImage,
                onGenerate = studioVm::generateImage,
                onSave = studioVm::saveImage
            )

            StudioMode.VIDEO_TO_AUDIO -> VideoToAudioPanel(
                videoMeta = pickedVideoMeta,
                state = videoToAudioState,
                onPickVideo = studioVm::selectVideo,
                onExtract = studioVm::extractAudio,
                onSaveAudio = studioVm::saveAudio,
                onTranscribe = { file ->
                    studioVm.transcribeExtractedAudio(file)
                    mode = StudioMode.VIDEO_TO_TEXT
                },
                onUseInAudioToVideo = { file, name ->
                    studioVm.sendAudioFileToAudioToVideo(file, name)
                    mode = StudioMode.AUDIO_TO_VIDEO
                }
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TextToVideoPanel(
    notebooks: List<Notebook>,
    activeSources: List<NotebookSource>,
    pendingVideoTopic: String?,
    onConsumePendingVideoTopic: () -> Unit,
    onSelectNotebook: (String?) -> Unit,
    userPhotos: List<Bitmap>,
    onPickPhotos: (List<android.net.Uri>) -> Unit,
    onClearPhotos: () -> Unit,
    state: StudioVideoGenState,
    onGenerate: (String, VideoGenre, Int, Boolean) -> Unit,
    onSaveVideo: (java.io.File, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var topicText by rememberSaveable { mutableStateOf("") }
    var genre by rememberSaveable { mutableStateOf(VideoGenre.WHITEBOARD) }
    var sceneCount by rememberSaveable { mutableIntStateOf(3) }
    var useUserPhotos by rememberSaveable { mutableStateOf(false) }
    var showNotebookMenu by remember { mutableStateOf(false) }
    var pendingNotebook by remember { mutableStateOf<Notebook?>(null) }

    LaunchedEffect(pendingVideoTopic) {
        if (!pendingVideoTopic.isNullOrBlank()) {
            topicText = pendingVideoTopic
            onConsumePendingVideoTopic()
            onNotify("Loaded active notebook sources for Video Overview")
        }
    }

    LaunchedEffect(pendingNotebook, activeSources) {
        val nb = pendingNotebook ?: return@LaunchedEffect
        if (activeSources.isNotEmpty()) {
            val combined = activeSources.joinToString("\n\n") { "[${it.title}] ${it.content.take(1200)}" }
            topicText = "Notebook: ${nb.title}\n$combined"
            onNotify("Loaded ${nb.title} (${activeSources.size} sources)")
            pendingNotebook = null
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris -> onPickPhotos(uris) }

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
                    Text("Text to Video Explainer", style = MaterialTheme.typography.titleMedium)
                    EditorialTag(text = "Narrated MP4")
                }
                Text(
                    "Turn any topic or NotebookLM source into a narrated multi-scene MP4 video in Comic, Anime, Whiteboard, Watercolor, 3D Cartoon, Chalkboard, Editorial, or Cinematic style.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Optional Notebook importer
                if (notebooks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showNotebookMenu = true },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Notebook")
                        }
                        DropdownMenu(expanded = showNotebookMenu, onDismissRequest = { showNotebookMenu = false }) {
                            notebooks.forEach { nb ->
                                DropdownMenuItem(
                                    text = { Text(nb.title) },
                                    onClick = {
                                        showNotebookMenu = false
                                        onSelectNotebook(nb.id)
                                        topicText = "${nb.title} (${nb.subject}): ${nb.description}"
                                        pendingNotebook = nb
                                        onNotify("Loading sources from ${nb.title}…")
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = topicText,
                    onValueChange = { topicText = it },
                    label = { Text("Topic, script, or study notes") },
                    placeholder = { Text("Explain Newton's three laws with everyday examples") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("studio_t2v_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                GenrePickerRow(selected = genre, onSelect = { genre = it })

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SCENES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5).forEach { cnt ->
                            FilterChip(
                                selected = sceneCount == cnt,
                                onClick = { sceneCount = cnt },
                                label = { Text("$cnt scenes") },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("VISUAL SOURCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useUserPhotos,
                            onClick = { useUserPhotos = false },
                            label = { Text("AI Art (${genre.label})") },
                            shape = RoundedCornerShape(8.dp)
                        )
                        FilterChip(
                            selected = useUserPhotos,
                            onClick = { useUserPhotos = true },
                            label = { Text("Your Photos") },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                    if (useUserPhotos) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (userPhotos.isEmpty()) "Pick 1–5 Photos" else "${userPhotos.size} Selected")
                            }
                            if (userPhotos.isNotEmpty()) {
                                TextButton(onClick = onClearPhotos) { Text("Clear") }
                            }
                        }
                        if (userPhotos.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                userPhotos.forEachIndexed { idx, bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 72.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onGenerate(topicText, genre, sceneCount, useUserPhotos) },
                    enabled = topicText.isNotBlank() && state !is StudioVideoGenState.Working,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_t2v_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Outlined.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create ${genre.label} Video")
                }
            }
        }

        VideoGenResultSection(
            state = state,
            onSaveVideo = onSaveVideo,
            onNotify = onNotify
        )
    }
}

@Composable
private fun AudioToVideoPanel(
    audioMeta: AudioMetadata?,
    userPhotos: List<Bitmap>,
    onPickAudio: (android.net.Uri) -> Unit,
    onPickPhotos: (List<android.net.Uri>) -> Unit,
    onClearPhotos: () -> Unit,
    state: StudioVideoGenState,
    onGenerate: (String, VideoGenre, Int, Boolean) -> Unit,
    onSaveVideo: (java.io.File, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var topicHint by rememberSaveable { mutableStateOf("") }
    var genre by rememberSaveable { mutableStateOf(VideoGenre.ANIME) }
    var sceneCount by rememberSaveable { mutableIntStateOf(3) }
    var useUserPhotos by rememberSaveable { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let(onPickAudio)
    }
    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris -> onPickPhotos(uris) }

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
                    Text("Audio to Video", style = MaterialTheme.typography.titleMedium)
                    EditorialTag(text = "Real Audio Sync")
                }
                Text(
                    "Turn any lecture recording, podcast, or voice memo (up to 18 MB) into a visual explainer MP4 synced directly to your original audio track.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { audioPicker.launch("audio/*") },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_a2v_pick_audio"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = audioMeta?.displayName ?: "Select Audio File",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                audioMeta?.let {
                    Text(
                        text = "${MediaExportHelper.formatDuration(it.durationMs)} · ${MediaExportHelper.formatSize(it.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = topicHint,
                    onValueChange = { topicHint = it },
                    label = { Text("Optional topic or context hint") },
                    placeholder = { Text("Organic chemistry benzene ring lecture") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                GenrePickerRow(selected = genre, onSelect = { genre = it })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5).forEach { cnt ->
                        FilterChip(
                            selected = sceneCount == cnt,
                            onClick = { sceneCount = cnt },
                            label = { Text("$cnt scenes") },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useUserPhotos,
                        onClick = { useUserPhotos = false },
                        label = { Text("AI Art (${genre.label})") },
                        shape = RoundedCornerShape(8.dp)
                    )
                    FilterChip(
                        selected = useUserPhotos,
                        onClick = { useUserPhotos = true },
                        label = { Text("Your Photos") },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
                if (useUserPhotos) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(if (userPhotos.isEmpty()) "Pick 1–5 Photos" else "${userPhotos.size} Selected")
                        }
                        if (userPhotos.isNotEmpty()) TextButton(onClick = onClearPhotos) { Text("Clear") }
                    }
                }

                Button(
                    onClick = { onGenerate(topicHint, genre, sceneCount, useUserPhotos) },
                    enabled = audioMeta != null && state !is StudioVideoGenState.Working,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_a2v_run"),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) {
                    Icon(Icons.Outlined.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Synced Video")
                }
            }
        }

        VideoGenResultSection(
            state = state,
            onSaveVideo = onSaveVideo,
            onNotify = onNotify
        )
    }
}

@Composable
private fun VideoGenResultSection(
    state: StudioVideoGenState,
    onSaveVideo: (java.io.File, String) -> Unit,
    onNotify: (String) -> Unit
) {
    when (state) {
        StudioVideoGenState.Idle -> Unit
        is StudioVideoGenState.Working -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LoadingBanner(label = state.stepMessage)
            if (state.totalFrames > 0) {
                LinearProgressIndicator(
                    progress = { state.completedFrames.toFloat() / state.totalFrames.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                )
            }
            state.storyboard?.let { StoryboardScenesCard(it, emptyList()) }
        }
        is StudioVideoGenState.Error -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Video generation stopped", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            state.storyboard?.let { StoryboardScenesCard(it, emptyList()) }
        }
        is StudioVideoGenState.Success -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StudioVideoPlayerCard(
                mp4File = state.mp4File,
                title = state.storyboard.title,
                genreLabel = state.genre.label,
                onShare = { onNotify("Opening share sheet…") },
                onSave = { onSaveVideo(state.mp4File, state.storyboard.title) }
            )
            StoryboardScenesCard(state.storyboard, state.framePreviews)
        }
    }
}
