package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.LocalStudyIntelligenceEngine
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.LocalExamMateRepository
import com.example.data.local.MemoryEntity
import com.example.data.local.NotebookEntity
import com.example.data.local.NotebookOutputEntity
import com.example.data.local.NotebookSourceEntity
import com.example.data.local.ProfileEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.YoutubeItemEntity
import com.example.data.model.CurriculumCatalog
import com.example.data.model.GeneratedQuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuizSessionState(
    val title: String = "",
    val subject: String = "General",
    val examName: String = "Offline Practice",
    val questions: List<GeneratedQuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val submitted: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExamMateViewModel(
    private val repo: LocalExamMateRepository
) : ViewModel() {

    // Reactive Room streams (100% private, on-device, zero login)
    val profile: StateFlow<ProfileEntity> = repo.profile
        .map { it ?: ProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileEntity())

    val projects: StateFlow<List<ProjectEntity>> = repo.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<ConversationEntity>> = repo.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notebooks: StateFlow<List<NotebookEntity>> = repo.notebooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSources: StateFlow<List<NotebookSourceEntity>> = repo.allSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val flashcards: StateFlow<List<FlashcardEntity>> = repo.flashcards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizzes: StateFlow<List<QuizRecordEntity>> = repo.quizzes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<StudyTaskEntity>> = repo.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repo.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<StudySessionEntity>> = repo.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val youtubeItems: StateFlow<List<YoutubeItemEntity>> = repo.youtubeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active selections
    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChatMode = MutableStateFlow("GENERAL_AI")
    val activeChatMode: StateFlow<String> = _activeChatMode.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _activeNotebookId = MutableStateFlow<Long?>(null)
    val activeNotebookId: StateFlow<Long?> = _activeNotebookId.asStateFlow()

    val activeSources: StateFlow<List<NotebookSourceEntity>> = _activeNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeSources(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeOutputs: StateFlow<List<NotebookOutputEntity>> = _activeNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeOutputs(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _notebookBusy = MutableStateFlow(false)
    val notebookBusy: StateFlow<Boolean> = _notebookBusy.asStateFlow()

    private val _notebookAnswer = MutableStateFlow("")
    val notebookAnswer: StateFlow<String> = _notebookAnswer.asStateFlow()

    private val _notebookCitations = MutableStateFlow<List<String>>(emptyList())
    val notebookCitations: StateFlow<List<String>> = _notebookCitations.asStateFlow()

    private val _toolBusy = MutableStateFlow(false)
    val toolBusy: StateFlow<Boolean> = _toolBusy.asStateFlow()

    private val _toolResult = MutableStateFlow("")
    val toolResult: StateFlow<String> = _toolResult.asStateFlow()

    private val _quizState = MutableStateFlow<QuizSessionState?>(null)
    val quizState: StateFlow<QuizSessionState?> = _quizState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- Profile & Theme (optional, zero email/login) ---
    fun updateProfile(
        name: String,
        country: String,
        language: String,
        educationLevel: String,
        gradeOrCourse: String,
        learningStyle: String,
        examGoals: List<String>,
        subjects: List<String>,
        themeMode: String,
        memoryEnabled: Boolean
    ) {
        viewModelScope.launch {
            repo.saveProfile(
                ProfileEntity(
                    id = 1,
                    name = name.trim().ifBlank { "Scholar" },
                    country = country,
                    language = language,
                    educationLevel = educationLevel,
                    gradeOrCourse = gradeOrCourse.trim(),
                    learningStyle = learningStyle,
                    examGoalsCsv = examGoals.joinToString(","),
                    subjectsCsv = subjects.joinToString(","),
                    themeMode = themeMode,
                    memoryEnabled = memoryEnabled
                )
            )
            _snackbarMessage.value = "Preferences saved privately on this device"
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(themeMode = mode))
        }
    }

    fun toggleMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(memoryEnabled = enabled))
        }
    }

    // --- Offline Tutor Chat ---
    fun setChatMode(modeId: String) {
        _activeChatMode.value = modeId
    }

    fun startNewChat() {
        _activeConversationId.value = null
    }

    fun selectConversation(conv: ConversationEntity) {
        _activeConversationId.value = conv.id
        _activeChatMode.value = conv.mode
    }

    fun togglePinConversation(conv: ConversationEntity) {
        viewModelScope.launch {
            repo.togglePinConversation(conv.id, !conv.pinned)
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            if (_activeConversationId.value == id) _activeConversationId.value = null
            repo.deleteConversation(id)
        }
    }

    fun sendChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _chatBusy.value) return
        val modeId = _activeChatMode.value
        val subjects = profile.value.subjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val sourcesSnapshot = allSources.value

        viewModelScope.launch {
            _chatBusy.value = true
            try {
                val convId = _activeConversationId.value ?: run {
                    val created = repo.createConversation(
                        title = prompt.take(44),
                        mode = modeId
                    )
                    _activeConversationId.value = created
                    created
                }
                val isFirst = activeMessages.value.isEmpty()
                repo.appendMessage(
                    conversationId = convId,
                    role = "user",
                    text = prompt,
                    mode = modeId,
                    engineBadge = "You",
                    newTitle = if (isFirst) prompt.take(44) else null
                )

                val result = withContext(Dispatchers.IO) {
                    LocalStudyIntelligenceEngine.answerTutorPromptWithPublicFallback(
                        prompt = prompt,
                        modeId = modeId,
                        allSources = sourcesSnapshot,
                        subjects = subjects
                    )
                }

                repo.appendMessage(
                    conversationId = convId,
                    role = "assistant",
                    text = result.answer,
                    mode = modeId,
                    engineBadge = result.engineBadge,
                    citations = result.citations
                )
            } finally {
                _chatBusy.value = false
            }
        }
    }

    // --- Offline NotebookLM Workspace ---
    fun selectNotebook(notebookId: Long?) {
        _activeNotebookId.value = notebookId
        _notebookAnswer.value = ""
        _notebookCitations.value = emptyList()
    }

    fun createNotebook(title: String, subject: String, level: String, description: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repo.createNotebook(title, subject, level, description)
            _activeNotebookId.value = id
            _snackbarMessage.value = "Notebook created locally"
        }
    }

    fun deleteNotebook(id: Long) {
        viewModelScope.launch {
            if (_activeNotebookId.value == id) _activeNotebookId.value = null
            repo.deleteNotebook(id)
            _snackbarMessage.value = "Notebook removed"
        }
    }

    fun addSource(notebookId: Long, title: String, sourceType: String, content: String, referenceUrl: String? = null) {
        if (content.isBlank()) {
            _snackbarMessage.value = "Source content cannot be empty"
            return
        }
        viewModelScope.launch {
            repo.addSource(notebookId, title, sourceType, content, referenceUrl)
            _snackbarMessage.value = "Source indexed offline"
        }
    }

    fun deleteSource(notebookId: Long, sourceId: Long) {
        viewModelScope.launch {
            repo.deleteSource(notebookId, sourceId)
        }
    }

    fun askNotebook(question: String, strictSourceOnly: Boolean) {
        val clean = question.trim()
        if (clean.isBlank() || _notebookBusy.value) return
        val sources = activeSources.value
        viewModelScope.launch {
            _notebookBusy.value = true
            try {
                val res = withContext(Dispatchers.Default) {
                    LocalStudyIntelligenceEngine.answerFromSources(clean, sources, strictSourceOnly)
                }
                _notebookAnswer.value = res.answer
                _notebookCitations.value = res.citations
            } finally {
                _notebookBusy.value = false
            }
        }
    }

    fun generateNotebookOutput(notebook: NotebookEntity, outputType: String) {
        val sources = activeSources.value
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Add at least one source first"
            return
        }
        viewModelScope.launch {
            _notebookBusy.value = true
            try {
                val combined = sources.joinToString("\n\n") { "${it.title}\n${it.content}" }
                val (label, content) = withContext(Dispatchers.Default) {
                    when (outputType) {
                        "SUMMARY" -> "Executive Summary" to LocalStudyIntelligenceEngine.summarizeSources(sources, "${notebook.title} — Summary")
                        "STUDY_GUIDE" -> "Study Guide" to buildStudyGuide(notebook.title, sources)
                        "GLOSSARY" -> "Key Glossary" to formatGlossary(LocalStudyIntelligenceEngine.extractGlossary(combined))
                        "MIND_MAP" -> "Concept Mind Map" to LocalStudyIntelligenceEngine.buildMindMap(notebook.title, combined)
                        "WORKSHEET" -> "Practice Worksheet" to LocalStudyIntelligenceEngine.buildWorksheet(notebook.title, combined)
                        "NOTES" -> "Structured Notes" to LocalStudyIntelligenceEngine.runStudyTool("NOTES", "Structured Notes", notebook.title, combined)
                        else -> "Summary" to LocalStudyIntelligenceEngine.summarizeSources(sources, notebook.title)
                    }
                }
                repo.saveOutput(notebook.id, "${notebook.title} — $label", outputType, content)
                _notebookAnswer.value = content
                _notebookCitations.value = sources.map { it.title }.distinct()
                _snackbarMessage.value = "$label saved offline"
            } finally {
                _notebookBusy.value = false
            }
        }
    }

    fun deleteNotebookOutput(id: Long) {
        viewModelScope.launch {
            repo.deleteOutput(id)
        }
    }

    fun buildFlashcardsFromNotebook(notebook: NotebookEntity, count: Int = 6) {
        val sources = activeSources.value
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Add sources to generate flashcards"
            return
        }
        viewModelScope.launch {
            val combined = sources.joinToString("\n\n") { it.content }
            val drafts = withContext(Dispatchers.Default) {
                LocalStudyIntelligenceEngine.generateFlashcardsFromText(notebook.title, combined, count)
            }
            drafts.forEach { d ->
                repo.addFlashcard(
                    topic = notebook.title,
                    subject = notebook.subject,
                    question = d.question,
                    answer = d.answer,
                    difficulty = d.difficulty,
                    sourceRef = "Notebook: ${notebook.title}"
                )
            }
            _snackbarMessage.value = "Saved ${drafts.size} flashcards to Study Hub!"
        }
    }

    fun launchQuizFromNotebook(notebook: NotebookEntity, count: Int = 5) {
        val sources = activeSources.value
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Add sources to build a quiz"
            return
        }
        viewModelScope.launch {
            val combined = sources.joinToString("\n\n") { it.content }
            val questions = withContext(Dispatchers.Default) {
                LocalStudyIntelligenceEngine.generateQuizFromText(notebook.title, combined, count)
            }
            _quizState.value = QuizSessionState(
                title = "${notebook.title} Check",
                subject = notebook.subject,
                examName = "Offline Notebook Quiz",
                questions = questions
            )
            _snackbarMessage.value = "Quiz ready — open Study → Quiz!"
        }
    }

    private fun buildStudyGuide(title: String, sources: List<NotebookSourceEntity>): String {
        val combined = sources.joinToString("\n\n") { it.content }
        val summary = LocalStudyIntelligenceEngine.summarizeText(combined, true, 6)
        val glossary = LocalStudyIntelligenceEngine.extractGlossary(combined).take(6)
        return buildString {
            appendLine("# Exam-Ready Study Guide: $title")
            appendLine("*(Synthesized strictly offline • 0 API Calls)*")
            appendLine()
            appendLine("## 1. Core Takeaways")
            appendLine(summary)
            appendLine()
            if (glossary.isNotEmpty()) {
                appendLine("## 2. High-Yield Terms")
                glossary.forEach { (term, def) -> appendLine("• **$term**: $def") }
                appendLine()
            }
            appendLine("## 3. Self-Check Revision Checklist")
            appendLine("☐ Recall the main definitions without looking at sources.")
            appendLine("☐ Explain one cause-effect link in your own words.")
            appendLine("☐ Solve 3 practice prompts or generate a Quiz from this notebook.")
        }
    }

    private fun formatGlossary(items: List<Pair<String, String>>): String =
        if (items.isEmpty()) "No explicit term definitions detected yet. Add notes containing `Term: definition` or `Term is ...` lines."
        else items.joinToString("\n\n") { (term, def) -> "• **$term**: $def" }

    // --- Study Tools ---
    fun runStudyTool(toolId: String, topic: String, extraText: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank() && extraText.isBlank()) {
            _snackbarMessage.value = "Enter a topic or paste study text"
            return
        }
        val toolInfo = CurriculumCatalog.studyTools.firstOrNull { it.id == toolId }
        val toolTitle = toolInfo?.title ?: "Study Tool"
        viewModelScope.launch {
            _toolBusy.value = true
            try {
                val output = withContext(Dispatchers.Default) {
                    LocalStudyIntelligenceEngine.runStudyTool(toolId, toolTitle, cleanTopic.ifBlank { "My Notes" }, extraText)
                }
                _toolResult.value = output
            } finally {
                _toolBusy.value = false
            }
        }
    }

    fun clearToolResult() {
        _toolResult.value = ""
    }

    // --- Flashcards ---
    fun addFlashcard(topic: String, subject: String, question: String, answer: String, difficulty: String = "MEDIUM") {
        if (question.isBlank() || answer.isBlank()) return
        viewModelScope.launch {
            repo.addFlashcard(topic, subject, question, answer, difficulty, "Manual")
            _snackbarMessage.value = "Flashcard saved"
        }
    }

    fun generateFlashcards(topic: String, subject: String, sourceNotes: String, count: Int = 6) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank() && sourceNotes.isBlank()) {
            _snackbarMessage.value = "Enter a topic or paste notes"
            return
        }
        viewModelScope.launch {
            val drafts = withContext(Dispatchers.Default) {
                LocalStudyIntelligenceEngine.generateFlashcardsFromText(cleanTopic.ifBlank { subject }, sourceNotes, count)
            }
            drafts.forEach { d ->
                repo.addFlashcard(
                    topic = cleanTopic.ifBlank { subject },
                    subject = subject,
                    question = d.question,
                    answer = d.answer,
                    difficulty = d.difficulty,
                    sourceRef = "Offline Extractor"
                )
            }
            _snackbarMessage.value = "Added ${drafts.size} offline flashcards"
        }
    }

    fun markFlashcard(id: Long, mastered: Boolean) {
        viewModelScope.launch {
            repo.reviewFlashcard(id, mastered)
        }
    }

    fun deleteFlashcard(id: Long) {
        viewModelScope.launch {
            repo.deleteFlashcard(id)
        }
    }

    // --- Offline Quiz ---
    fun startTopicQuiz(topic: String, subject: String, selectedNotebookId: Long?, count: Int = 5) {
        val notebookSources = if (selectedNotebookId != null) {
            allSources.value.filter { it.notebookId == selectedNotebookId }
        } else {
            allSources.value
        }
        val combinedText = notebookSources.joinToString("\n\n") { it.content }
        val cleanTopic = topic.trim().ifBlank { subject }
        viewModelScope.launch {
            val questions = withContext(Dispatchers.Default) {
                LocalStudyIntelligenceEngine.generateQuizFromText(cleanTopic, combinedText, count)
            }
            _quizState.value = QuizSessionState(
                title = "$cleanTopic Practice",
                subject = subject,
                examName = if (notebookSources.isNotEmpty()) "Offline Notebook Quiz" else "Offline Self-Check",
                questions = questions
            )
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        val cur = _quizState.value ?: return
        if (cur.submitted) return
        _quizState.value = cur.copy(selectedAnswers = cur.selectedAnswers + (questionIndex to optionIndex))
    }

    fun nextQuizQuestion() {
        val cur = _quizState.value ?: return
        if (cur.currentIndex < cur.questions.lastIndex) {
            _quizState.value = cur.copy(currentIndex = cur.currentIndex + 1)
        }
    }

    fun prevQuizQuestion() {
        val cur = _quizState.value ?: return
        if (cur.currentIndex > 0) {
            _quizState.value = cur.copy(currentIndex = cur.currentIndex - 1)
        }
    }

    fun submitQuiz() {
        val cur = _quizState.value ?: return
        val correct = cur.questions.mapIndexed { idx, q ->
            if (cur.selectedAnswers[idx] == q.correctIndex) 1 else 0
        }.sum().toLong()
        _quizState.value = cur.copy(submitted = true)
        viewModelScope.launch {
            repo.recordQuiz(cur.title, cur.subject, cur.examName, cur.questions.size.toLong(), correct)
            repo.logSession(cur.subject, cur.title, 10L, "QUIZ")
            _snackbarMessage.value = "Score saved locally: $correct/${cur.questions.size}"
        }
    }

    fun closeQuiz() {
        _quizState.value = null
    }

    // --- Projects, Tasks, Memories, Sessions, YouTube ---
    fun addProject(name: String, subject: String, description: String, instructions: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createProject(name, subject, description, instructions)
            _snackbarMessage.value = "Project created"
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch { repo.deleteProject(id) }
    }

    fun addTask(title: String, subject: String, dueMillis: Long, type: String, priority: String, notes: String = "") {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.addTask(title, subject, dueMillis, type, priority, notes)
            _snackbarMessage.value = "Task added locally"
        }
    }

    fun toggleTask(id: Long, completed: Boolean) {
        viewModelScope.launch { repo.toggleTask(id, completed) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repo.deleteTask(id) }
    }

    fun addMemory(layer: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repo.addMemory(layer, content)
            _snackbarMessage.value = "Memory saved offline"
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repo.deleteMemory(id) }
    }

    fun logStudySession(subject: String, topic: String, minutes: Long, type: String) {
        viewModelScope.launch {
            repo.logSession(subject, topic, minutes, type)
            _snackbarMessage.value = "Logged ${minutes}m study session"
        }
    }

    fun addYoutubeItem(title: String, channel: String, url: String, transcript: String, notes: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.addYoutubeItem(title, channel, url, transcript, notes)
            _snackbarMessage.value = "Saved YouTube lesson locally"
        }
    }

    fun summarizeYoutubeItem(item: YoutubeItemEntity) {
        val text = item.transcript.ifBlank { item.notes }
        if (text.isBlank()) {
            _snackbarMessage.value = "Paste transcript or notes first"
            return
        }
        viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                LocalStudyIntelligenceEngine.summarizeText(text, bulletMode = true, maxSentences = 6)
            }
            repo.updateYoutubeSummary(item.id, summary)
            _snackbarMessage.value = "Offline transcript summary saved!"
        }
    }

    fun sendYoutubeToNotebook(item: YoutubeItemEntity, notebookId: Long) {
        val content = listOf(item.summary, item.transcript, item.notes).filter { it.isNotBlank() }.joinToString("\n\n")
        if (content.isBlank()) {
            _snackbarMessage.value = "No transcript or notes to import"
            return
        }
        viewModelScope.launch {
            repo.addSource(notebookId, item.title, "YOUTUBE", content, item.videoUrl)
            _snackbarMessage.value = "Added to Notebook!"
        }
    }

    fun deleteYoutubeItem(id: Long) {
        viewModelScope.launch { repo.deleteYoutubeItem(id) }
    }

    companion object {
        fun factory(repo: LocalExamMateRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ExamMateViewModel(repo) as T
            }
    }
}
