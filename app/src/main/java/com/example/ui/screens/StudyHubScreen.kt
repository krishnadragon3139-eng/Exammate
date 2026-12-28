package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.GoogleAppsLauncher
import com.example.data.model.CurriculumCatalog
import com.example.data.model.Flashcard
import com.example.data.model.Notebook
import com.example.data.model.QuizRecord
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FormattedTutorText
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LoadingBanner
import com.example.ui.components.ModelUsedPill
import com.example.ui.viewmodel.QuizSessionState

@Composable
fun StudyHubScreen(
    initialTab: Int,
    notebooks: List<Notebook>,
    flashcards: List<Flashcard>,
    quizzes: List<QuizRecord>,
    toolBusy: Boolean,
    toolResult: String,
    quizBusy: Boolean,
    quizState: QuizSessionState?,
    onRunTool: (String, String, String) -> Unit,
    onAddFlashcard: (String, String, String, String) -> Unit,
    onGenerateFlashcards: (String, String, String) -> Unit,
    onMarkFlashcard: (String, Boolean) -> Unit,
    onDeleteFlashcard: (String) -> Unit,
    onStartQuiz: (String, String, String?) -> Unit,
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Study", style = MaterialTheme.typography.headlineMedium)
            ModelUsedPill("Gemini")
        }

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
                toolBusy = toolBusy,
                onAddFlashcard = onAddFlashcard,
                onGenerateFlashcards = onGenerateFlashcards,
                onMarkFlashcard = onMarkFlashcard,
                onDeleteFlashcard = onDeleteFlashcard
            )
            2 -> QuizTab(
                notebooks = notebooks,
                records = quizzes,
                quizBusy = quizBusy,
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
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CurriculumCatalog.studyTools.forEach { tool ->
                    val selected = selectedToolId == tool.id
                    FilterChip(
                        selected = selected,
                        onClick = { selectedToolId = tool.id },
                        label = { Text(tool.title.replace("AI ", ""), maxLines = 1) },
                        shape = RoundedCornerShape(6.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        }
        item {
            EditorialCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(selectedTool.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            selectedTool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                        label = { Text("Reference notes (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                    Button(
                        onClick = { onRunTool(selectedTool.id, topic, notes) },
                        enabled = !toolBusy && (topic.isNotBlank() || notes.isNotBlank()),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.fillMaxWidth().testTag("run_study_tool_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(selectedTool.defaultOutputLabel)
                    }
                }
            }
        }
        if (toolBusy && toolResult.isBlank()) {
            item { LoadingBanner("Generating...") }
        }
        if (toolResult.isNotBlank()) {
            item {
                EditorialCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ModelUsedPill("Output")
                            IconButton(
                                onClick = {
                                    GoogleAppsLauncher.shareTextToGoogleApp(
                                        context,
                                        "${selectedTool.title} — ${topic.ifBlank { "Notes" }}",
                                        toolResult
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                            }
                        }
                        HairlineDivider()
                        FormattedTutorText(
                            markdown = toolResult,
                            textColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardsTab(
    flashcards: List<Flashcard>,
    toolBusy: Boolean,
    onAddFlashcard: (String, String, String, String) -> Unit,
    onGenerateFlashcards: (String, String, String) -> Unit,
    onMarkFlashcard: (String, Boolean) -> Unit,
    onDeleteFlashcard: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var showExtract by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var showBack by remember { mutableStateOf(false) }

    val safeIndex = if (flashcards.isEmpty()) 0 else cardIndex.coerceIn(0, flashcards.lastIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showExtract = true },
                    enabled = !toolBusy,
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate")
                }
                OutlinedButton(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add card")
                }
            }
        }

        if (toolBusy) {
            item { LoadingBanner("Generating flashcards...") }
        }

        if (flashcards.isEmpty()) {
            item {
                EditorialCard {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Style,
                        title = "No flashcards yet",
                        message = "Generate active-recall cards from any topic or add cards manually."
                    )
                }
            }
        } else {
            val active = flashcards[safeIndex]
            item {
                // Flat typographic index card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (showBack) MaterialTheme.colorScheme.surfaceContainerLow
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 1.dp,
                            color = if (showBack) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp)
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
                                "${safeIndex + 1} / ${flashcards.size} · ${active.subject.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                Icons.Outlined.Flip,
                                contentDescription = "Flip card",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedContent(targetState = showBack, label = "card_flip") { back ->
                            Text(
                                text = if (back) active.answer else active.question,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = if (showBack) "ANSWER · TAP TO FLIP" else "QUESTION · TAP TO REVEAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showBack) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            onMarkFlashcard(active.id, false)
                            showBack = false
                            cardIndex = (safeIndex + 1) % flashcards.size
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Review again") }
                    Button(
                        onClick = {
                            onMarkFlashcard(active.id, true)
                            showBack = false
                            cardIndex = (safeIndex + 1) % flashcards.size
                        },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mastered")
                    }
                }
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        flashcards.forEachIndexed { idx, card ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        cardIndex = idx
                                        showBack = false
                                    }
                                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(card.question, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                    Text(
                                        "${card.topic} · ${if (card.mastered) "Mastered" else "Learning"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (card.mastered) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteFlashcard(card.id) }) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete card",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < flashcards.lastIndex) {
                                HairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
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
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Add flashcard", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Answer") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddFlashcard(topic, subject, q, a); showCreate = false },
                    enabled = q.isNotBlank() && a.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    if (showExtract) {
        var topic by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Physics") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExtract = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Generate flashcards", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a topic or paste notes for Gemini to create flashcards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onGenerateFlashcards(topic, subject, notes); showExtract = false },
                    enabled = topic.isNotBlank() || notes.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                ) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showExtract = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuizTab(
    notebooks: List<Notebook>,
    records: List<QuizRecord>,
    quizBusy: Boolean,
    quizState: QuizSessionState?,
    onStartQuiz: (String, String, String?) -> Unit,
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
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(quizState.title, style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onClose) { Text("Close") }
                    }
                    LinearProgressIndicator(
                        progress = { (idx + 1).toFloat() / quizState.questions.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        "QUESTION ${idx + 1} OF ${quizState.questions.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(q.question, style = MaterialTheme.typography.titleMedium)
                        q.options.forEachIndexed { oIdx, opt ->
                            val isSelected = chosen == oIdx
                            val isCorrect = quizState.submitted && oIdx == q.correctIndex
                            val isWrongPick = quizState.submitted && isSelected && oIdx != q.correctIndex
                            val borderColor = when {
                                isCorrect -> MaterialTheme.colorScheme.tertiary
                                isWrongPick -> MaterialTheme.colorScheme.error
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                onClick = { onSelectAnswer(idx, oIdx) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, borderColor),
                                color = when {
                                    isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                                    isWrongPick -> MaterialTheme.colorScheme.errorContainer
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = isSelected, onClick = { onSelectAnswer(idx, oIdx) })
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        if (quizState.submitted) {
                            HairlineDivider()
                            Text(
                                q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onPrev,
                        enabled = idx > 0,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Previous") }
                    if (idx < quizState.questions.lastIndex) {
                        Button(
                            onClick = onNext,
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Next") }
                    } else if (!quizState.submitted) {
                        Button(
                            onClick = onSubmit,
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Submit") }
                    } else {
                        Button(
                            onClick = onClose,
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Done") }
                    }
                }
            }
        }
        return
    }

    var topic by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("General") }
    var selectedNotebookId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (quizBusy) {
            item { LoadingBanner("Generating quiz...") }
        }
        item {
            EditorialCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Practice quiz", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Generate multiple-choice questions with explanations and save scores to your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic (e.g. Trigonometry)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (notebooks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedNotebookId == null,
                                onClick = { selectedNotebookId = null },
                                label = { Text("Topic only") },
                                shape = RoundedCornerShape(6.dp)
                            )
                            notebooks.forEach { nb ->
                                FilterChip(
                                    selected = selectedNotebookId == nb.id,
                                    onClick = { selectedNotebookId = nb.id },
                                    label = { Text(nb.title, maxLines = 1) },
                                    shape = RoundedCornerShape(6.dp)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onStartQuiz(topic, subject, selectedNotebookId) },
                        enabled = !quizBusy,
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.fillMaxWidth().testTag("start_quiz_button")
                    ) {
                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start quiz")
                    }
                }
            }
        }
        if (records.isNotEmpty()) {
            item {
                Text(
                    "HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                EditorialCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        records.forEachIndexed { idx, rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${rec.subject} · ${rec.examName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${rec.correctAnswers}/${rec.totalQuestions}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (idx < records.lastIndex) {
                                HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
