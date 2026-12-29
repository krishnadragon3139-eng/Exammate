package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppsLauncher
import com.example.data.model.Notebook
import com.example.data.model.NotebookOutput
import com.example.data.model.NotebookSource
import com.example.media.MediaExportHelper
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FloatingGlassBar
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LoadingBanner
import com.example.ui.components.ModelUsedPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassLightSurface
import com.example.ui.theme.LightBg
import com.example.ui.viewmodel.NotebookChatTurn
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AddSourceSheetMode { MENU, TEXT, URL, YOUTUBE }

@Composable
fun NotebooksScreen(
    notebooks: List<Notebook>,
    activeNotebookId: String?,
    sources: List<NotebookSource>,
    selectedSourceIds: Set<String>,
    outputs: List<NotebookOutput>,
    isBusy: Boolean,
    streamingAnswer: String,
    chatTurns: List<NotebookChatTurn>,
    overviewSummary: String,
    suggestedQuestions: List<String>,
    audioOverviewBusy: Boolean,
    audioOverviewFile: File?,
    onSelectNotebook: (String?) -> Unit,
    onCreateNotebook: (String, String, String, String) -> Unit,
    onDeleteNotebook: (String) -> Unit,
    onToggleSourceSelected: (String) -> Unit,
    onSetAllSourcesSelected: (Boolean) -> Unit,
    onAddSource: (String, String, String, String, String?) -> Unit,
    onImportUrlSource: (notebookId: String, url: String, title: String, extraNotes: String) -> Unit,
    onDeleteSource: (String, String) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onSaveCustomNote: (notebookId: String, title: String, content: String) -> Unit,
    onGenerateOutput: (Notebook, String) -> Unit,
    onGenerateAudioOverview: (Notebook) -> Unit,
    onLaunchVideoOverview: (Notebook) -> Unit,
    onDeleteOutput: (String, String) -> Unit,
    onBuildFlashcards: (Notebook) -> Unit,
    onLaunchQuiz: (Notebook) -> Unit,
    onOpenStudyQuizTab: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeNotebook = notebooks.firstOrNull { it.id == activeNotebookId }
    var showCreateDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    if (activeNotebook != null) {
        BackHandler { onSelectNotebook(null) }
        NotebookDetailWorkspace(
            notebook = activeNotebook,
            sources = sources,
            selectedSourceIds = selectedSourceIds,
            outputs = outputs,
            isBusy = isBusy,
            streamingAnswer = streamingAnswer,
            chatTurns = chatTurns,
            overviewSummary = overviewSummary,
            suggestedQuestions = suggestedQuestions,
            audioOverviewBusy = audioOverviewBusy,
            audioOverviewFile = audioOverviewFile,
            onBack = { onSelectNotebook(null) },
            onToggleSourceSelected = onToggleSourceSelected,
            onSetAllSourcesSelected = onSetAllSourcesSelected,
            onAddSource = { title, type, content, url -> onAddSource(activeNotebook.id, title, type, content, url) },
            onImportUrlSource = { url, title, notes -> onImportUrlSource(activeNotebook.id, url, title, notes) },
            onDeleteSource = { sourceId -> onDeleteSource(activeNotebook.id, sourceId) },
            onAskNotebook = onAskNotebook,
            onSaveCustomNote = { title, content -> onSaveCustomNote(activeNotebook.id, title, content) },
            onGenerateOutput = { type -> onGenerateOutput(activeNotebook, type) },
            onGenerateAudioOverview = { onGenerateAudioOverview(activeNotebook) },
            onLaunchVideoOverview = { onLaunchVideoOverview(activeNotebook) },
            onDeleteOutput = { outId -> onDeleteOutput(activeNotebook.id, outId) },
            onBuildFlashcards = { onBuildFlashcards(activeNotebook) },
            onLaunchQuiz = {
                onLaunchQuiz(activeNotebook)
                onOpenStudyQuizTab()
            },
            onNotify = onNotify,
            modifier = modifier
        )
    } else {
        val filtered = remember(notebooks, searchQuery) {
            if (searchQuery.isBlank()) notebooks
            else notebooks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.subject.contains(searchQuery, ignoreCase = true)
            }
        }

        LazyColumn(
            modifier = modifier.fillMaxSize().testTag("notebooks_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "All notebooks",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Exam Mate · NotebookLM workspace",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.height(48.dp).testTag("add_notebook_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            if (notebooks.size > 1) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search notebooks by title or subject") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (notebooks.isEmpty()) {
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.surface) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.AutoStories,
                            title = "Create your first notebook",
                            message = "Add lecture notes, websites, YouTube links, or .txt/.md files. Chat with citations, generate Audio Overviews, and launch Video Overviews.",
                            actionButton = {
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.height(48.dp).testTag("create_first_notebook_button")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create notebook")
                                }
                            }
                        )
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    EditorialCard {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Search,
                            title = "No matching notebooks",
                            message = "Try a different search term or create a new notebook."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { nb ->
                    EditorialCard(
                        onClick = { onSelectNotebook(nb.id) },
                        modifier = Modifier.fillMaxWidth().testTag("notebook_card_${nb.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = nb.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EditorialTag(text = nb.subject)
                                    val updatedLabel = nb.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "Today"
                                    Text(
                                        text = "${nb.sourceCount} source(s) · $updatedLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteNotebook(nb.id) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Delete notebook",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Physics") }
        var level by remember { mutableStateOf("High School") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp),
            title = { Text("Create notebook", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Notebook title") },
                        placeholder = { Text("e.g. Electromagnetism Revision") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("notebook_title_input")
                    )
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = level,
                        onValueChange = { level = it },
                        label = { Text("Academic level") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateNotebook(title, subject, level, desc)
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier.testTag("confirm_create_notebook")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotebookDetailWorkspace(
    notebook: Notebook,
    sources: List<NotebookSource>,
    selectedSourceIds: Set<String>,
    outputs: List<NotebookOutput>,
    isBusy: Boolean,
    streamingAnswer: String,
    chatTurns: List<NotebookChatTurn>,
    overviewSummary: String,
    suggestedQuestions: List<String>,
    audioOverviewBusy: Boolean,
    audioOverviewFile: File?,
    onBack: () -> Unit,
    onToggleSourceSelected: (String) -> Unit,
    onSetAllSourcesSelected: (Boolean) -> Unit,
    onAddSource: (String, String, String, String?) -> Unit,
    onImportUrlSource: (String, String, String) -> Unit,
    onDeleteSource: (String) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onSaveCustomNote: (String, String) -> Unit,
    onGenerateOutput: (String) -> Unit,
    onGenerateAudioOverview: () -> Unit,
    onLaunchVideoOverview: () -> Unit,
    onDeleteOutput: (String) -> Unit,
    onBuildFlashcards: () -> Unit,
    onLaunchQuiz: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Start in Chat when sources already exist (NotebookLM flow), otherwise Sources
    var selectedTab by remember(notebook.id) { mutableIntStateOf(if (sources.isEmpty()) 0 else 1) }
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf(AddSourceSheetMode.MENU) }
    var previewSource by remember { mutableStateOf<NotebookSource?>(null) }
    var showCustomNoteDialog by remember { mutableStateOf(false) }

    var question by remember { mutableStateOf("") }
    var strictOnly by remember { mutableStateOf(true) }
    val chatListState = rememberLazyListState()

    val activeSelectedCount = sources.count { it.id in selectedSourceIds }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Imported File"
                if (text.isNotBlank()) {
                    onAddSource(name, "FILE", text, uri.toString())
                    showAddSourceSheet = false
                } else {
                    onNotify("Selected file is empty")
                }
            }.onFailure {
                onNotify("Could not read file text")
            }
        }
    }

    LaunchedEffect(chatTurns.size, streamingAnswer.length) {
        if (selectedTab == 1) {
            val totalItems = 1 + chatTurns.size + (if (streamingAnswer.isNotBlank()) 1 else 0)
            if (totalItems > 0) chatListState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader(
            title = notebook.title,
            subtitle = "$activeSelectedCount/${sources.size} sources active · ${notebook.subject}",
            onBack = onBack,
            action = {
                IconButton(
                    onClick = {
                        sheetMode = AddSourceSheetMode.MENU
                        showAddSourceSheet = true
                    },
                    modifier = Modifier.testTag("header_add_source_button")
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Add sources",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        )

        // NotebookLM 3-Pane Tab Bar: Sources | Chat | Studio
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            divider = { HairlineDivider() },
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    height = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Sources (${sources.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Chat") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Studio (${outputs.size})") })
        }

        if (isBusy && streamingAnswer.isBlank()) {
            LoadingBanner(
                label = "Synthesizing from $activeSelectedCount active source(s)...",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        when (selectedTab) {
            // ================= TAB 0: SOURCES (NotebookLM left pane) =================
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    sheetMode = AddSourceSheetMode.MENU
                                    showAddSourceSheet = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_source_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add sources")
                            }
                            OutlinedButton(
                                onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload file")
                            }
                        }
                    }

                    if (sources.isNotEmpty()) {
                        item {
                            val allSelected = activeSelectedCount == sources.size
                            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = allSelected,
                                        onCheckedChange = { onSetAllSourcesSelected(it) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (allSelected) "All sources selected" else "Select all sources",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "$activeSelectedCount of ${sources.size} active for Chat & Studio",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { selectedTab = 1 }) {
                                        Text("Open Chat")
                                    }
                                }
                            }
                        }
                    }

                    if (sources.isEmpty()) {
                        item {
                            EditorialCard {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.Description,
                                    title = "Add sources to begin",
                                    message = "Paste lecture notes, extract text from a website URL, add a YouTube video, or upload .txt / .md files.",
                                    actionButton = {
                                        Button(
                                            onClick = {
                                                sheetMode = AddSourceSheetMode.MENU
                                                showAddSourceSheet = true
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                                        ) {
                                            Text("Add first source")
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        item {
                            EditorialCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    sources.forEachIndexed { idx, src ->
                                        val isChecked = src.id in selectedSourceIds
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { onToggleSourceSelected(src.id) }
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(top = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    EditorialTag(text = src.sourceType, accented = isChecked)
                                                    Text(
                                                        "${src.wordCount} words",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { previewSource = src },
                                                    contentPadding = PaddingValues(0.dp)
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth()) {
                                                        Text(
                                                            src.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onBackground,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            src.content,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(onClick = { onDeleteSource(src.id) }) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "Delete source",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (idx < sources.lastIndex) {
                                            HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= TAB 1: CHAT (NotebookLM central pane) =================
            1 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Notebook Guide / Overview Card (NotebookLM signature!)
                        item(key = "notebook_overview") {
                            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text("Notebook Guide", style = MaterialTheme.typography.titleSmall)
                                        }
                                        EditorialTag(text = "$activeSelectedCount source(s)", accented = true)
                                    }
                                    if (overviewSummary.isNotBlank()) {
                                        FormattedTutorText(
                                            markdown = overviewSummary,
                                            textColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = if (sources.isEmpty()) {
                                                "Add sources in the Sources tab to unlock grounded Q&A, citations, and Audio/Video Overviews."
                                            } else {
                                                "Ask any question below or tap a suggested prompt grounded in your $activeSelectedCount checked source(s)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (suggestedQuestions.isNotEmpty() && sources.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                "SUGGESTED QUESTIONS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            suggestedQuestions.forEach { suggestion ->
                                                EditorialCard(
                                                    onClick = { onAskNotebook(suggestion, strictOnly) },
                                                    cornerRadius = 8,
                                                    containerColor = MaterialTheme.colorScheme.surface
                                                ) {
                                                    Text(
                                                        text = suggestion,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onBackground,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(chatTurns, key = { it.id }) { turn ->
                            if (turn.role == "user") {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                    Surface(
                                        modifier = Modifier.widthIn(max = 310.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = turn.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            } else {
                                NotebookAnswerCard(
                                    text = turn.text,
                                    modelUsed = turn.modelUsed,
                                    citations = turn.citations,
                                    sources = sources,
                                    onInspectSource = { previewSource = it },
                                    onSaveToNote = {
                                        onSaveCustomNote("${notebook.title} — Note", turn.text)
                                    },
                                    onCopy = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("ExamMate", turn.text))
                                        onNotify("Copied")
                                    },
                                    onShare = {
                                        GoogleAppsLauncher.shareTextToGoogleApp(
                                            context,
                                            "${notebook.title} — Grounded Answer",
                                            turn.text
                                        )
                                    }
                                )
                            }
                        }

                        if (streamingAnswer.isNotBlank()) {
                            item(key = "nb_streaming") {
                                NotebookAnswerCard(
                                    text = streamingAnswer,
                                    modelUsed = "Streaming",
                                    citations = emptyList(),
                                    sources = sources,
                                    onInspectSource = {},
                                    onSaveToNote = {},
                                    onCopy = {},
                                    onShare = {},
                                    showActions = false
                                )
                            }
                        }
                    }

                    // Bottom NotebookLM Composer Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = strictOnly,
                                onClick = { strictOnly = !strictOnly },
                                label = {
                                    Text(
                                        text = if (strictOnly) "Strict source-only: ON" else "Strict source-only: OFF",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        FloatingGlassBar(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (question.isEmpty()) {
                                        Text(
                                            text = "Ask $activeSelectedCount active source(s)...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = question,
                                        onValueChange = { question = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth().testTag("notebook_question_input")
                                    )
                                }
                                val canSend = question.isNotBlank() && !isBusy
                                IconButton(
                                    onClick = {
                                        val q = question
                                        question = ""
                                        onAskNotebook(q, strictOnly)
                                    },
                                    enabled = canSend,
                                    modifier = Modifier.testTag("ask_notebook_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (canSend) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Ask notebook",
                                            modifier = Modifier.size(16.dp),
                                            tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= TAB 2: STUDIO (NotebookLM 2.0 right pane) =================
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Featured Overviews: Audio Overview & Video Overview (NotebookLM 2.0!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("AUDIO & VIDEO OVERVIEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioFeatureTile(
                                    title = "Audio Overview",
                                    subtitle = if (audioOverviewBusy) "Generating hosts…" else "Deep Dive podcast",
                                    icon = Icons.Outlined.GraphicEq,
                                    enabled = !audioOverviewBusy,
                                    onClick = onGenerateAudioOverview,
                                    modifier = Modifier.weight(1f).testTag("notebook_audio_overview_btn")
                                )
                                StudioFeatureTile(
                                    title = "Video Overview",
                                    subtitle = "8 visual styles · MP4",
                                    icon = Icons.Outlined.MovieCreation,
                                    enabled = true,
                                    onClick = onLaunchVideoOverview,
                                    modifier = Modifier.weight(1f).testTag("notebook_video_overview_btn")
                                )
                            }
                        }
                    }

                    if (audioOverviewBusy) {
                        item {
                            LoadingBanner("Generating two-host Audio Overview & voice track...")
                        }
                    }

                    if (audioOverviewFile != null && audioOverviewFile.exists()) {
                        item {
                            AudioOverviewPlayerCard(
                                wavFile = audioOverviewFile,
                                title = "${notebook.title} — Deep Dive",
                                onShare = {
                                    MediaExportHelper.shareFile(context, audioOverviewFile, "audio/wav", "Share Audio Overview")
                                }
                            )
                        }
                    }

                    // NotebookLM Create Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("CREATE STUDY ARTIFACTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { showCustomNoteDialog = true }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add note")
                                }
                            }
                            val tiles = listOf(
                                Triple("STUDY_GUIDE", "Study Guide", Icons.Outlined.MenuBook),
                                Triple("SUMMARY", "Briefing Doc", Icons.Outlined.Summarize),
                                Triple("MIND_MAP", "Mind Map", Icons.Outlined.AccountTree),
                                Triple("GLOSSARY", "Glossary", Icons.Outlined.Description),
                                Triple("WORKSHEET", "Worksheet", Icons.Outlined.Checklist),
                                Triple("NOTES", "Key Notes", Icons.Outlined.EditNote)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tiles.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { (id, label, icon) ->
                                            EditorialCard(
                                                onClick = { if (!isBusy) onGenerateOutput(id) },
                                                modifier = Modifier.weight(1f),
                                                cornerRadius = 10
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onBuildFlashcards,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Flashcards")
                                }
                                Button(
                                    onClick = onLaunchQuiz,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Practice Quiz")
                                }
                            }
                        }
                    }

                    // Saved Studio Notes & Outputs
                    item {
                        Text("SAVED NOTES & STUDIO OUTPUTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (outputs.isEmpty()) {
                        item {
                            EditorialCard {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.AutoAwesome,
                                    title = "Studio is ready",
                                    message = "Generate an Audio Overview, Video Overview, Study Guide, or tap \"Save to note\" in Chat to build your study collection."
                                )
                            }
                        }
                    } else {
                        items(outputs, key = { it.id }) { out ->
                            EditorialCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(out.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${out.outputType.replace('_', ' ')} · ${out.modelUsed}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                GoogleAppsLauncher.shareTextToGoogleApp(context, out.title, out.content)
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteOutput(out.id) }) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "Delete output",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    HairlineDivider()
                                    FormattedTutorText(
                                        markdown = out.content,
                                        textColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Sources Bottom Sheet (NotebookLM style: Paste Text, Website URL, YouTube, File)
    if (showAddSourceSheet) {
        val isDark = MaterialTheme.colorScheme.background != LightBg
        var titleInput by remember { mutableStateOf("") }
        var urlInput by remember { mutableStateOf("") }
        var textInput by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showAddSourceSheet = false },
            containerColor = if (isDark) GlassDarkSurface else GlassLightSurface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheetMode) {
                    AddSourceSheetMode.MENU -> {
                        Text("Add sources", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Sources let Exam Mate base its answers, citations, Audio Overviews, and Video Overviews on what matters to you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudioFeatureTile(
                                title = "Website URL",
                                subtitle = "Extract article text",
                                icon = Icons.Outlined.Language,
                                enabled = true,
                                onClick = { sheetMode = AddSourceSheetMode.URL },
                                modifier = Modifier.weight(1f)
                            )
                            StudioFeatureTile(
                                title = "YouTube",
                                subtitle = "Video + transcript",
                                icon = Icons.Outlined.PlayCircle,
                                enabled = true,
                                onClick = { sheetMode = AddSourceSheetMode.YOUTUBE },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudioFeatureTile(
                                title = "Paste text",
                                subtitle = "Notes or chapter",
                                icon = Icons.Outlined.Description,
                                enabled = true,
                                onClick = { sheetMode = AddSourceSheetMode.TEXT },
                                modifier = Modifier.weight(1f)
                            )
                            StudioFeatureTile(
                                title = "Upload file",
                                subtitle = ".txt or .md doc",
                                icon = Icons.Outlined.UploadFile,
                                enabled = true,
                                onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AddSourceSheetMode.TEXT -> {
                        Text("Paste copied text", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Source title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = { Text("Paste study notes or article text") },
                            minLines = 5,
                            maxLines = 9,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = { sheetMode = AddSourceSheetMode.MENU }) { Text("Back") }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onAddSource(titleInput.ifBlank { "Copied Notes" }, "TEXT", textInput, null)
                                    showAddSourceSheet = false
                                },
                                enabled = textInput.isNotBlank(),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Insert source") }
                        }
                    }

                    AddSourceSheetMode.URL -> {
                        Text("Import website URL", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Exam Mate fetches and extracts readable paragraphs directly from the webpage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Website URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Custom title (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = { sheetMode = AddSourceSheetMode.MENU }) { Text("Back") }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onImportUrlSource(urlInput, titleInput, "")
                                    showAddSourceSheet = false
                                },
                                enabled = urlInput.isNotBlank(),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Fetch & add") }
                        }
                    }

                    AddSourceSheetMode.YOUTUBE -> {
                        Text("Import YouTube link", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("YouTube URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = { Text("Transcript or key lecture notes (optional)") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = { sheetMode = AddSourceSheetMode.MENU }) { Text("Back") }
                            Spacer(Modifier.weight(1f))
                            Button(
                                onClick = {
                                    onImportUrlSource(urlInput, "", textInput)
                                    showAddSourceSheet = false
                                },
                                enabled = urlInput.isNotBlank(),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Add video source") }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Source / Citation Reader Dialog
    previewSource?.let { src ->
        AlertDialog(
            onDismissRequest = { previewSource = null },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EditorialTag(text = src.sourceType, accented = true)
                    Text(src.title, style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (!src.referenceUrl.isNullOrBlank()) {
                        Text(
                            text = src.referenceUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = src.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewSource = null }) { Text("Close") }
            }
        )
    }

    if (showCustomNoteDialog) {
        var noteTitle by remember { mutableStateOf("") }
        var noteBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomNoteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp),
            title = { Text("New Studio note", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Note title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Write note...") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomNote(noteTitle.ifBlank { "My Note" }, noteBody)
                        showCustomNoteDialog = false
                    },
                    enabled = noteBody.isNotBlank(),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Save note") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomNoteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotebookAnswerCard(
    text: String,
    modelUsed: String,
    citations: List<String>,
    sources: List<NotebookSource>,
    onInspectSource: (NotebookSource) -> Unit,
    onSaveToNote: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    showActions: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(24.dp)
                .padding(top = 4.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ModelUsedPill(modelName = modelUsed.ifBlank { "Grounded answer" })
            FormattedTutorText(
                markdown = text,
                textColor = MaterialTheme.colorScheme.onSurface
            )
            if (citations.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    citations.forEachIndexed { idx, citeTitle ->
                        val matchedSource = sources.firstOrNull { it.title.equals(citeTitle, ignoreCase = true) }
                        Surface(
                            onClick = { if (matchedSource != null) onInspectSource(matchedSource) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "[${idx + 1}] $citeTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (showActions) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onSaveToNote,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to note", style = MaterialTheme.typography.labelMedium)
                    }
                    Row {
                        IconButton(onClick = onCopy) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        cornerRadius = 12
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AudioOverviewPlayerCard(
    wavFile: File,
    title: String,
    onShare: () -> Unit
) {
    var player by remember(wavFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(wavFile.absolutePath) { mutableStateOf(false) }
    var posMs by remember(wavFile.absolutePath) { mutableIntStateOf(0) }
    var durMs by remember(wavFile.absolutePath) { mutableIntStateOf(0) }

    DisposableEffect(wavFile.absolutePath) {
        val mp = MediaPlayer().apply {
            runCatching {
                setDataSource(wavFile.absolutePath)
                prepare()
                durMs = duration.coerceAtLeast(0)
                setOnCompletionListener {
                    isPlaying = false
                    posMs = 0
                }
            }
        }
        player = mp
        onDispose {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            posMs = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            delay(250L)
        }
    }

    EditorialCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val mp = player ?: return@IconButton
                        if (mp.isPlaying) {
                            mp.pause()
                            isPlaying = false
                        } else {
                            mp.start()
                            isPlaying = true
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Pause Audio Overview" else "Play Audio Overview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${MediaExportHelper.formatDuration(posMs.toLong())} / ${MediaExportHelper.formatDuration(durMs.toLong())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share audio", modifier = Modifier.size(18.dp))
                }
            }
            if (durMs > 0) {
                Slider(
                    value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                    onValueChange = {
                        posMs = it.toInt()
                        runCatching { player?.seekTo(posMs) }
                    },
                    valueRange = 0f..durMs.toFloat()
                )
            }
        }
    }
}
