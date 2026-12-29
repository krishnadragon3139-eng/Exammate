package com.example.data.repository

import android.content.Context
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.ExamMateDao
import com.example.data.local.ExamMateDatabase
import com.example.data.local.FlashcardEntity
import com.example.data.local.MemoryItemEntity
import com.example.data.local.NotebookEntity
import com.example.data.local.NotebookOutputEntity
import com.example.data.local.NotebookSourceEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.YoutubeStudyItemEntity
import com.example.data.local.encodeStringList
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Flashcard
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * On-device Room repository for ExamMate so the app opens straight into the full workspace
 * with live online AI & Reference Explainer — zero login or SHA-1 fingerprint required.
 */
class ExamMateRepository(
    private val dao: ExamMateDao,
    private val defaultUserId: String = LOCAL_USER_ID
) {
    companion object {
        const val LOCAL_USER_ID = "local_student"
    }

    constructor(context: Context) : this(
        ExamMateDatabase.getInstance(context.applicationContext).dao()
    )

    private fun newId(): String = UUID.randomUUID().toString()

    // --- Profile ---
    fun observeProfile(uid: String): Flow<UserProfile?> =
        dao.observeProfile(uid).map { it?.toModel() }

    suspend fun saveProfile(profile: UserProfile): Result<Unit> = runSafe {
        val uid = profile.userId.ifBlank { defaultUserId }
        val existing = dao.getProfile(uid)
        val now = System.currentTimeMillis()
        val safeModel = if (profile.defaultModel in listOf("AUTO", "HYDROGEN", "FLASH_LITE")) profile.defaultModel else "AUTO"
        val safeTheme = if (profile.themeMode in listOf("DARK", "LIGHT", "SYSTEM")) profile.themeMode else "LIGHT"
        dao.upsertProfile(
            UserProfileEntity(
                userId = uid,
                name = profile.name.trim().ifBlank { "Scholar" }.take(120),
                country = profile.country.trim().ifBlank { "India" }.take(80),
                language = profile.language.trim().ifBlank { "English" }.take(60),
                educationLevel = profile.educationLevel.trim().ifBlank { "High School" }.take(80),
                gradeOrCourse = profile.gradeOrCourse.trim().ifBlank { "Class 12" }.take(100),
                learningStyle = profile.learningStyle.trim().ifBlank { "Step-by-Step Explanations" }.take(80),
                examGoalsJson = encodeStringList(profile.examGoals.take(10)),
                subjectsJson = encodeStringList(profile.subjects.take(15)),
                onboardingCompleted = true,
                defaultModel = safeModel,
                themeMode = safeTheme,
                memoryEnabled = profile.memoryEnabled,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun ensureProfileExists(defaultName: String): Result<Unit> = runSafe {
        val existing = dao.getProfile(defaultUserId)
        if (existing == null) {
            val now = System.currentTimeMillis()
            dao.upsertProfile(
                UserProfileEntity(
                    userId = defaultUserId,
                    name = defaultName.trim().ifBlank { "Scholar" }.take(120),
                    country = "India",
                    language = "English",
                    educationLevel = "High School",
                    gradeOrCourse = "Class 12",
                    learningStyle = "Step-by-Step Explanations",
                    examGoalsJson = encodeStringList(emptyList()),
                    subjectsJson = encodeStringList(listOf("Mathematics", "Physics", "Chemistry")),
                    onboardingCompleted = true,
                    defaultModel = "AUTO",
                    themeMode = "LIGHT",
                    memoryEnabled = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
        }
    }

    // --- Projects ---
    fun observeProjects(uid: String): Flow<List<Project>> =
        dao.observeProjects(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun createProject(name: String, subject: String, description: String, instructions: String): Result<String> = runSafe {
        val id = newId()
        val now = System.currentTimeMillis()
        dao.insertProject(
            ProjectEntity(
                id = id,
                userId = defaultUserId,
                name = name.trim().take(120),
                description = description.trim().take(1000),
                subject = subject.trim().ifBlank { "General" }.take(80),
                instructions = instructions.trim().take(2000),
                archived = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    suspend fun deleteProject(id: String): Result<Unit> = runSafe {
        dao.deleteProject(id)
    }

    // --- Conversations & Messages ---
    fun observeConversations(uid: String): Flow<List<Conversation>> =
        dao.observeConversations(uid).map { rows -> rows.map { it.toModel() } }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(uid, conversationId).map { rows -> rows.map { it.toModel() } }

    suspend fun createConversation(title: String, mode: String, notebookId: String? = null): Result<String> = runSafe {
        val id = newId()
        val now = System.currentTimeMillis()
        dao.insertConversation(
            ConversationEntity(
                id = id,
                userId = defaultUserId,
                title = title.trim().ifBlank { "Study Session" }.take(160),
                mode = mode.take(60),
                projectId = null,
                notebookId = notebookId?.takeIf { it.isNotBlank() },
                pinned = false,
                archived = false,
                modelUsed = "gemini-4-hydrogen",
                lastMessagePreview = "",
                messageCount = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        mode: String,
        modelUsed: String,
        citations: List<String> = emptyList(),
        newTitle: String? = null
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val safeRole = if (role == "user") "user" else "model"
        dao.insertMessage(
            ChatMessageEntity(
                id = newId(),
                userId = defaultUserId,
                conversationId = conversationId,
                role = safeRole,
                text = text.take(60000),
                mode = mode.take(60),
                modelUsed = modelUsed.take(80),
                citedSourceTitlesJson = encodeStringList(citations.take(10)),
                createdAtMillis = now
            )
        )
        val preview = text.replace('\n', ' ').trim().take(240)
        if (!newTitle.isNullOrBlank()) {
            dao.touchConversationWithTitle(conversationId, newTitle.trim().take(160), preview, modelUsed.take(80), now)
        } else {
            dao.touchConversation(conversationId, preview, modelUsed.take(80), now)
        }
    }

    suspend fun togglePinConversation(id: String, pinned: Boolean): Result<Unit> = runSafe {
        dao.setConversationPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteConversation(id: String): Result<Unit> = runSafe {
        dao.deleteMessagesForConversation(id)
        dao.deleteConversation(id)
    }

    // --- Notebooks, Sources & Outputs ---
    fun observeNotebooks(uid: String): Flow<List<Notebook>> =
        dao.observeNotebooks(uid).map { rows -> rows.map { it.toModel() } }

    fun observeSources(uid: String, notebookId: String): Flow<List<NotebookSource>> =
        dao.observeSources(uid, notebookId).map { rows -> rows.map { it.toModel() } }

    fun observeOutputs(uid: String, notebookId: String): Flow<List<NotebookOutput>> =
        dao.observeOutputs(uid, notebookId).map { rows -> rows.map { it.toModel() } }

    suspend fun createNotebook(title: String, subject: String, level: String, description: String): Result<String> = runSafe {
        val id = newId()
        val now = System.currentTimeMillis()
        dao.insertNotebook(
            NotebookEntity(
                id = id,
                userId = defaultUserId,
                title = title.trim().take(140),
                description = description.trim().take(1000),
                subject = subject.trim().ifBlank { "General" }.take(80),
                academicLevel = level.trim().ifBlank { "High School" }.take(80),
                instructions = "",
                projectId = null,
                sourceCount = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    suspend fun deleteNotebook(id: String): Result<Unit> = runSafe {
        dao.deleteSourcesForNotebook(id)
        dao.deleteOutputsForNotebook(id)
        dao.deleteNotebook(id)
    }

    suspend fun addSource(
        notebookId: String,
        title: String,
        sourceType: String,
        content: String,
        referenceUrl: String?
    ): Result<String> = runSafe {
        val id = newId()
        val now = System.currentTimeMillis()
        val safeType = if (sourceType in listOf("TEXT", "MARKDOWN", "URL", "YOUTUBE", "FILE")) sourceType else "TEXT"
        val clean = content.trim().take(120000)
        val words = clean.split(Regex("\\s+")).count { it.isNotBlank() }.toLong().coerceAtMost(200000L)
        dao.insertSource(
            NotebookSourceEntity(
                id = id,
                userId = defaultUserId,
                notebookId = notebookId,
                title = title.trim().ifBlank { "Untitled Source" }.take(180),
                sourceType = safeType,
                content = clean,
                referenceUrl = referenceUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                status = "READY",
                wordCount = words,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        val total = dao.countSources(notebookId)
        dao.updateNotebookSourceCount(notebookId, total, now)
        id
    }

    suspend fun deleteSource(notebookId: String, sourceId: String): Result<Unit> = runSafe {
        dao.deleteSource(notebookId, sourceId)
        val total = dao.countSources(notebookId)
        dao.updateNotebookSourceCount(notebookId, total, System.currentTimeMillis())
    }

    suspend fun saveOutput(notebookId: String, title: String, outputType: String, content: String, modelUsed: String): Result<Unit> = runSafe {
        val allowed = listOf("STUDY_GUIDE", "NOTES", "FLASHCARDS", "QUIZ", "GLOSSARY", "MIND_MAP", "WORKSHEET")
        val safeType = if (outputType in allowed) outputType else "NOTES"
        dao.insertOutput(
            NotebookOutputEntity(
                id = newId(),
                userId = defaultUserId,
                notebookId = notebookId,
                title = title.trim().take(180),
                outputType = safeType,
                content = content.trim().take(80000),
                modelUsed = modelUsed.take(80),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteOutput(notebookId: String, outputId: String): Result<Unit> = runSafe {
        dao.deleteOutput(notebookId, outputId)
    }

    // --- Flashcards ---
    fun observeFlashcards(uid: String): Flow<List<Flashcard>> =
        dao.observeFlashcards(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun addFlashcard(
        topic: String,
        subject: String,
        question: String,
        answer: String,
        difficulty: String,
        sourceRef: String?,
        notebookId: String? = null
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val safeDiff = if (difficulty in listOf("EASY", "MEDIUM", "HARD")) difficulty else "MEDIUM"
        dao.insertFlashcard(
            FlashcardEntity(
                id = newId(),
                userId = defaultUserId,
                topic = topic.trim().ifBlank { "General" }.take(120),
                subject = subject.trim().ifBlank { "General" }.take(80),
                question = question.trim().take(1200),
                answer = answer.trim().take(3000),
                difficulty = safeDiff,
                sourceRef = sourceRef?.take(200),
                notebookId = notebookId?.take(128),
                mastered = false,
                reviewCount = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun reviewFlashcard(id: String, mastered: Boolean): Result<Unit> = runSafe {
        dao.reviewFlashcard(id, mastered, System.currentTimeMillis())
    }

    suspend fun deleteFlashcard(id: String): Result<Unit> = runSafe {
        dao.deleteFlashcard(id)
    }

    // --- Quizzes ---
    fun observeQuizzes(uid: String): Flow<List<QuizRecord>> =
        dao.observeQuizzes(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun recordQuiz(title: String, subject: String, examName: String, total: Long, correct: Long): Result<Unit> = runSafe {
        val safeTotal = total.coerceIn(1L, 200L)
        val safeCorrect = correct.coerceIn(0L, safeTotal)
        dao.insertQuiz(
            QuizRecordEntity(
                id = newId(),
                userId = defaultUserId,
                title = title.trim().ifBlank { "Practice Quiz" }.take(160),
                subject = subject.trim().ifBlank { "General" }.take(80),
                examName = examName.trim().ifBlank { "Gemini Practice" }.take(100),
                totalQuestions = safeTotal,
                correctAnswers = safeCorrect,
                aiGenerated = true,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    // --- Tasks ---
    fun observeTasks(uid: String): Flow<List<StudyTask>> =
        dao.observeTasks(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun addTask(title: String, subject: String, dueMillis: Long, type: String, priority: String, notes: String): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val safeType = if (type in listOf("STUDY", "ASSIGNMENT", "EXAM", "REVISION")) type else "STUDY"
        val safePriority = if (priority in listOf("LOW", "MEDIUM", "HIGH")) priority else "MEDIUM"
        dao.insertTask(
            StudyTaskEntity(
                id = newId(),
                userId = defaultUserId,
                title = title.trim().take(180),
                subject = subject.trim().ifBlank { "General" }.take(80),
                dueDateMillis = dueMillis.coerceAtLeast(0L),
                taskType = safeType,
                priority = safePriority,
                completed = false,
                notes = notes.trim().take(2000),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun toggleTask(id: String, completed: Boolean): Result<Unit> = runSafe {
        dao.toggleTask(id, completed, System.currentTimeMillis())
    }

    suspend fun deleteTask(id: String): Result<Unit> = runSafe {
        dao.deleteTask(id)
    }

    // --- Memories ---
    fun observeMemories(uid: String): Flow<List<MemoryItem>> =
        dao.observeMemories(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun addMemory(layer: String, content: String, provenance: String = "Added by student"): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val safeLayer = if (layer in listOf("PROFILE", "PROJECT", "NOTEBOOK", "CONVERSATION", "PROGRESS")) layer else "PROFILE"
        dao.insertMemory(
            MemoryItemEntity(
                id = newId(),
                userId = defaultUserId,
                layer = safeLayer,
                content = content.trim().take(2000),
                provenance = provenance.take(240),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun deleteMemory(id: String): Result<Unit> = runSafe {
        dao.deleteMemory(id)
    }

    // --- Study Sessions ---
    fun observeSessions(uid: String): Flow<List<StudySession>> =
        dao.observeSessions(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun logSession(subject: String, topic: String, minutes: Long, type: String): Result<Unit> = runSafe {
        dao.insertSession(
            StudySessionEntity(
                id = newId(),
                userId = defaultUserId,
                subject = subject.trim().ifBlank { "General" }.take(80),
                topic = topic.trim().ifBlank { "Study Sprint" }.take(160),
                durationMinutes = minutes.coerceIn(1L, 720L),
                sessionType = type.trim().ifBlank { "STUDY" }.take(60),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    // --- YouTube Items ---
    fun observeYoutubeItems(uid: String): Flow<List<YoutubeStudyItem>> =
        dao.observeYoutubeItems(uid).map { rows -> rows.map { it.toModel() } }

    suspend fun addYoutubeItem(title: String, channel: String, url: String, transcript: String, notes: String): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.insertYoutubeItem(
            YoutubeStudyItemEntity(
                id = newId(),
                userId = defaultUserId,
                title = title.trim().take(200),
                channel = channel.trim().ifBlank { "YouTube" }.take(120),
                videoUrl = url.trim().ifBlank { "https://www.youtube.com" }.take(1000),
                transcript = transcript.trim().take(100000),
                aiSummary = "",
                notes = notes.trim().take(10000),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateYoutubeSummary(id: String, summary: String): Result<Unit> = runSafe {
        dao.updateYoutubeSummary(id, summary.take(40000), System.currentTimeMillis())
    }

    suspend fun deleteYoutubeItem(id: String): Result<Unit> = runSafe {
        dao.deleteYoutubeItem(id)
    }

    private suspend inline fun <T> runSafe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
