package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppsLauncher
import com.example.data.local.FlashcardEntity
import com.example.data.local.NotebookEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.model.CurriculumCatalog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingBanner
import com.example.ui.components.ModelUsedPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.viewmodel.QuizSessionState

@Composable
fun StudyHubScreen(
    initialTab: Int,
    notebooks: List<NotebookEntity>,
    flashcards: List<FlashcardEntity>,
    quizzes: List<QuizRecordEntity>,
    toolBusy: Boolean,
    toolResult: String,
    quizState: QuizSessionState?,
    onRunTool: (String, String, String) -> Unit,
    onAddFlashcard: (String, String, String, String) -> Unit,
    onGenerateFlashcards: (String, String, String) -> Unit,
    onMarkFlashcard: (Long, Boolean) -> Unit,
    onDeleteFlashcard: (Long) -> Unit,
    onStartQuiz: (String, String, Long?) -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    onNextQuestion: () -> Unit,
    onPrevQuestion: () -> Unit,
    onSubmitQuiz: () -> Unit,
    onCloseQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) { selectedTab = initialTab }

    Column(modifier = modifier.fillMaxSize().testTag("study_hub_screen")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Study Studio", style = MaterialTheme.typography.headlineSmall)
            ModelUsedPill("Offline • 0 API")
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tools") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Cards (${flashcards.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Quiz") })
        }

        when (selectedTab) {
            0 -> StudyToolsTab(
                toolBusy = toolBusy,
                toolResult = toolResult,
                onRunTool = onRunTool
            )
            1 -> FlashcardsTab(
                flashcards = flashcards,
                onAddFlashcard = onAddFlashcard,
                onGenerateFlashcards = onGenerateFlashcards,
                onMarkFlashcard = onMarkFlashcard,
                onDeleteFlashcard = onDeleteFlashcard
            )
            2 -> QuizTab(
                notebooks = notebooks,
                records = quizzes,
                quizState = quizState,
                onStartQuiz = onStartQuiz,
                onSelectAnswer = onSelectQuizAnswer,
                onNext = onNextQuestion,
                onPrev = onPrevQuestion,
                onSubmit = onSubmitQuiz,
                onClose = onCloseQuiz
            )
        }
    }
}

