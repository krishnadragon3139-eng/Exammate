package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.GoogleAppsLauncher
import com.example.data.local.NotebookEntity
import com.example.data.local.NotebookOutputEntity
import com.example.data.local.NotebookSourceEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBadge
import com.example.ui.components.LoadingBanner
import com.example.ui.components.ModelUsedPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent

@Composable
fun NotebooksScreen(
    notebooks: List<NotebookEntity>,
    activeNotebookId: Long?,
    sources: List<NotebookSourceEntity>,
    outputs: List<NotebookOutputEntity>,
    isBusy: Boolean,
    answerText: String,
    citations: List<String>,
    onSelectNotebook: (Long?) -> Unit,
    onCreateNotebook: (String, String, String, String) -> Unit,
    onDeleteNotebook: (Long) -> Unit,
    onAddSource: (Long, String, String, String, String?) -> Unit,
    onDeleteSource: (Long, Long) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onGenerateOutput: (NotebookEntity, String) -> Unit,
    onDeleteOutput: (Long) -> Unit,
    onBuildFlashcards: (NotebookEntity) -> Unit,
    onLaunchQuiz: (NotebookEntity) -> Unit,
    onOpenStudyQuizTab: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeNotebook = notebooks.firstOrNull { it.id == activeNotebookId }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (activeNotebook != null) {
        BackHandler { onSelectNotebook(null) }
        NotebookDetailWorkspace(
            notebook = activeNotebook,
            sources = sources,
            outputs = outputs,
            isBusy = isBusy,
            answerText = answerText,
            citations = citations,
            onBack = { onSelectNotebook(null) },
            onAddSource = { title, type, content, url -> onAddSource(activeNotebook.id, title, type, content, url) },
            onDeleteSource = { sourceId -> onDeleteSource(activeNotebook.id, sourceId) },
            onAskNotebook = onAskNotebook,
            onGenerateOutput = { type -> onGenerateOutput(activeNotebook, type) },
            onDeleteOutput = onDeleteOutput,
            onBuildFlashcards = { onBuildFlashcards(activeNotebook) },
            onLaunchQuiz = {
                onLaunchQuiz(activeNotebook)
                onOpenStudyQuizTab()
            },
            onNotify = onNotify,
            modifier = modifier
        )
    } else {
        val inPreview = LocalInspectionMode.current
        Box(modifier = modifier.fillMaxSize().testTag("notebooks_screen")) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // NotebookLM Replacement Hero
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFFEDE9FE))))
                    ) {
                        if (!inPreview) {
                            AsyncImage(
                                model = R.drawable.img_light_notebook_art_1798440271046,
                                contentDescription = stringResource(R.string.content_desc_notebook_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.35f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            GradientBadge(text = "OFFLINE NOTEBOOKLM")
                            Column {
                                Text(
                                    text = "Source Intelligence Studio",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Cited Q&A, study guides, glossaries, mind maps, worksheets, flashcards & quizzes — 0 API calls.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334155)
                                )
                            }
                        }
                    }
                }

                if (notebooks.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.AutoStories,
                            title = "Create your first offline Notebook",
                            message = "Import .txt/.md files, paste lecture notes or YouTube transcripts, and ask strictly source-grounded questions with citations.",
                            actionButton = {
                                Button(
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier.testTag("create_first_notebook_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Notebook")
                                }
                            }
                        )
                    }
                } else {
                    items(notebooks, key = { it.id }) { nb ->
                        GlassCard(
                            onClick = { onSelectNotebook(nb.id) },
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxWidth().testTag("notebook_card_${nb.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(ElectricCyan.copy(alpha = 0.22f), IndigoAccent.copy(alpha = 0.22f))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = IndigoAccent)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nb.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nb.subject} • ${nb.academicLevel} • ${nb.sourceCount} source(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteNotebook(nb.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete notebook",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_notebook_fab"),
                containerColor = IndigoAccent,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create notebook")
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
            title = { Text("New Offline Notebook") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Notebook title") },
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
                        label = { Text("Level / Course") },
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
                    modifier = Modifier.testTag("confirm_create_notebook")
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotebookDetailWorkspace(
    notebook: NotebookEntity,
    sources: List<NotebookSourceEntity>,
    outputs: List<NotebookOutputEntity>,
    isBusy: Boolean,
    answerText: String,
    citations: List<String>,
    onBack: () -> Unit,
    onAddSource: (String, String, String, String?) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onGenerateOutput: (String) -> Unit,
    onDeleteOutput: (Long) -> Unit,
    onBuildFlashcards: () -> Unit,
    onLaunchQuiz: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddSourceDialog by remember { mutableStateOf(false) }
    var question by remember { mutableStateOf("") }
    var strictOnly by remember { mutableStateOf(true) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Imported File"
                if (text.isNotBlank()) {
                    onAddSource(name, "FILE", text, uri.toString())
                } else {
                    onNotify("Selected file appears empty")
                }
            }.onFailure {
                onNotify("Could not read text from file")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader(
            title = notebook.title,
            subtitle = "${sources.size} source(s) • Offline NotebookLM",
            onBack = onBack,
            action = {
                IconButton(onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) }) {
                    Icon(Icons.Default.UploadFile, contentDescription = "Import .txt or .md file", tint = IndigoAccent)
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Sources (${sources.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Ask AI") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Studio") })
        }

        if (isBusy) {
            LoadingBanner(label = "Analyzing sources offline...", modifier = Modifier.padding(16.dp))
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddSourceDialog = true },
                                modifier = Modifier.weight(1f).testTag("add_source_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Text / Link")
                            }
                            OutlinedButton(
                                onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Import File")
                            }
                        }
                    }

                    if (sources.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.Description,
                                title = "No sources yet",
                                message = "Paste notes, definitions, YouTube transcripts, or import .txt/.md files. All indexing happens locally with zero API usage."
                            )
                        }
                    } else {
                        items(sources, key = { it.id }) { src ->
                            GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    src.sourceType,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                            Text(
                                                "${src.wordCount} words",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(src.title, style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            src.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSource(src.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete source", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Strict Source-Only Mode", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Refuses to invent facts not in your sources",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = strictOnly, onCheckedChange = { strictOnly = it })
                                }
                                OutlinedTextField(
                                    value = question,
                                    onValueChange = { question = it },
                                    label = { Text("Ask your notebook sources...") },
                                    modifier = Modifier.fillMaxWidth().testTag("notebook_question_input"),
                                    maxLines = 3
                                )
                                Button(
                                    onClick = { onAskNotebook(question, strictOnly) },
                                    enabled = question.isNotBlank() && !isBusy,
                                    modifier = Modifier.fillMaxWidth().testTag("ask_notebook_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Search & Cite Offline")
                                }
                            }
                        }
                    }

                    if (answerText.isNotBlank()) {
                        item {
                            GlassCard(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                borderColor = ElectricCyan.copy(alpha = 0.45f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ModelUsedPill("TF-IDF Cited • 0 API")
                                        IconButton(
                                            onClick = {
                                                GoogleAppsLauncher.shareTextToGoogleApp(
                                                    context,
                                                    "${notebook.title} — Cited Answer",
                                                    answerText
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share to Drive/Docs/Keep")
                                        }
                                    }
                                    Text(answerText, style = MaterialTheme.typography.bodyMedium)
                                    if (citations.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            citations.forEach { cite ->
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        cite,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Notebook Studio (Zero API)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Transform your sources into study artifacts and export to Google Drive, Docs, or Keep.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        val tools = listOf(
                            "SUMMARY" to "Summary",
                            "STUDY_GUIDE" to "Study Guide",
                            "GLOSSARY" to "Glossary",
                            "MIND_MAP" to "Mind Map",
                            "WORKSHEET" to "Worksheet + Key",
                            "NOTES" to "Structured Notes"
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tools.forEach { (id, label) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onGenerateOutput(id) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onBuildFlashcards,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Flashcards")
                            }
                            Button(
                                onClick = onLaunchQuiz,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Build Quiz")
                            }
                        }
                    }

                    if (outputs.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.AutoAwesome,
                                title = "No studio artifacts yet",
                                message = "Tap any chip above to synthesize guides, mind maps, glossaries, or practice worksheets directly from your sources."
                            )
                        }
                    } else {
                        items(outputs, key = { it.id }) { out ->
                            GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(out.title, style = MaterialTheme.typography.titleSmall)
                                            Text(out.outputType, style = MaterialTheme.typography.labelSmall, color = IndigoAccent)
                                        }
                                        IconButton(
                                            onClick = {
                                                GoogleAppsLauncher.shareTextToGoogleApp(context, out.title, out.content)
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share to Google Apps")
                                        }
                                        IconButton(onClick = { onDeleteOutput(out.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete output", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Text(out.content, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSourceDialog) {
        var title by remember { mutableStateOf("") }
        var sourceType by remember { mutableStateOf("TEXT") }
        var url by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            title = { Text("Add Notebook Source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TEXT", "MARKDOWN", "YOUTUBE", "URL").forEach { t ->
                            FilterChip(
                                selected = sourceType == t,
                                onClick = { sourceType = t },
                                label = { Text(t, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Source title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (sourceType == "YOUTUBE" || sourceType == "URL") {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text("Reference URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Paste notes / transcript / definitions") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddSource(title, sourceType, content, url.takeIf { it.isNotBlank() })
                        showAddSourceDialog = false
                    },
                    enabled = content.isNotBlank()
                ) { Text("Index Offline") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSourceDialog = false }) { Text("Cancel") }
            }
        )
    }
}
