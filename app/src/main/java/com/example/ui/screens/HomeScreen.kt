package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppsLauncher
import com.example.data.model.Flashcard
import com.example.data.model.Notebook
import com.example.data.model.QuizRecord
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.UserProfile
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialTag
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MetricCell
import com.example.ui.components.SectionHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    profile: UserProfile,
    notebooks: List<Notebook>,
    flashcards: List<Flashcard>,
    quizzes: List<QuizRecord>,
    tasks: List<StudyTask>,
    sessions: List<StudySession>,
    onOpenChat: () -> Unit,
    onOpenNotebooks: () -> Unit,
    onOpenStudy: () -> Unit,
    onOpenGoogleApps: () -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val pendingTasks = tasks.filter { !it.completed }.take(5)
    val masteredCards = flashcards.count { it.mastered }
    val displayName = profile.name.trim().ifBlank { "Scholar" }
    val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Editorial Masthead
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorialTag(text = "SYNCED", accented = true)
                    EditorialTag(text = profile.defaultModel)
                }
                Text(
                    text = "Welcome back, $displayName",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Pick up your notebooks, ask Gemini, or review pending tasks.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Key Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCell(
                    label = "Notebooks",
                    value = notebooks.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Mastered",
                    value = "$masteredCards/${flashcards.size}",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Minutes",
                    value = totalMinutes.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Concise Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Jump to")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialActionTile(
                        title = "Ask Tutor",
                        subtitle = "Chat & vision",
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        testTag = "quick_tutor",
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialActionTile(
                        title = "Open Notebooks",
                        subtitle = "${notebooks.size} indexed",
                        icon = Icons.Outlined.AutoStories,
                        testTag = "quick_notebooks",
                        onClick = onOpenNotebooks,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialActionTile(
                        title = "Start Quiz",
                        subtitle = "${quizzes.size} taken",
                        icon = Icons.Outlined.Quiz,
                        testTag = "quick_quiz",
                        onClick = onOpenStudy,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialActionTile(
                        title = "Launch Apps",
                        subtitle = "14 Google links",
                        icon = Icons.Outlined.Apps,
                        testTag = "quick_google_apps",
                        onClick = onOpenGoogleApps,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quiet Engine Status Line
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gemini via Firebase AI Logic",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Active profile: ${profile.defaultModel}. Streaming responses with automatic flash-lite failover.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Upcoming Tasks
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Upcoming",
                    subtitle = if (pendingTasks.isEmpty()) "Nothing due" else "${pendingTasks.size} pending",
                    trailing = {
                        TextButton(onClick = onOpenGoogleApps) {
                            Text("View apps")
                        }
                    }
                )
                if (pendingTasks.isEmpty()) {
                    EditorialCard(onClick = onOpenGoogleApps) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No upcoming tasks",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Open Tasks in the sidebar to schedule deadlines or push events to Google Calendar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (pendingTasks.isNotEmpty()) {
            item {
                EditorialCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        pendingTasks.forEachIndexed { idx, task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTask(task) }) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (task.completed) "Mark incomplete" else "Mark complete",
                                        tint = if (task.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${task.subject} · ${dateFmt.format(Date(task.dueDateMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        GoogleAppsLauncher.addEventToCalendar(
                                            context = context,
                                            title = "${task.subject}: ${task.title}",
                                            description = task.notes.ifBlank { "ExamMate V100 study task" },
                                            startMillis = task.dueDateMillis
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Event,
                                        contentDescription = "Add to Google Calendar",
                                        modifier = Modifier.size(19.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (idx < pendingTasks.lastIndex) {
                                HairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun EditorialActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