@Composable
private fun StudyToolsTab(
    toolBusy: Boolean,
    toolResult: String,
    onRunTool: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedToolId by remember { mutableStateOf(CurriculumCatalog.studyTools.first().id) }
    var topic by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val selectedTool = CurriculumCatalog.studyTools.firstOrNull { it.id == selectedToolId } ?: CurriculumCatalog.studyTools.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurriculumCatalog.studyTools.forEach { tool ->
                    FilterChip(
                        selected = selectedToolId == tool.id,
                        onClick = { selectedToolId = tool.id },
                        label = { Text(tool.title.replace("AI ", ""), maxLines = 1) }
                    )
                }
            }
        }
        item {
            GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(selectedTool.title, style = MaterialTheme.typography.titleMedium)
                    Text(selectedTool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text(selectedTool.placeholderTopic) },
                        modifier = Modifier.fillMaxWidth().testTag("study_tool_topic_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Paste notes / text / subjects (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                    Button(
                        onClick = { onRunTool(selectedTool.id, topic, notes) },
                        enabled = !toolBusy && (topic.isNotBlank() || notes.isNotBlank()),
                        modifier = Modifier.fillMaxWidth().testTag("run_study_tool_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(selectedTool.defaultOutputLabel)
                    }
                }
            }
        }
        if (toolBusy) {
            item { LoadingBanner("Generating locally with 0 API calls...") }
        }
        if (toolResult.isNotBlank()) {
            item {
                GlassCard(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                    borderColor = ElectricCyan.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ModelUsedPill("Offline Studio Output")
                            IconButton(
                                onClick = {
                                    GoogleAppsLauncher.shareTextToGoogleApp(context, "${selectedTool.title} — ${topic.ifBlank { "Notes" }}", toolResult)
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share to Google Apps")
                            }
                        }
                        Text(toolResult, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardsTab(
    flashcards: List<FlashcardEntity>,
    onAddFlashcard: (String, String, String, String) -> Unit,
    onGenerateFlashcards: (String, String, String) -> Unit,
    onMarkFlashcard: (Long, Boolean) -> Unit,
    onDeleteFlashcard: (Long) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showExtract by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var showBack by remember { mutableStateOf(false) }

    val safeIndex = if (flashcards.isEmpty()) 0 else cardIndex.coerceIn(0, flashcards.lastIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showExtract = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Extract")
                }
                OutlinedButton(onClick = { showCreate = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Card")
                }
            }
        }

        if (flashcards.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Style,
                    title = "No flashcards yet",
                    message = "Paste definitions or chapter notes to auto-extract active-recall flashcards completely offline."
                )
            }
        } else {
            val active = flashcards[safeIndex]
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                if (showBack) listOf(Color(0xFFECFDF5), Color(0xFFCFFAFE))
                                else listOf(Color(0xFFEEF2FF), Color(0xFFF3E8FF))
                            )
                        )
                        .clickable { showBack = !showBack }
                        .padding(20.dp)
                        .testTag("flashcard_flip_surface")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${safeIndex + 1} / ${flashcards.size} • ${active.subject}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoAccent
                            )
                            Icon(Icons.Default.Flip, contentDescription = "Tap to flip", tint = IndigoAccent)
                        }
                        AnimatedContent(targetState = showBack, label = "card_flip") { back ->
                            Text(
                                text = if (back) active.answer else active.question,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = if (showBack) "ANSWER (tap for question)" else "QUESTION (tap to reveal)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF475569)
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onMarkFlashcard(active.id, false)
                            showBack = false
                            cardIndex = (safeIndex + 1) % flashcards.size
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Review Again") }
                    Button(
                        onClick = {
                            onMarkFlashcard(active.id, true)
                            showBack = false
                            cardIndex = (safeIndex + 1) % flashcards.size
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mastered")
                    }
                }
            }
            items(flashcards, key = { it.id }) { card ->
                GlassCard(
                    onClick = {
                        cardIndex = flashcards.indexOf(card).coerceAtLeast(0)
                        showBack = false
                    },
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.question, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            Text(
                                "${card.topic} • ${if (card.mastered) "Mastered" else "Learning"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (card.mastered) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteFlashcard(card.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete card", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var topic by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("General") }
        var q by remember { mutableStateOf("") }
        var a by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Add Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Answer") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddFlashcard(topic, subject, q, a); showCreate = false }, enabled = q.isNotBlank() && a.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    if (showExtract) {
        var topic by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Science") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExtract = false },
            title = { Text("Offline Flashcard Extractor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste `Term: definition` lines or chapter notes — zero API calls.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / definitions") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onGenerateFlashcards(topic, subject, notes); showExtract = false }, enabled = topic.isNotBlank() || notes.isNotBlank()) { Text("Extract") }
            },
            dismissButton = { TextButton(onClick = { showExtract = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuizTab(
    notebooks: List<NotebookEntity>,
    records: List<QuizRecordEntity>,
    quizState: QuizSessionState?,
    onStartQuiz: (String, String, Long?) -> Unit,
    onSelectAnswer: (Int, Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit
) {
    if (quizState != null && quizState.questions.isNotEmpty()) {
        val idx = quizState.currentIndex.coerceIn(0, quizState.questions.lastIndex)
        val q = quizState.questions[idx]
        val chosen = quizState.selectedAnswers[idx]

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(quizState.title, style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onClose) { Text("Close") }
                }
                LinearProgressIndicator(
                    progress = { (idx + 1).toFloat() / quizState.questions.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(4.dp))
                Text("Question ${idx + 1} of ${quizState.questions.size} • ${quizState.examName}", style = MaterialTheme.typography.labelSmall)
            }
            item {
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(q.question, style = MaterialTheme.typography.titleSmall)
                        q.options.forEachIndexed { oIdx, opt ->
                            val isSelected = chosen == oIdx
                            val isCorrect = quizState.submitted && oIdx == q.correctIndex
                            val isWrongPick = quizState.submitted && isSelected && oIdx != q.correctIndex
                            val borderColor = when {
                                isCorrect -> EmeraldSuccess
                                isWrongPick -> MaterialTheme.colorScheme.error
                                isSelected -> IndigoAccent
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                onClick = { onSelectAnswer(idx, oIdx) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, borderColor),
                                color = when {
                                    isCorrect -> EmeraldSuccess.copy(alpha = 0.12f)
                                    isWrongPick -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                                    isSelected -> IndigoAccent.copy(alpha = 0.1f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = isSelected, onClick = { onSelectAnswer(idx, oIdx) })
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        if (quizState.submitted) {
                            Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onPrev, enabled = idx > 0, modifier = Modifier.weight(1f)) { Text("Previous") }
                    if (idx < quizState.questions.lastIndex) {
                        Button(onClick = onNext, modifier = Modifier.weight(1f)) { Text("Next") }
                    } else if (!quizState.submitted) {
                        Button(onClick = onSubmit, colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet), modifier = Modifier.weight(1f)) { Text("Submit Quiz") }
                    } else {
                        Button(onClick = onClose, modifier = Modifier.weight(1f)) { Text("Finish") }
                    }
                }
            }
        }
        return
    }

    var topic by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("General") }
    var selectedNotebookId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Offline Practice Quiz Builder", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Automatically extracts MCQs from your saved Notebook sources with zero API calls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic (e.g. Optics)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (notebooks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedNotebookId == null,
                                onClick = { selectedNotebookId = null },
                                label = { Text("All Notebooks") }
                            )
                            notebooks.forEach { nb ->
                                FilterChip(
                                    selected = selectedNotebookId == nb.id,
                                    onClick = { selectedNotebookId = nb.id },
                                    label = { Text(nb.title, maxLines = 1) }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onStartQuiz(topic, subject, selectedNotebookId) },
                        modifier = Modifier.fillMaxWidth().testTag("start_quiz_button")
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Start Offline Quiz")
                    }
                }
            }
        }
        if (records.isNotEmpty()) {
            item { Text("Recent Quiz History", style = MaterialTheme.typography.titleSmall) }
            items(records, key = { it.id }) { rec ->
                GlassCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            Text("${rec.subject} • ${rec.examName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "${rec.correctAnswers}/${rec.totalQuestions}",
                            style = MaterialTheme.typography.titleMedium,
                            color = IndigoAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
