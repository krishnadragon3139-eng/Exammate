package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.ExamMateAiEngine
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.CurriculumCatalog
import com.example.data.model.Flashcard
import com.example.data.model.GeneratedQuizQuestion
import com.example.data.model.MemoryItem
import com.example.data.model.Notebook
import com.example.data.model.NotebookOutput
import com.example.data.model.NotebookSource
import com.example.data.model.Project
import com.example.data.model.QuizRecord
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.UserProfile
import com.example.data.model.YoutubeStudyItem
import com.example.data.repository.ExamMateRepository
import com.example.media.MediaExportHelper
import com.example.media.StudioMediaProcessor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class QuizSessionState(
    val title: String = "",
    val subject: String = "General",
    val examName: String = "Practice Quiz",
    val questions: List<GeneratedQuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val submitted: Boolean = false
)

data class NotebookChatTurn(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val text: String,
    val modelUsed: String = "",
    val citations: List<String> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ExamMateViewModel(
    private val uid: String,
    private val displayName: String,
    private val repo: ExamMateRepository,
    private val appContext: Application? = null,
    private val ai: ExamMateAiEngine = ExamMateAiEngine()
) : ViewModel() {

    private val tag = "ExamMateViewModel"

    init {
        viewModelScope.launch {
            repo.ensureProfileExists(displayName)
        }
    }

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.e(tag, "Cloud stream error: ${root.message}", root)
            _snackbarMessage.value = root.message ?: "Cloud sync error"
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<UserProfile> = repo.observeProfile(uid)
        .map { it ?: UserProfile(userId = uid, name = displayName.ifBlank { "Scholar" }) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UserProfile(userId = uid, name = displayName.ifBlank { "Scholar" }))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile(userId = uid, name = displayName.ifBlank { "Scholar" }))

    val projects: StateFlow<List<Project>> = repo.observeProjects(uid).safeListState()
    val conversations: StateFlow<List<Conversation>> = repo.observeConversations(uid).safeListState()
    val notebooks: StateFlow<List<Notebook>> = repo.observeNotebooks(uid).safeListState()
    val flashcards: StateFlow<List<Flashcard>> = repo.observeFlashcards(uid).safeListState()
    val quizzes: StateFlow<List<QuizRecord>> = repo.observeQuizzes(uid).safeListState()
    val tasks: StateFlow<List<StudyTask>> = repo.observeTasks(uid).safeListState()
    val memories: StateFlow<List<MemoryItem>> = repo.observeMemories(uid).safeListState()
    val sessions: StateFlow<List<StudySession>> = repo.observeSessions(uid).safeListState()
    val youtubeItems: StateFlow<List<YoutubeStudyItem>> = repo.observeYoutubeItems(uid).safeListState()

    // Active Chat State
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeMessages(uid, id) }
        .safeListState()

    private val _activeChatMode = MutableStateFlow("GENERAL_AI")
    val activeChatMode: StateFlow<String> = _activeChatMode.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _streamingChatText = MutableStateFlow("")
    val streamingChatText: StateFlow<String> = _streamingChatText.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Active Notebook State
    private val _activeNotebookId = MutableStateFlow<String?>(null)
    val activeNotebookId: StateFlow<String?> = _activeNotebookId.asStateFlow()

    val activeSources: StateFlow<List<NotebookSource>> = _activeNotebookId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeSources(uid, id) }
        .safeListState()

    val activeOutputs: StateFlow<List<NotebookOutput>> = _activeNotebookId
        .flatMapLatest { id -> if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeOutputs(uid, id) }
        .safeListState()

    private val _notebookBusy = MutableStateFlow(false)
    val notebookBusy: StateFlow<Boolean> = _notebookBusy.asStateFlow()

    private val _notebookAnswer = MutableStateFlow("")
    val notebookAnswer: StateFlow<String> = _notebookAnswer.asStateFlow()

    private val _notebookCitations = MutableStateFlow<List<String>>(emptyList())
    val notebookCitations: StateFlow<List<String>> = _notebookCitations.asStateFlow()

    // NotebookLM 2.0 enhanced state: checked sources, multi-turn chat, overview, Audio Overview WAV
    private val _selectedSourceIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedSourceIds: StateFlow<Set<String>> = _selectedSourceIds.asStateFlow()

    private var knownSourceIds: Set<String> = emptySet()

    private val _notebookChatTurns = MutableStateFlow<List<NotebookChatTurn>>(emptyList())
    val notebookChatTurns: StateFlow<List<NotebookChatTurn>> = _notebookChatTurns.asStateFlow()

    private val _notebookOverviewSummary = MutableStateFlow("")
    val notebookOverviewSummary: StateFlow<String> = _notebookOverviewSummary.asStateFlow()

    private val _notebookSuggestedQuestions = MutableStateFlow<List<String>>(emptyList())
    val notebookSuggestedQuestions: StateFlow<List<String>> = _notebookSuggestedQuestions.asStateFlow()

    private val _audioOverviewBusy = MutableStateFlow(false)
    val audioOverviewBusy: StateFlow<Boolean> = _audioOverviewBusy.asStateFlow()

    private val _audioOverviewFile = MutableStateFlow<File?>(null)
    val audioOverviewFile: StateFlow<File?> = _audioOverviewFile.asStateFlow()

    private val _pendingStudioVideoTopic = MutableStateFlow<String?>(null)
    val pendingStudioVideoTopic: StateFlow<String?> = _pendingStudioVideoTopic.asStateFlow()

    init {
        viewModelScope.launch {
            activeSources.collect { sources ->
                val incomingIds = sources.map { it.id }.toSet()
                val added = incomingIds - knownSourceIds
                val current = _selectedSourceIds.value
                _selectedSourceIds.value = (current intersect incomingIds) + added
                knownSourceIds = incomingIds

                val nbId = _activeNotebookId.value
                val nb = notebooks.value.firstOrNull { it.id == nbId }
                if (nb != null) {
                    val checked = sources.filter { it.id in _selectedSourceIds.value }.ifEmpty { sources }
                    val (summary, questions) = runCatching {
                        ai.generateNotebookOverview(nb.title, checked, profile.value.defaultModel)
                    }.getOrElse { "" to emptyList() }
                    _notebookOverviewSummary.value = summary
                    _notebookSuggestedQuestions.value = questions
                }
            }
        }
    }

    // Study Tools & Quiz State
    private val _toolBusy = MutableStateFlow(false)
    val toolBusy: StateFlow<Boolean> = _toolBusy.asStateFlow()

    private val _toolResult = MutableStateFlow("")
    val toolResult: StateFlow<String> = _toolResult.asStateFlow()

    private val _quizBusy = MutableStateFlow(false)
    val quizBusy: StateFlow<Boolean> = _quizBusy.asStateFlow()

    private val _quizState = MutableStateFlow<QuizSessionState?>(null)
    val quizState: StateFlow<QuizSessionState?> = _quizState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() { _snackbarMessage.value = null }
    fun showMessage(msg: String) { _snackbarMessage.value = msg }
    fun clearChatError() { _chatError.value = null }

    // --- Profile ---
    fun updateProfile(
        name: String,
        country: String,
        language: String,
        educationLevel: String,
        gradeOrCourse: String,
        learningStyle: String,
        examGoals: List<String>,
        subjects: List<String>,
        defaultModel: String,
        themeMode: String,
        memoryEnabled: Boolean
    ) {
        viewModelScope.launch {
            repo.saveProfile(
                UserProfile(
                    userId = uid,
                    name = name,
                    country = country,
                    language = language,
                    educationLevel = educationLevel,
                    gradeOrCourse = gradeOrCourse,
                    learningStyle = learningStyle,
                    examGoals = examGoals,
                    subjects = subjects,
                    onboardingCompleted = true,
                    defaultModel = defaultModel,
                    themeMode = themeMode,
                    memoryEnabled = memoryEnabled
                )
            ).onSuccess {
                _snackbarMessage.value = "Saved profile on device"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(themeMode = mode))
        }
    }

    fun setDefaultModel(model: String) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(defaultModel = model))
                .onSuccess { _snackbarMessage.value = "Default Gemini model: $model" }
        }
    }

    fun toggleMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.saveProfile(profile.value.copy(memoryEnabled = enabled))
        }
    }

    // --- Gemini AI Streaming Chat ---
    fun setChatMode(modeId: String) { _activeChatMode.value = modeId }

    fun startNewChat() {
        _activeConversationId.value = null
        _streamingChatText.value = ""
        _chatError.value = null
    }

    fun selectConversation(conv: Conversation) {
        _activeConversationId.value = conv.id
        _activeChatMode.value = conv.mode
        _streamingChatText.value = ""
        _chatError.value = null
    }

    fun togglePinConversation(conv: Conversation) {
        viewModelScope.launch { repo.togglePinConversation(conv.id, !conv.pinned) }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == id) _activeConversationId.value = null
            repo.deleteConversation(id)
        }
    }

    fun sendChatMessage(rawPrompt: String, attachedImage: Bitmap? = null) {
        val prompt = rawPrompt.trim()
        if ((prompt.isBlank() && attachedImage == null) || _chatBusy.value) return
        val finalPrompt = prompt.ifBlank { "Explain and solve everything shown in this image step by step." }
        val modeId = _activeChatMode.value
        val curProfile = profile.value
        val historySnapshot = activeMessages.value
        val sourcesSnapshot = activeSources.value
        val memoryContext = if (curProfile.memoryEnabled) {
            buildString {
                appendLine("Student Level: ${curProfile.gradeOrCourse} (${curProfile.country}), Learning Style: ${curProfile.learningStyle}")
                if (curProfile.subjects.isNotEmpty()) appendLine("Subjects: ${curProfile.subjects.joinToString(", ")}")
                memories.value.take(8).forEach { appendLine("- [${it.layer}] ${it.content}") }
            }
        } else ""

        viewModelScope.launch {
            _chatBusy.value = true
            _chatError.value = null
            _streamingChatText.value = ""
            try {
                val convId = _activeConversationId.value ?: run {
                    val created = repo.createConversation(finalPrompt.take(48), modeId).getOrThrow()
                    _activeConversationId.value = created
                    created
                }
                val isFirst = historySnapshot.isEmpty()
                repo.appendMessage(
                    conversationId = convId,
                    role = "user",
                    text = finalPrompt,
                    mode = modeId,
                    modelUsed = "user",
                    newTitle = if (isFirst) finalPrompt.take(48) else null
                ).getOrThrow()

                val reply = ai.streamChatReply(
                    prompt = finalPrompt,
                    modeId = modeId,
                    historyMessages = historySnapshot,
                    memoryContext = memoryContext,
                    sourcesContext = sourcesSnapshot,
                    preferredModel = curProfile.defaultModel,
                    imageBitmap = attachedImage,
                    onChunk = { partial -> _streamingChatText.value = partial }
                )

                repo.appendMessage(
                    conversationId = convId,
                    role = "model",
                    text = reply.text,
                    mode = modeId,
                    modelUsed = reply.modelUsed,
                    citations = reply.citedSourceTitles
                ).getOrThrow()
                _streamingChatText.value = ""
            } catch (e: TimeoutCancellationException) {
                Log.e(tag, "Gemini chat timed out", e)
                _chatError.value = "Gemini request timed out. Please try again."
                _snackbarMessage.value = "Gemini request timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Gemini chat failed", e)
                val msg = e.localizedMessage ?: "Gemini request failed. Check network or App Check."
                _chatError.value = msg
                _snackbarMessage.value = msg
            } finally {
                _chatBusy.value = false
                _streamingChatText.value = ""
            }
        }
    }

    // --- Notebooks + NotebookLM 2.0 ---
    fun selectNotebook(notebookId: String?) {
        if (_activeNotebookId.value != notebookId) {
            knownSourceIds = emptySet()
            _selectedSourceIds.value = emptySet()
            _notebookChatTurns.value = emptyList()
            _notebookOverviewSummary.value = ""
            _notebookSuggestedQuestions.value = emptyList()
            _audioOverviewFile.value = null
        }
        _activeNotebookId.value = notebookId
        _notebookAnswer.value = ""
        _notebookCitations.value = emptyList()
    }

    fun toggleSourceSelected(sourceId: String) {
        val cur = _selectedSourceIds.value
        _selectedSourceIds.value = if (sourceId in cur) cur - sourceId else cur + sourceId
    }

    fun setAllSourcesSelected(selectAll: Boolean) {
        _selectedSourceIds.value = if (selectAll) activeSources.value.map { it.id }.toSet() else emptySet()
    }

    private fun selectedOrAllSources(): List<NotebookSource> {
        val all = activeSources.value
        val checked = _selectedSourceIds.value
        return all.filter { it.id in checked }
    }

    fun createNotebook(title: String, subject: String, level: String, description: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.createNotebook(title, subject, level, description)
                .onSuccess { id ->
                    selectNotebook(id)
                    _snackbarMessage.value = "Notebook created"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create notebook" }
        }
    }

    fun deleteNotebook(id: String) {
        viewModelScope.launch {
            if (_activeNotebookId.value == id) selectNotebook(null)
            repo.deleteNotebook(id)
        }
    }

    fun addSource(notebookId: String, title: String, sourceType: String, content: String, referenceUrl: String?) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repo.addSource(notebookId, title, sourceType, content, referenceUrl)
                .onSuccess { _snackbarMessage.value = "Source added" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save source" }
        }
    }

    fun importUrlSource(notebookId: String, url: String, customTitle: String = "", extraNotes: String = "") {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || _notebookBusy.value) return
        viewModelScope.launch {
            _notebookBusy.value = true
            try {
                val isYt = "youtube.com" in cleanUrl.lowercase() || "youtu.be" in cleanUrl.lowercase()
                val fetched = ai.fetchUrlAsSource(cleanUrl)
                val (autoTitle, autoBody) = fetched.getOrElse {
                    (customTitle.ifBlank { cleanUrl }) to "Reference link: $cleanUrl"
                }
                val finalTitle = customTitle.trim().ifBlank { autoTitle }
                val finalBody = listOf(extraNotes.trim(), autoBody).filter { it.isNotBlank() }.joinToString("\n\n")
                repo.addSource(
                    notebookId = notebookId,
                    title = finalTitle,
                    sourceType = if (isYt) "YOUTUBE" else "URL",
                    content = finalBody,
                    referenceUrl = cleanUrl
                ).onSuccess {
                    _snackbarMessage.value = if (fetched.isSuccess) "Extracted & added $finalTitle" else "Link added to sources"
                }
            } finally {
                _notebookBusy.value = false
            }
        }
    }

    fun deleteSource(notebookId: String, sourceId: String) {
        viewModelScope.launch { repo.deleteSource(notebookId, sourceId) }
    }

    fun askNotebook(question: String, strictSourceOnly: Boolean) {
        val clean = question.trim()
        val sources = selectedOrAllSources()
        if (clean.isBlank() || _notebookBusy.value) return
        if (sources.isEmpty()) {
            _snackbarMessage.value = if (activeSources.value.isEmpty()) "Add at least one source first" else "Check at least one source to ask"
            return
        }
        viewModelScope.launch {
            _notebookBusy.value = true
            _notebookAnswer.value = ""
            _notebookChatTurns.value = _notebookChatTurns.value + NotebookChatTurn(role = "user", text = clean)
            try {
                val res = ai.answerFromSources(
                    question = clean,
                    sources = sources,
                    strictSourceOnly = strictSourceOnly,
                    preferredModel = profile.value.defaultModel,
                    onChunk = { _notebookAnswer.value = it }
                )
                _notebookAnswer.value = ""
                _notebookCitations.value = res.citedSourceTitles
                _notebookChatTurns.value = _notebookChatTurns.value + NotebookChatTurn(
                    role = "model",
                    text = res.text,
                    modelUsed = res.modelUsed,
                    citations = res.citedSourceTitles
                )
            } catch (e: TimeoutCancellationException) {
                _snackbarMessage.value = "Notebook synthesis timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Notebook Q&A failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Notebook Q&A failed"
            } finally {
                _notebookBusy.value = false
                _notebookAnswer.value = ""
            }
        }
    }

    fun saveCustomNoteToNotebook(notebookId: String, title: String, content: String, outputType: String = "NOTES") {
        if (content.isBlank()) return
        viewModelScope.launch {
            repo.saveOutput(
                notebookId = notebookId,
                title = title.ifBlank { "Saved Note" },
                outputType = outputType,
                content = content,
                modelUsed = "Saved to Studio"
            ).onSuccess {
                _snackbarMessage.value = "Saved to Studio notes"
            }
        }
    }

    fun generateNotebookOutput(notebook: Notebook, outputType: String) {
        val sources = selectedOrAllSources()
        if (sources.isEmpty() || _notebookBusy.value) {
            if (sources.isEmpty()) _snackbarMessage.value = "Select or add at least one source first"
            return
        }
        viewModelScope.launch {
            _notebookBusy.value = true
            _notebookAnswer.value = ""
            try {
                val res = ai.generateNotebookArtifact(
                    notebookTitle = notebook.title,
                    outputType = outputType,
                    sources = sources,
                    preferredModel = profile.value.defaultModel,
                    onChunk = { _notebookAnswer.value = it }
                )
                val safeType = if (outputType == "SUMMARY") "NOTES" else outputType
                val label = when (outputType) {
                    "SUMMARY" -> "Briefing Doc"
                    else -> outputType.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                }
                repo.saveOutput(notebook.id, "${notebook.title} — $label", safeType, res.text, res.modelUsed)
                _notebookCitations.value = res.citedSourceTitles
                _snackbarMessage.value = "$label created in Studio"
            } catch (e: TimeoutCancellationException) {
                _snackbarMessage.value = "Generation timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Notebook output failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Notebook generation failed"
            } finally {
                _notebookBusy.value = false
                _notebookAnswer.value = ""
            }
        }
    }

    fun generateAudioOverview(notebook: Notebook) {
        val sources = selectedOrAllSources()
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Select or add at least one source first"
            return
        }
        if (_audioOverviewBusy.value) return
        viewModelScope.launch {
            _audioOverviewBusy.value = true
            try {
                val res = ai.generateAudioOverviewScript(
                    notebookTitle = notebook.title,
                    sources = sources,
                    preferredModel = profile.value.defaultModel
                )
                repo.saveOutput(
                    notebookId = notebook.id,
                    title = "${notebook.title} — Audio Overview",
                    outputType = "AUDIO_OVERVIEW",
                    content = res.text,
                    modelUsed = res.modelUsed
                )
                val ctx = appContext
                if (ctx != null) {
                    val spokenText = res.text
                        .replace(Regex("[#*`_]"), "")
                        .replace(Regex("(Alex|Maya):", RegexOption.IGNORE_CASE), "")
                        .take(3600)
                    val outWav = File(
                        MediaExportHelper.exportsDir(ctx),
                        "audio_overview_${notebook.id.take(8)}_${System.currentTimeMillis()}.wav"
                    )
                    val ok = StudioMediaProcessor.synthesizeNarrationWav(ctx, spokenText, outWav)
                    if (ok) {
                        _audioOverviewFile.value = outWav
                        _snackbarMessage.value = "Audio Overview ready to play!"
                    } else {
                        _snackbarMessage.value = "Audio Overview script saved to Studio"
                    }
                } else {
                    _snackbarMessage.value = "Audio Overview script saved to Studio"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Audio Overview failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Audio Overview failed"
            } finally {
                _audioOverviewBusy.value = false
            }
        }
    }

    fun prepareVideoOverviewTopic(notebook: Notebook) {
        val sources = selectedOrAllSources()
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Select or add at least one source first"
            return
        }
        val combined = sources.take(6).joinToString("\n\n") { "[${it.title}]\n${it.content.take(1200)}" }
        _pendingStudioVideoTopic.value = "Notebook: ${notebook.title}\n$combined"
    }

    fun consumePendingStudioVideoTopic() {
        _pendingStudioVideoTopic.value = null
    }

    fun deleteNotebookOutput(notebookId: String, outputId: String) {
        viewModelScope.launch { repo.deleteOutput(notebookId, outputId) }
    }

    fun buildFlashcardsFromNotebook(notebook: Notebook, count: Int = 6) {
        val sources = selectedOrAllSources()
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Select or add sources first"
            return
        }
        viewModelScope.launch {
            _notebookBusy.value = true
            try {
                val combined = sources.joinToString("\n\n") { "[${it.title}]\n${it.content}" }
                val drafts = ai.generateFlashcards(notebook.title, notebook.subject, combined, count, profile.value.defaultModel)
                drafts.forEach { d ->
                    repo.addFlashcard(notebook.title, notebook.subject, d.question, d.answer, d.difficulty, "Notebook: ${notebook.title}", notebook.id)
                }
                _snackbarMessage.value = "Saved ${drafts.size} flashcards!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Notebook flashcards failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Flashcard generation failed"
            } finally {
                _notebookBusy.value = false
            }
        }
    }

    fun launchQuizFromNotebook(notebook: Notebook, count: Int = 5) {
        val sources = selectedOrAllSources()
        if (sources.isEmpty()) {
            _snackbarMessage.value = "Select or add sources first"
            return
        }
        viewModelScope.launch {
            _quizBusy.value = true
            try {
                val combined = sources.joinToString("\n\n") { "[${it.title}]\n${it.content}" }
                val questions = ai.generateQuiz(notebook.title, notebook.subject, combined, count, profile.value.defaultModel)
                _quizState.value = QuizSessionState(
                    title = "${notebook.title} Quiz",
                    subject = notebook.subject,
                    examName = "NotebookLM Quiz",
                    questions = questions
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Notebook quiz failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Quiz generation failed"
            } finally {
                _quizBusy.value = false
            }
        }
    }

    // --- Study Tools ---
    fun runStudyTool(toolId: String, topic: String, extraText: String) {
        if ((topic.isBlank() && extraText.isBlank()) || _toolBusy.value) return
        val info = CurriculumCatalog.studyTools.firstOrNull { it.id == toolId }
        viewModelScope.launch {
            _toolBusy.value = true
            _toolResult.value = ""
            try {
                val res = ai.runStudyTool(
                    toolTitle = info?.title ?: "Study Tool",
                    toolDescription = info?.description ?: "",
                    topic = topic.ifBlank { "My Notes" },
                    extraNotes = extraText,
                    preferredModel = profile.value.defaultModel,
                    onChunk = { _toolResult.value = it }
                )
                _toolResult.value = res.text
            } catch (e: TimeoutCancellationException) {
                _snackbarMessage.value = "Study tool timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Study tool failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Study tool failed"
            } finally {
                _toolBusy.value = false
            }
        }
    }

    // --- Flashcards ---
    fun addFlashcard(topic: String, subject: String, question: String, answer: String, difficulty: String = "MEDIUM") {
        viewModelScope.launch {
            repo.addFlashcard(topic, subject, question, answer, difficulty, "Manual")
                .onSuccess { _snackbarMessage.value = "Flashcard saved" }
        }
    }

    fun generateFlashcards(topic: String, subject: String, notes: String, count: Int = 6) {
        if (topic.isBlank() && notes.isBlank()) return
        viewModelScope.launch {
            _toolBusy.value = true
            try {
                val drafts = ai.generateFlashcards(topic.ifBlank { subject }, subject, notes, count, profile.value.defaultModel)
                drafts.forEach { d ->
                    repo.addFlashcard(topic.ifBlank { subject }, subject, d.question, d.answer, d.difficulty, "ExamMate AI")
                }
                _snackbarMessage.value = "Added ${drafts.size} flashcards!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Flashcard generation failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Flashcard generation failed"
            } finally {
                _toolBusy.value = false
            }
        }
    }

    fun markFlashcard(id: String, mastered: Boolean) {
        viewModelScope.launch { repo.reviewFlashcard(id, mastered) }
    }

    fun deleteFlashcard(id: String) {
        viewModelScope.launch { repo.deleteFlashcard(id) }
    }

    // --- Quizzes ---
    fun startTopicQuiz(topic: String, subject: String, selectedNotebookId: String?, count: Int = 5) {
        if (_quizBusy.value) return
        val cleanTopic = topic.trim().ifBlank { subject }
        viewModelScope.launch {
            _quizBusy.value = true
            try {
                val notes = if (selectedNotebookId != null && selectedNotebookId == _activeNotebookId.value) {
                    selectedOrAllSources().joinToString("\n\n") { it.content }
                } else ""
                val questions = ai.generateQuiz(cleanTopic, subject, notes, count, profile.value.defaultModel)
                _quizState.value = QuizSessionState(
                    title = "$cleanTopic Quiz",
                    subject = subject,
                    examName = "Practice Quiz",
                    questions = questions
                )
            } catch (e: TimeoutCancellationException) {
                _snackbarMessage.value = "Quiz generation timed out."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Quiz generation failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Quiz generation failed"
            } finally {
                _quizBusy.value = false
            }
        }
    }

    fun selectQuizAnswer(qIdx: Int, oIdx: Int) {
        val cur = _quizState.value ?: return
        if (cur.submitted) return
        _quizState.value = cur.copy(selectedAnswers = cur.selectedAnswers + (qIdx to oIdx))
    }

    fun nextQuizQuestion() {
        val cur = _quizState.value ?: return
        if (cur.currentIndex < cur.questions.lastIndex) _quizState.value = cur.copy(currentIndex = cur.currentIndex + 1)
    }

    fun prevQuizQuestion() {
        val cur = _quizState.value ?: return
        if (cur.currentIndex > 0) _quizState.value = cur.copy(currentIndex = cur.currentIndex - 1)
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
            _snackbarMessage.value = "Score saved: $correct/${cur.questions.size}"
        }
    }

    fun closeQuiz() { _quizState.value = null }

    // --- Projects, Tasks, Memories, Sessions, YouTube ---
    fun addProject(name: String, subject: String, desc: String, instructions: String) {
        viewModelScope.launch { repo.createProject(name, subject, desc, instructions) }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { repo.deleteProject(id) }
    }

    fun addTask(title: String, subject: String, dueMillis: Long, type: String, priority: String, notes: String = "") {
        viewModelScope.launch {
            repo.addTask(title, subject, dueMillis, type, priority, notes)
                .onSuccess { _snackbarMessage.value = "Task saved" }
        }
    }

    fun toggleTask(id: String, completed: Boolean) {
        viewModelScope.launch { repo.toggleTask(id, completed) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { repo.deleteTask(id) }
    }

    fun addMemory(layer: String, content: String) {
        viewModelScope.launch { repo.addMemory(layer, content) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repo.deleteMemory(id) }
    }

    fun logStudySession(subject: String, topic: String, minutes: Long, type: String) {
        viewModelScope.launch {
            repo.logSession(subject, topic, minutes, type)
                .onSuccess { _snackbarMessage.value = "Logged ${minutes}m session" }
        }
    }

    fun addYoutubeItem(title: String, channel: String, url: String, transcript: String, notes: String) {
        viewModelScope.launch { repo.addYoutubeItem(title, channel, url, transcript, notes) }
    }

    fun summarizeYoutubeItem(item: YoutubeStudyItem) {
        val text = item.transcript.ifBlank { item.notes }
        if (text.isBlank()) {
            _snackbarMessage.value = "Paste transcript or notes first"
            return
        }
        viewModelScope.launch {
            try {
                val res = ai.summarizeTranscript(item.title, text, profile.value.defaultModel)
                repo.updateYoutubeSummary(item.id, res.text)
                _snackbarMessage.value = "Summary saved!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "YouTube summary failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Summary failed"
            }
        }
    }

    fun sendYoutubeToNotebook(item: YoutubeStudyItem, notebookId: String) {
        val content = listOf(item.aiSummary, item.transcript, item.notes).filter { it.isNotBlank() }.joinToString("\n\n")
        if (content.isBlank()) return
        viewModelScope.launch {
            repo.addSource(notebookId, item.title, "YOUTUBE", content, item.videoUrl)
                .onSuccess { _snackbarMessage.value = "Added to Notebook!" }
        }
    }

    fun deleteYoutubeItem(id: String) {
        viewModelScope.launch { repo.deleteYoutubeItem(id) }
    }

    companion object {
        fun factory(
            uid: String,
            displayName: String,
            repo: ExamMateRepository,
            appContext: Application? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExamMateViewModel(uid, displayName, repo, appContext) as T
        }
    }
}
