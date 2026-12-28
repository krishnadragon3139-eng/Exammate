package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppLink
import com.example.core.GoogleAppsLauncher
import com.example.data.local.MemoryEntity
import com.example.data.local.NotebookEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.YoutubeItemEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBadge
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HubSection(val title: String) {
    MENU("Apps & Hub"),
    GOOGLE_APPS("Google Apps"),
    PROJECTS("Projects"),
    TASKS("Tasks & Planner"),
    YOUTUBE("YouTube Learning"),
    ANALYTICS("Analytics"),
    MEMORY("Memory Center"),
    SETTINGS("Settings & Privacy")
}

@Composable
fun EcosystemHubScreen(
    section: HubSection,
    onNavigate: (HubSection) -> Unit,
    profile: ProfileEntity,
    projects: List<ProjectEntity>,
    tasks: List<StudyTaskEntity>,
    notebooks: List<NotebookEntity>,
    youtubeItems: List<YoutubeItemEntity>,
    sessions: List<StudySessionEntity>,
    quizzes: List<QuizRecordEntity>,
    memories: List<MemoryEntity>,
    onSaveProfile: (String, String, String, String, String, String, List<String>, List<String>, String, Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onAddProject: (String, String, String, String) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onAddTask: (String, String, Long, String, String, String) -> Unit,
    onToggleTask: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddYoutube: (String, String, String, String, String) -> Unit,
    onSummarizeYoutube: (YoutubeItemEntity) -> Unit,
    onSendYoutubeToNotebook: (YoutubeItemEntity, Long) -> Unit,
    onDeleteYoutube: (Long) -> Unit,
    onLogSession: (String, String, Long, String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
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
        HubSection.SETTINGS -> PrivacySettingsView(profile, onSaveProfile, onSetThemeMode, onToggleMemory, { onNavigate(HubSection.MENU) }, modifier)
    }
}

@Composable
private fun HubMenuView(onNavigate: (HubSection) -> Unit, modifier: Modifier = Modifier) {
    val itemsList = listOf(
        Triple(HubSection.GOOGLE_APPS, "Connect every Google app with zero login", Icons.Default.Apps to EmeraldSuccess),
        Triple(HubSection.TASKS, "Offline study planner + Google Calendar export", Icons.Default.TaskAlt to IndigoAccent),
        Triple(HubSection.YOUTUBE, "Open YouTube & summarize transcripts offline", Icons.Default.PlayCircle to Color(0xFFDC2626)),
        Triple(HubSection.PROJECTS, "Organize courses, syllabi & notes privately", Icons.Default.Folder to ElectricCyan),
        Triple(HubSection.ANALYTICS, "Local study minutes & quiz accuracy chart", Icons.Default.Analytics to ElectricViolet),
        Triple(HubSection.MEMORY, "Save custom study preferences on-device", Icons.Default.Psychology to Color(0xFF0284C7)),
        Triple(HubSection.SETTINGS, "Light gradient / dark theme & privacy controls", Icons.Default.Settings to Color(0xFF475569))
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("hub_menu_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Google Apps & Workspace", style = MaterialTheme.typography.headlineSmall)
                    Text("Zero sign-in • Zero OAuth token sharing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GradientBadge("PRIVATE")
            }
        }
        items(itemsList) { (target, subtitle, iconPair) ->
            GlassCard(
                onClick = { onNavigate(target) },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth().testTag("hub_item_${target.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(iconPair.second.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(iconPair.first, contentDescription = null, tint = iconPair.second)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.title, style = MaterialTheme.typography.titleMedium)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
            title = "All Google Apps",
            subtitle = "Zero-login Android app links & share",
            onBack = onBack,
            action = {
                IconButton(
                    onClick = {
                        GoogleAppsLauncher.shareTextToGoogleApp(
                            context,
                            "ExamMate V100 Study Hub",
                            "Shared from ExamMate V100 (100% private offline workspace)."
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share notes to any Google app")
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = EmeraldSuccess)
                        Text(
                            "No email or OAuth sign-in required. ExamMate opens your installed Google apps directly and sends notes via Android Share, Calendar Intent, or Gmail draft composer — it never reads your private inbox or Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(GoogleAppsLauncher.apps, key = { it.id }) { app ->
                GoogleAppRowCard(app = app, onOpen = {
                    when (app.id) {
                        "calendar" -> GoogleAppsLauncher.addEventToCalendar(context, "ExamMate Study Session", "Focus revision block", System.currentTimeMillis() + 3_600_000L)
                        "gmail" -> GoogleAppsLauncher.composeEmailDraft(context, "Study Notes", "Drafted from ExamMate V100")
                        else -> GoogleAppsLauncher.launchApp(context, app)
                    }
                })
            }
        }
    }
}

@Composable
private fun GoogleAppRowCard(app: GoogleAppLink, onOpen: () -> Unit) {
    GlassCard(
        onClick = onOpen,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth().testTag("google_app_${app.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.name, style = MaterialTheme.typography.titleSmall)
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            app.category,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(app.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = app.actionLabel, tint = IndigoAccent)
        }
    }
}

@Composable
private fun ProjectsView(
    projects: List<ProjectEntity>,
    onAdd: (String, String, String, String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Projects", "Private local workspaces", onBack) {
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add project") }
        }
        if (projects.isEmpty()) {
            EmptyStatePanel(Icons.Default.Folder, "No projects yet", "Group your exam subjects, syllabi, and goals cleanly on-device.", actionButton = {
                Button(onClick = { showAdd = true }) { Text("Create Project") }
            })
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(projects, key = { it.id }) { p ->
                    GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall)
                                Text("${p.subject} • ${p.description.ifBlank { "Local workspace" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDelete(p.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error) }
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
            title = { Text("New Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAdd(name, subject, desc, ""); showAdd = false }, enabled = name.isNotBlank()) { Text("Create") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TasksPlannerView(
    tasks: List<StudyTaskEntity>,
    onAdd: (String, String, Long, String, String, String) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Tasks & Planner", "Sync items to Google Calendar", onBack) {
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add task") }
        }
        if (tasks.isEmpty()) {
            EmptyStatePanel(Icons.Default.TaskAlt, "No tasks yet", "Add deadlines or revision goals and send them straight to Google Calendar.", actionButton = {
                Button(onClick = { showAdd = true }) { Text("Add Task") }
            })
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tasks, key = { it.id }) { task ->
                    GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggle(task.id, !task.completed) }) {
                                Icon(
                                    if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle task",
                                    tint = if (task.completed) EmeraldSuccess else IndigoAccent
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${task.subject} • ${dateFmt.format(Date(task.dueDateMillis))} • ${task.priority}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                GoogleAppsLauncher.addEventToCalendar(context, "${task.subject}: ${task.title}", task.notes, task.dueDateMillis)
                            }) {
                                Icon(Icons.Default.Event, contentDescription = "Add to Google Calendar", tint = IndigoAccent)
                            }
                            IconButton(onClick = { onDelete(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error)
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
            title = { Text("Add Study Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = daysAhead, onValueChange = { daysAhead = it.filter(Char::isDigit) }, label = { Text("Due in days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val d = daysAhead.toLongOrNull()?.coerceIn(0, 365) ?: 1L
                    onAdd(title, subject, System.currentTimeMillis() + d * 86_400_000L, "STUDY", priority, "")
                    showAdd = false
                }, enabled = title.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun YoutubeLearningView(
    itemsList: List<YoutubeItemEntity>,
    notebooks: List<NotebookEntity>,
    onAdd: (String, String, String, String, String) -> Unit,
    onSummarize: (YoutubeItemEntity) -> Unit,
    onSendToNotebook: (YoutubeItemEntity, Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("YouTube Learning", "Summarize transcripts offline", onBack) {
            Row {
                IconButton(onClick = {
                    GoogleAppsLauncher.apps.firstOrNull { it.id == "youtube" }?.let { GoogleAppsLauncher.launchApp(context, it) }
                }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open YouTube app")
                }
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add video notes")
                }
            }
        }
        if (itemsList.isEmpty()) {
            EmptyStatePanel(Icons.Default.PlayCircle, "No saved lectures", "Open YouTube, copy a transcript or notes, then summarize it offline or send to a Notebook.", actionButton = {
                Button(onClick = { showAdd = true }) { Text("Save Lecture") }
            })
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(itemsList, key = { it.id }) { item ->
                    GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(item.channel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDelete(item.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete video", tint = MaterialTheme.colorScheme.error) }
                            }
                            if (item.summary.isNotBlank()) {
                                Text(item.summary, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSummarize(item) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Summarize")
                                }
                                if (notebooks.isNotEmpty()) {
                                    OutlinedButton(onClick = { onSendToNotebook(item, notebooks.first().id) }, modifier = Modifier.weight(1f)) {
                                        Text("To Notebook")
                                    }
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
            title = { Text("Save YouTube Lecture") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = channel, onValueChange = { channel = it }, label = { Text("Channel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("YouTube URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = transcript, onValueChange = { transcript = it }, label = { Text("Paste transcript or notes") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAdd(title, channel, url, transcript, ""); showAdd = false }, enabled = title.isNotBlank()) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AnalyticsView(
    sessions: List<StudySessionEntity>,
    quizzes: List<QuizRecordEntity>,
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

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Analytics", "100% local study stats", onBack) {
            IconButton(onClick = { showLog = true }) { Icon(Icons.Default.Add, contentDescription = "Log session") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Study Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${totalMins} min", style = MaterialTheme.typography.headlineSmall, color = IndigoAccent)
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Quiz Accuracy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$accuracy%", style = MaterialTheme.typography.headlineSmall, color = EmeraldSuccess)
                        }
                    }
                }
            }
            if (bySubject.isNotEmpty()) {
                item {
                    GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Minutes by Subject", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(12.dp))
                            val maxVal = bySubject.maxOf { it.value }.coerceAtLeast(1L).toFloat()
                            Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                val count = bySubject.size
                                val slotW = size.width / count
                                val barW = slotW * 0.55f
                                bySubject.forEachIndexed { idx, (_, mins) ->
                                    val h = (mins.toFloat() / maxVal) * (size.height - 16f)
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(listOf(ElectricCyan, IndigoAccent)),
                                        topLeft = Offset(left, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(14f, 14f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                bySubject.forEach { (subj, mins) ->
                                    Text("${subj.take(6)}\n${mins}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            title = { Text("Log Study Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onLogSession(subject, topic, mins.toLongOrNull() ?: 30L, "STUDY"); showLog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MemoryCenterView(
    memories: List<MemoryEntity>,
    onAdd: (String, String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Memory Center", "Local study preferences", onBack) {
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add memory") }
        }
        if (memories.isEmpty()) {
            EmptyStatePanel(Icons.Default.Psychology, "No saved memories", "Record your target exams, preferred formulas, or weak topics privately on this device.", actionButton = {
                Button(onClick = { showAdd = true }) { Text("Add Note") }
            })
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(memories, key = { it.id }) { m ->
                    GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.layer, style = MaterialTheme.typography.labelSmall, color = IndigoAccent)
                                Text(m.content, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { onDelete(m.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        var layer by remember { mutableStateOf("EXAM GOAL") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Local Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = layer, onValueChange = { layer = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("What should ExamMate remember?") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAdd(layer, text); showAdd = false }, enabled = text.isNotBlank()) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PrivacySettingsView(
    profile: ProfileEntity,
    onSaveProfile: (String, String, String, String, String, String, List<String>, List<String>, String, Boolean) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var country by remember(profile.country) { mutableStateOf(profile.country) }
    var grade by remember(profile.gradeOrCourse) { mutableStateOf(profile.gradeOrCourse) }
    var subjects by remember(profile.subjectsCsv) { mutableStateOf(profile.subjectsCsv) }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenHeader("Settings & Privacy", "No account • Zero personal tracking", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(EmeraldSuccess.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = EmeraldSuccess)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("100% Private Local Storage", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "No email required, no cloud sign-in, no Gemini API calls burned. Everything stays inside this device's Room database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Theme Style", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LIGHT" to "Light Gradient", "DARK" to "Dark Cosmic", "SYSTEM" to "System").forEach { (id, label) ->
                                FilterChip(
                                    selected = profile.themeMode.equals(id, ignoreCase = true),
                                    onClick = { onSetThemeMode(id) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Optional Study Preferences (Nickname only)", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nickname (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country / Curriculum") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade / Course") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text("Subjects (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable local memory notes", style = MaterialTheme.typography.bodyMedium)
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
                                    profile.examGoalsCsv.split(",").filter { it.isNotBlank() },
                                    subjects.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                    profile.themeMode,
                                    profile.memoryEnabled
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Preferences Locally")
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        GoogleAppsLauncher.shareTextToGoogleApp(
                            context,
                            "ExamMate V100 Profile Summary",
                            "Nickname: ${profile.name}\nCountry: ${profile.country}\nGrade: ${profile.gradeOrCourse}\nSubjects: ${profile.subjectsCsv}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Export Profile via Share Sheet")
                }
            }
        }
    }
}
