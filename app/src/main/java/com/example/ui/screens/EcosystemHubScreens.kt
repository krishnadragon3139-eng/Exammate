package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppLink
import com.example.core.GoogleAppsLauncher
import com.example.data.model.MemoryItem
import com.example.data.model.Notebook
import com.example.data.model.Project
import com.example.data.model.QuizRecord
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.UserProfile
import com.example.data.model.YoutubeStudyItem
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MetricCell
import com.example.ui.components.SubScreenHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HubSection(val title: String) {
    MENU("Apps & Hub"),
    GOOGLE_APPS("Google Apps"),
    PROJECTS("Projects"),
    TASKS("Tasks"),
    YOUTUBE("YouTube"),
    ANALYTICS("Analytics"),
    MEMORY("Memory"),
    SETTINGS("Settings")
}

@Composable
fun EcosystemHubScreen(
    section: HubSection,
    onNavigate: (HubSection) -> Unit,
    profile: UserProfile,
    userEmail: String?,
    projects: List<Project>,
    tasks: List<StudyTask>,
    notebooks: List<Notebook>,
    youtubeItems: List<YoutubeStudyItem>,
    sessions: List<StudySession>,
    quizzes: List<QuizRecord>,
    memories: List<MemoryItem>,
    onSaveProfile: (String, String, String, String, String, String, List<String>, List<String>, String, String, Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetDefaultModel: (String) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onAddProject: (String, String, String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTask: (String, String, Long, String, String, String) -> Unit,
    onToggleTask: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddYoutube: (String, String, String, String, String) -> Unit,
    onSummarizeYoutube: (YoutubeStudyItem) -> Unit,
    onSendYoutubeToNotebook: (YoutubeStudyItem, String) -> Unit,
    onDeleteYoutube: (String) -> Unit,
    onLogSession: (String, String, Long, String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (section != HubSection.MENU) {
        BackHandler { onNavigate(HubSection.MENU) }
    }

    when (section) {
        HubSection.MENU -> HubMenuView(onNavigate, modifier)
        HubSection.GOOGLE_APPS -> GoogleAppsHubView(onBack = { onNavigate(HubSection.MENU) }, modifier = modifier)
        HubSection.PROJECTS -> ProjectsView(projects, onAddProject, onDeleteProject, { onNavigate(HubSection.MENU) }, modifier)
        HubSection.TASKS -> TasksPlannerView(tasks, onAddTask, onToggleTask, onDeleteTask, { onNavigate(HubSection.MENU) }, modifier)
        HubSection.YOUTUBE -> YoutubeLearningView(youtubeItems, notebooks, onAddYoutube, onSummarizeYoutube, onSendYoutubeToNotebook, onDeleteYoutube, { onNavigate(HubSection.MENU) }, modifier)
        HubSection.ANALYTICS -> AnalyticsView(sessions, quizzes, onLogSession, { onNavigate(HubSection.MENU) }, modifier)
        HubSection.MEMORY -> MemoryCenterView(memories, onAddMemory, onDeleteMemory, { onNavigate(HubSection.MENU) }, modifier)
        HubSection.SETTINGS -> CloudSettingsView(
            profile = profile,
            userEmail = userEmail,
            onSaveProfile = onSaveProfile,
            onSetThemeMode = onSetThemeMode,
            onSetDefaultModel = onSetDefaultModel,
            onToggleMemory = onToggleMemory,
            onSignOut = onSignOut,
            onBack = { onNavigate(HubSection.MENU) },
            modifier = modifier
        )
    }
}

@Composable
private fun HubMenuView(onNavigate: (HubSection) -> Unit, modifier: Modifier = Modifier) {
    val itemsList = listOf(
        Triple(HubSection.GOOGLE_APPS, "Launch 14 Google apps & share notes", Icons.Outlined.Apps),
        Triple(HubSection.TASKS, "Deadlines synced with Google Calendar", Icons.Outlined.TaskAlt),
        Triple(HubSection.YOUTUBE, "Save lectures & summarize transcripts", Icons.Outlined.PlayCircle),
        Triple(HubSection.PROJECTS, "Organize courses & syllabi", Icons.Outlined.Folder),
        Triple(HubSection.ANALYTICS, "Study minutes & quiz accuracy", Icons.Outlined.Analytics),
        Triple(HubSection.MEMORY, "Personal context for Gemini", Icons.Outlined.Psychology),
        Triple(HubSection.SETTINGS, "Model, theme, profile & account", Icons.Outlined.Settings)
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("hub_menu_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Apps & Hub", style = MaterialTheme.typography.displayMedium)
                Text(
                    "Connected Google tools and workspace modules.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            EditorialCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    itemsList.forEachIndexed { idx, (target, subtitle, icon) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(target) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("hub_item_${target.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(target.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < itemsList.lastIndex) {
                            HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleAppsHubView(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxSize().testTag("google_apps_screen")) {
        SubScreenHeader(
            title = "Google Apps",
            subtitle = "14 linked Android shortcuts",
            onBack = onBack,
            action = {
                IconButton(
                    onClick = {
                        GoogleAppsLauncher.shareTextToGoogleApp(
                            context,
                            "ExamMate V100",
                            "Shared from ExamMate V100."
                        )
                    }
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share notes", modifier = Modifier.size(19.dp))
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "Open any Google app directly or share notes, events, and email drafts via standard Android intents.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        GoogleAppsLauncher.apps.forEachIndexed { idx, app ->
                            GoogleAppRow(app = app) {
                                when (app.id) {
                                    "calendar" -> GoogleAppsLauncher.addEventToCalendar(
                                        context,
                                        "ExamMate Study Session",
                                        "Focus revision block",
                                        System.currentTimeMillis() + 3_600_000L
                                    )
                                    "gmail" -> GoogleAppsLauncher.composeEmailDraft(
                                        context,
                                        "Study Notes",
                                        "Drafted from ExamMate V100"
                                    )
                                    else -> GoogleAppsLauncher.launchApp(context, app)
                                }
                            }
                            if (idx < GoogleAppsLauncher.apps.lastIndex) {
                                HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleAppRow(app: GoogleAppLink, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("google_app_${app.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(app.name, style = MaterialTheme.typography.titleSmall)
                EditorialTag(text = app.category)
            }
            Text(
                app.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = app.actionLabel,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProjectsView(
    projects: List<Project>,
    onAdd: (String, String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Projects", "Course & syllabus workspaces", onBack) {
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add project")
            }
        }
        if (projects.isEmpty()) {
            EmptyStatePanel(
                Icons.Outlined.Folder,
                "No projects yet",
                "Group subjects, syllabi, and custom instructions in one place.",
                actionButton = {
                    Button(
                        onClick = { showAdd = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) { Text("Create project") }
                }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                item {
                    EditorialCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            projects.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${p.subject} · ${p.description.ifBlank { "Workspace" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDelete(p.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete project",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < projects.lastIndex) {
                                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("General") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("New project", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAdd(name, subject, desc, ""); showAdd = false },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TasksPlannerView(
    tasks: List<StudyTask>,
    onAdd: (String, String, Long, String, String, String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Tasks", "Synced · export to Calendar", onBack) {
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add task")
            }
        }
        if (tasks.isEmpty()) {
            EmptyStatePanel(
                Icons.Outlined.TaskAlt,
                "No tasks scheduled",
                "Track exam deadlines and push sessions to Google Calendar.",
                actionButton = {
                    Button(
                        onClick = { showAdd = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) { Text("Add task") }
                }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                item {
                    EditorialCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tasks.forEachIndexed { idx, task ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { onToggle(task.id, !task.completed) }) {
                                        Icon(
                                            if (task.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = "Toggle task",
                                            modifier = Modifier.size(20.dp),
                                            tint = if (task.completed) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${task.subject} · ${dateFmt.format(Date(task.dueDateMillis))} · ${task.priority}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        GoogleAppsLauncher.addEventToCalendar(context, "${task.subject}: ${task.title}", task.notes, task.dueDateMillis)
                                    }) {
                                        Icon(
                                            Icons.Outlined.Event,
                                            contentDescription = "Add to Google Calendar",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDelete(task.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete task",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < tasks.lastIndex) {
                                    HairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Mathematics") }
        var priority by remember { mutableStateOf("MEDIUM") }
        var daysAhead by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Add task", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = daysAhead, onValueChange = { daysAhead = it.filter(Char::isDigit) }, label = { Text("Due in days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) }, shape = RoundedCornerShape(6.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val d = daysAhead.toLongOrNull()?.coerceIn(0, 365) ?: 1L
                        onAdd(title, subject, System.currentTimeMillis() + d * 86_400_000L, "STUDY", priority, "")
                        showAdd = false
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun YoutubeLearningView(
    itemsList: List<YoutubeStudyItem>,
    notebooks: List<Notebook>,
    onAdd: (String, String, String, String, String) -> Unit,
    onSummarize: (YoutubeStudyItem) -> Unit,
    onSendToNotebook: (YoutubeStudyItem, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("YouTube", "Summarize lecture transcripts", onBack) {
            Row {
                IconButton(onClick = {
                    GoogleAppsLauncher.apps.firstOrNull { it.id == "youtube" }?.let { GoogleAppsLauncher.launchApp(context, it) }
                }) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open YouTube", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add lecture")
                }
            }
        }
        if (itemsList.isEmpty()) {
            EmptyStatePanel(
                Icons.Outlined.PlayCircle,
                "No saved lectures",
                "Paste a transcript from YouTube to summarize or send straight to a notebook.",
                actionButton = {
                    Button(
                        onClick = { showAdd = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) { Text("Save lecture") }
                }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(itemsList, key = { it.id }) { item ->
                    EditorialCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        item.channel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete lecture",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (item.aiSummary.isNotBlank()) {
                                HairlineDivider()
                                FormattedTutorText(
                                    markdown = item.aiSummary,
                                    textColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSummarize(item) },
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Summarize")
                                }
                                if (notebooks.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onSendToNotebook(item, notebooks.first().id) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Save to notebook") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var channel by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var transcript by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Save lecture", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = channel, onValueChange = { channel = it }, label = { Text("Channel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("YouTube URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = transcript, onValueChange = { transcript = it }, label = { Text("Transcript or notes") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAdd(title, channel, url, transcript, ""); showAdd = false },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AnalyticsView(
    sessions: List<StudySession>,
    quizzes: List<QuizRecord>,
    onLogSession: (String, String, Long, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLog by remember { mutableStateOf(false) }
    val totalMins = sessions.sumOf { it.durationMinutes }
    val totalQ = quizzes.sumOf { it.totalQuestions }.coerceAtLeast(1L)
    val correctQ = quizzes.sumOf { it.correctAnswers }
    val accuracy = if (quizzes.isEmpty()) 0 else ((correctQ * 100) / totalQ).toInt()
    val bySubject = sessions.groupBy { it.subject }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }.entries.take(5)
    val barColor = MaterialTheme.colorScheme.primary
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Analytics", "Study time & quiz accuracy", onBack) {
            IconButton(onClick = { showLog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Log session")
            }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCell(label = "Study minutes", value = totalMins.toString(), modifier = Modifier.weight(1f))
                    MetricCell(label = "Accuracy", value = "$accuracy%", modifier = Modifier.weight(1f))
                }
            }
            if (bySubject.isEmpty()) {
                item {
                    EditorialCard {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Analytics,
                            title = "No sessions logged",
                            message = "Complete a quiz or tap + to log focused study minutes.",
                            actionButton = {
                                OutlinedButton(onClick = { showLog = true }, shape = RoundedCornerShape(8.dp)) {
                                    Text("Log session")
                                }
                            }
                        )
                    }
                }
            } else {
                item {
                    EditorialCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "MINUTES BY SUBJECT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            val maxVal = bySubject.maxOf { it.value }.coerceAtLeast(1L).toFloat()
                            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                drawLine(
                                    color = baselineColor,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 2f
                                )
                                val count = bySubject.size
                                val slotW = size.width / count
                                val barW = slotW * 0.45f
                                bySubject.forEachIndexed { idx, (_, mins) ->
                                    val h = (mins.toFloat() / maxVal) * (size.height - 16f)
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(left, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                bySubject.forEach { (subj, mins) ->
                                    Text(
                                        "${subj.take(6)} · ${mins}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLog) {
        var subject by remember { mutableStateOf("Physics") }
        var topic by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showLog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Log session", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onLogSession(subject, topic, mins.toLongOrNull() ?: 30L, "STUDY"); showLog = false },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MemoryCenterView(
    memories: List<MemoryItem>,
    onAdd: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Memory", "Personal context for Gemini", onBack) {
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add memory")
            }
        }
        if (memories.isEmpty()) {
            EmptyStatePanel(
                Icons.Outlined.Psychology,
                "No saved memories",
                "Store exam targets, preferred style, or weak areas so Gemini tailors answers.",
                actionButton = {
                    Button(
                        onClick = { showAdd = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) { Text("Add memory") }
                }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                item {
                    EditorialCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            memories.forEachIndexed { idx, m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        EditorialTag(text = m.layer)
                                        Text(m.content, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(onClick = { onDelete(m.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete memory",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < memories.lastIndex) {
                                    HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        val layers = listOf("PROFILE", "PROJECT", "NOTEBOOK", "CONVERSATION", "PROGRESS")
        var layer by remember { mutableStateOf("PROFILE") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Add memory", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        layers.forEach { l ->
                            FilterChip(selected = layer == l, onClick = { layer = l }, label = { Text(l, style = MaterialTheme.typography.labelSmall) }, shape = RoundedCornerShape(6.dp))
                        }
                    }
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Note for Gemini") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAdd(layer, text); showAdd = false },
                    enabled = text.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CloudSettingsView(
    profile: UserProfile,
    userEmail: String?,
    onSaveProfile: (String, String, String, String, String, String, List<String>, List<String>, String, String, Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetDefaultModel: (String) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var country by remember(profile.country) { mutableStateOf(profile.country) }
    var grade by remember(profile.gradeOrCourse) { mutableStateOf(profile.gradeOrCourse) }
    var subjects by remember(profile.subjects) { mutableStateOf(profile.subjects.joinToString(", ")) }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Settings", userEmail ?: "Signed in", onBack)
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Firebase AI Logic active", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Account: ${userEmail ?: "Connected"}. Secured by App Check — no manual API key required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("MODEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "AUTO" to "Auto failover",
                                "HYDROGEN" to "Hydrogen",
                                "FLASH_LITE" to "Flash Lite"
                            ).forEach { (id, label) ->
                                FilterChip(
                                    selected = profile.defaultModel.equals(id, ignoreCase = true),
                                    onClick = { onSetDefaultModel(id) },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(6.dp)
                                )
                            }
                        }
                        HairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("LIGHT" to "Light", "DARK" to "Dark", "SYSTEM" to "System").forEach { (id, label) ->
                                FilterChip(
                                    selected = profile.themeMode.equals(id, ignoreCase = true),
                                    onClick = { onSetThemeMode(id) },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(6.dp)
                                )
                            }
                        }
                    }
                }
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PROFILE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country / Curriculum") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade / Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text("Subjects (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Use memory in Gemini replies", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = profile.memoryEnabled, onCheckedChange = onToggleMemory)
                        }
                        Button(
                            onClick = {
                                onSaveProfile(
                                    name,
                                    country,
                                    profile.language,
                                    profile.educationLevel,
                                    grade,
                                    profile.learningStyle,
                                    profile.examGoals,
                                    subjects.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                    profile.defaultModel,
                                    profile.themeMode,
                                    profile.memoryEnabled
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save profile")
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        GoogleAppsLauncher.shareTextToGoogleApp(
                            context,
                            "ExamMate Profile",
                            "Name: ${profile.name}\nCountry: ${profile.country}\nGrade: ${profile.gradeOrCourse}\nSubjects: ${profile.subjects.joinToString(", ")}"
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export profile")
                }
            }
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign out")
                }
            }
        }
    }
}
