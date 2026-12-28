package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.local.FlashcardEntity
import com.example.data.local.NotebookEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBadge
import com.example.ui.components.MetricPillCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    profile: ProfileEntity,
    notebooks: List<NotebookEntity>,
    flashcards: List<FlashcardEntity>,
    quizzes: List<QuizRecordEntity>,
    tasks: List<StudyTaskEntity>,
    sessions: List<StudySessionEntity>,
    onOpenChat: () -> Unit,
    onOpenNotebooks: () -> Unit,
    onOpenStudy: () -> Unit,
    onOpenGoogleApps: () -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val totalMinutes = sessions.sumOf { it.durationMinutes }
    val pendingTasks = tasks.filter { !it.completed }.take(4)
    val masteredCards = flashcards.count { it.mastered }
    val displayName = profile.name.trim().ifBlank { "Scholar" }
    val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Luminous Light Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFE0F2FE), Color(0xFFEDE9FE), Color(0xFFCFFAFE))
                        )
                    )
            ) {
                if (!inPreview) {
                    AsyncImage(
                        model = R.drawable.img_light_hero_1798440139814,
                        contentDescription = stringResource(R.string.content_desc_dashboard_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.25f),
                                    Color(0xFFF8FAFC).copy(alpha = 0.86f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientBadge(text = "OFFLINE • 0 API")
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PrivacyTip,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = EmeraldSuccess
                                    )
                                    Text(
                                        text = "No Login",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF065F46),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = "V100",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Welcome back, $displayName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "100% private on-device NotebookLM & study tutor. Zero emails, zero cloud quota used.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF334155),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Key Local Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPillCard(
                    label = "Notebooks",
                    value = notebooks.size.toString(),
                    icon = Icons.Default.MenuBook,
                    accent = IndigoAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = "Cards",
                    value = "$masteredCards/${flashcards.size}",
                    icon = Icons.Default.Style,
                    accent = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = "Study",
                    value = "${totalMinutes}m",
                    icon = Icons.Default.Timer,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Launchpad
        item {
            SectionHeader(
                title = "Quick Launchpad",
                subtitle = "Everything works immediately — no sign-in required"
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "Offline Tutor",
                    subtitle = "Math & notes",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    accent = ElectricCyan,
                    testTag = "quick_tutor",
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "NotebookLM",
                    subtitle = "Cited RAG",
                    icon = Icons.Default.AutoStories,
                    accent = IndigoAccent,
                    testTag = "quick_notebooks",
                    onClick = onOpenNotebooks,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "Practice Quiz",
                    subtitle = "${quizzes.size} completed",
                    icon = Icons.Default.Quiz,
                    accent = ElectricViolet,
                    testTag = "quick_quiz",
                    onClick = onOpenStudy,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "Google Apps",
                    subtitle = "14 linked apps",
                    icon = Icons.Default.Apps,
                    accent = EmeraldSuccess,
                    testTag = "quick_google_apps",
                    onClick = onOpenGoogleApps,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Local Engine Transparency Pill
        item {
            GlassCard(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflineBolt,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private Algorithmic Intelligence",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "TF-IDF source Q&A, math/equation solver, summaries, glossary, flashcards, quizzes & mind maps run locally with 0 API usage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Upcoming Tasks
        item {
            SectionHeader(
                title = "Upcoming Tasks",
                subtitle = if (pendingTasks.isEmpty()) "All clear for now" else "${pendingTasks.size} pending on this device",
                trailing = {
                    TextButton(onClick = onOpenGoogleApps) {
                        Text("Open Apps")
                    }
                }
            )
        }

        if (pendingTasks.isEmpty()) {
            item {
                GlassCard(
                    onClick = onOpenGoogleApps,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add a study goal or exam date",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Track assignments offline and push events to Google Calendar in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(pendingTasks, key = { it.id }) { task ->
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(
                                imageVector = if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (task.completed) "Mark incomplete" else "Mark complete",
                                tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary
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
                                text = "${task.subject} • Due ${dateFmt.format(Date(task.dueDateMillis))}",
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
                                imageVector = Icons.Default.Event,
                                contentDescription = "Add to Google Calendar",
                                tint = IndigoAccent
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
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
