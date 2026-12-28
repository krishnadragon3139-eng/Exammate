package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppsLauncher
import com.example.data.model.Notebook
import com.example.data.model.NotebookOutput
import com.example.data.model.NotebookSource
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LoadingBanner
import com.example.ui.components.ModelUsedPill
import com.example.ui.components.SubScreenHeader

@Composable
fun NotebooksScreen(
    notebooks: List<Notebook>,
    activeNotebookId: String?,
    sources: List<NotebookSource>,
    outputs: List<NotebookOutput>,
    isBusy: Boolean,
    answerText: String,
    citations: List<String>,
    onSelectNotebook: (String?) -> Unit,
    onCreateNotebook: (String, String, String, String) -> Unit,
    onDeleteNotebook: (String) -> Unit,
    onAddSource: (String, String, String, String, String?) -> Unit,
    onDeleteSource: (String, String) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onGenerateOutput: (Notebook, String) -> Unit,
    onDeleteOutput: (String, String) -> Unit,
    onBuildFlashcards: (Notebook) -> Unit,
    onLaunchQuiz: (Notebook) -> Unit,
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
        LazyColumn(
            modifier = modifier.fillMaxSize().testTag("notebooks_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Editorial Masthead
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Notebooks",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Source-grounded synthesis, citations, and study guides.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.testTag("add_notebook_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            if (notebooks.isEmpty()) {
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.surface) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.AutoStories,
                            title = "No notebooks yet",
                            message = "Create a notebook, import .txt or .md notes, and ask Gemini strictly grounded questions with citations.",
                            actionButton = {
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.testTag("create_first_notebook_button")
                                ) {
                                    Text("Create notebook")
                                }
                            }
                        )
                    }
                }
            } else {
                item {
                    EditorialCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            notebooks.forEachIndexed { idx, nb ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
                                        .testTag("notebook_card_${nb.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        TextButton(
                                            onClick = { onSelectNotebook(nb.id) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = nb.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "${nb.subject} · ${nb.academicLevel} · ${nb.sourceCount} source(s)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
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
                                if (idx < notebooks.lastIndex) {
                                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                }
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
            shape = RoundedCornerShape(12.dp),
            title = { Text("New notebook", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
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
                        label = { Text("Level") },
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

@Composable
private fun NotebookDetailWorkspace(
    notebook: Notebook,
    sources: List<NotebookSource>,
    outputs: List<NotebookOutput>,
    isBusy: Boolean,
    answerText: String,
    citations: List<String>,
    onBack: () -> Unit,
    onAddSource: (String, String, String, String?) -> Unit,
    onDeleteSource: (String) -> Unit,
    onAskNotebook: (String, Boolean) -> Unit,
    onGenerateOutput: (String) -> Unit,
    onDeleteOutput: (String) -> Unit,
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
                    onNotify("Selected file is empty")
                }
            }.onFailure {
                onNotify("Could not read file text")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader(
            title = notebook.title,
            subtitle = "${notebook.subject} · ${sources.size} source(s)",
            onBack = onBack,
            action = {
                IconButton(onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) }) {
                    Icon(
                        Icons.Outlined.UploadFile,
                        contentDescription = "Import .txt or .md file",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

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
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Ask") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Studio") })
        }

        if (isBusy) {
            LoadingBanner(label = "Synthesizing from sources...", modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddSourceDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier.weight(1f).testTag("add_source_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add source")
                            }
                            OutlinedButton(
                                onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "text/*")) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import file")
                            }
                        }
                    }

                    if (sources.isEmpty()) {
                        item {
                            EditorialCard {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.Description,
                                    title = "No sources added",
                                    message = "Paste lecture notes, transcripts, or import .txt and .md files to ground Gemini answers."
                                )
                            }
                        }
                    } else {
                        item {
                            EditorialCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    sources.forEachIndexed { idx, src ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    EditorialTag(text = src.sourceType)
                                                    Text(
                                                        "${src.wordCount} words",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(src.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    src.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        EditorialCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Strict source-only", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Cite only facts present in your uploaded sources",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = strictOnly, onCheckedChange = { strictOnly = it })
                                }
                                OutlinedTextField(
                                    value = question,
                                    onValueChange = { question = it },
                                    label = { Text("Ask your sources") },
                                    modifier = Modifier.fillMaxWidth().testTag("notebook_question_input"),
                                    maxLines = 3
                                )
                                Button(
                                    onClick = { onAskNotebook(question, strictOnly) },
                                    enabled = question.isNotBlank() && !isBusy,
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("ask_notebook_button")
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask and cite")
                                }
                            }
                        }
                    }

                    if (answerText.isNotBlank()) {
                        item {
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
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ModelUsedPill("Grounded answer")
                                        IconButton(
                                            onClick = {
                                                GoogleAppsLauncher.shareTextToGoogleApp(
                                                    context,
                                                    "${notebook.title} — Answer",
                                                    answerText
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    FormattedTutorText(
                                        markdown = answerText,
                                        textColor = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (citations.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            citations.forEach { cite ->
                                                EditorialTag(text = cite, accented = true)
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
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Generate artifacts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Create concise study outputs directly from this notebook.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    item {
                        val tools = listOf(
                            "SUMMARY" to "Summarize",
                            "STUDY_GUIDE" to "Study guide",
                            "GLOSSARY" to "Glossary",
                            "MIND_MAP" to "Mind map",
                            "WORKSHEET" to "Worksheet",
                            "NOTES" to "Notes"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tools.forEach { (id, label) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onGenerateOutput(id) },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = false,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onBuildFlashcards,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Build cards")
                                }
                                Button(
                                    onClick = onLaunchQuiz,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Build quiz")
                                }
                            }
                        }
                    }

                    if (outputs.isEmpty()) {
                        item {
                            EditorialCard {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.AutoAwesome,
                                    title = "No outputs yet",
                                    message = "Choose a format above to synthesize study notes, glossaries, or practice worksheets."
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
                                                "${out.outputType} · ${out.modelUsed}",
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

    if (showAddSourceDialog) {
        var title by remember { mutableStateOf("") }
        var sourceType by remember { mutableStateOf("TEXT") }
        var url by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Add source", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("TEXT", "MARKDOWN", "YOUTUBE", "URL").forEach { t ->
                            FilterChip(
                                selected = sourceType == t,
                                onClick = { sourceType = t },
                                label = { Text(t, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(6.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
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
                        label = { Text("Paste text or transcript") },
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
                    enabled = content.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSourceDialog = false }) { Text("Cancel") }
            }
        )
    }
}
