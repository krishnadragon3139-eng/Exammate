package com.example.data.local

import kotlinx.coroutines.flow.Flow

class LocalExamMateRepository(private val dao: ExamMateDao) {

    val profile: Flow<ProfileEntity?> = dao.observeProfile()
    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val notebooks: Flow<List<NotebookEntity>> = dao.observeNotebooks()
    val allSources: Flow<List<NotebookSourceEntity>> = dao.observeAllSources()
    val flashcards: Flow<List<FlashcardEntity>> = dao.observeFlashcards()
    val quizzes: Flow<List<QuizRecordEntity>> = dao.observeQuizzes()
    val tasks: Flow<List<StudyTaskEntity>> = dao.observeTasks()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val sessions: Flow<List<StudySessionEntity>> = dao.observeSessions()
    val youtubeItems: Flow<List<YoutubeItemEntity>> = dao.observeYoutubeItems()

    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(conversationId)

    fun observeSources(notebookId: Long): Flow<List<NotebookSourceEntity>> =
        dao.observeNotebookSources(notebookId)

    fun observeOutputs(notebookId: Long): Flow<List<NotebookOutputEntity>> =
        dao.observeNotebookOutputs(notebookId)

    suspend fun saveProfile(profile: ProfileEntity) =
        dao.upsertProfile(profile.copy(id = 1, updatedAt = System.currentTimeMillis()))

    suspend fun createProject(name: String, subject: String, description: String, instructions: String): Long =
        dao.insertProject(
            ProjectEntity(
                name = name.trim(),
                subject = subject.trim().ifBlank { "General" },
                description = description.trim(),
                instructions = instructions.trim()
            )
        )

    suspend fun deleteProject(id: Long) = dao.deleteProject(id)

    suspend fun createConversation(title: String, mode: String, notebookId: Long? = null): Long =
        dao.insertConversation(ConversationEntity(title = title.trim().ifBlank { "Study Session" }, mode = mode, notebookId = notebookId))

    suspend fun appendMessage(
        conversationId: Long,
        role: String,
        text: String,
        mode: String,
        engineBadge: String,
        citations: List<String> = emptyList(),
        newTitle: String? = null
    ) {
        dao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                role = role,
                text = text,
                mode = mode,
                engineBadge = engineBadge,
                citationsCsv = citations.joinToString(",")
            )
        )
        val preview = text.replace('\n', ' ').trim().take(120)
        if (!newTitle.isNullOrBlank()) {
            dao.bumpConversationWithTitle(conversationId, newTitle.trim().take(60), preview)
        } else {
            dao.bumpConversation(conversationId, preview)
        }
    }

    suspend fun togglePinConversation(id: Long, pinned: Boolean) = dao.setConversationPinned(id, pinned)

    suspend fun deleteConversation(id: Long) {
        dao.deleteMessagesForConversation(id)
        dao.deleteConversation(id)
    }

    suspend fun createNotebook(title: String, subject: String, level: String, description: String): Long =
        dao.insertNotebook(
            NotebookEntity(
                title = title.trim(),
                subject = subject.trim().ifBlank { "General" },
                academicLevel = level.trim().ifBlank { "High School" },
                description = description.trim()
            )
        )

    suspend fun deleteNotebook(id: Long) {
        dao.deleteSourcesForNotebook(id)
        dao.deleteOutputsForNotebook(id)
        dao.deleteNotebook(id)
    }

    suspend fun addSource(
        notebookId: Long,
        title: String,
        sourceType: String,
        content: String,
        referenceUrl: String? = null
    ): Long {
        val clean = content.trim()
        val words = clean.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        val id = dao.insertSource(
            NotebookSourceEntity(
                notebookId = notebookId,
                title = title.trim().ifBlank { "Untitled Source" },
                sourceType = sourceType,
                content = clean,
                referenceUrl = referenceUrl?.trim()?.takeIf { it.isNotBlank() },
                wordCount = words
            )
        )
        dao.syncNotebookSourceCount(notebookId)
        return id
    }

    suspend fun deleteSource(notebookId: Long, sourceId: Long) {
        dao.deleteSource(sourceId)
        dao.syncNotebookSourceCount(notebookId)
    }

    suspend fun saveOutput(notebookId: Long, title: String, outputType: String, content: String) =
        dao.insertOutput(
            NotebookOutputEntity(
                notebookId = notebookId,
                title = title.trim(),
                outputType = outputType,
                content = content.trim()
            )
        )

    suspend fun deleteOutput(id: Long) = dao.deleteOutput(id)

    suspend fun addFlashcard(topic: String, subject: String, question: String, answer: String, difficulty: String, sourceRef: String) =
        dao.insertFlashcard(
            FlashcardEntity(
                topic = topic.trim().ifBlank { "General" },
                subject = subject.trim().ifBlank { "General" },
                question = question.trim(),
                answer = answer.trim(),
                difficulty = difficulty,
                sourceRef = sourceRef
            )
        )

    suspend fun reviewFlashcard(id: Long, mastered: Boolean) = dao.markFlashcard(id, mastered)
    suspend fun deleteFlashcard(id: Long) = dao.deleteFlashcard(id)

    suspend fun recordQuiz(title: String, subject: String, examName: String, total: Long, correct: Long) =
        dao.insertQuizRecord(
            QuizRecordEntity(
                title = title,
                subject = subject,
                examName = examName,
                totalQuestions = total,
                correctAnswers = correct
            )
        )

    suspend fun addTask(title: String, subject: String, dueMillis: Long, type: String, priority: String, notes: String = "") =
        dao.insertTask(
            StudyTaskEntity(
                title = title.trim(),
                subject = subject.trim().ifBlank { "General" },
                dueDateMillis = dueMillis,
                taskType = type,
                priority = priority,
                notes = notes.trim()
            )
        )

    suspend fun toggleTask(id: Long, completed: Boolean) = dao.setTaskCompleted(id, completed)
    suspend fun deleteTask(id: Long) = dao.deleteTask(id)

    suspend fun addMemory(layer: String, content: String, provenance: String = "Added by student") =
        dao.insertMemory(MemoryEntity(layer = layer, content = content.trim(), provenance = provenance))

    suspend fun deleteMemory(id: Long) = dao.deleteMemory(id)

    suspend fun logSession(subject: String, topic: String, minutes: Long, type: String) =
        dao.insertSession(
            StudySessionEntity(
                subject = subject.trim().ifBlank { "General" },
                topic = topic.trim().ifBlank { "Study Sprint" },
                durationMinutes = minutes.coerceIn(1L, 720L),
                sessionType = type
            )
        )

    suspend fun addYoutubeItem(title: String, channel: String, url: String, transcript: String, notes: String) =
        dao.insertYoutubeItem(
            YoutubeItemEntity(
                title = title.trim(),
                channel = channel.trim().ifBlank { "YouTube" },
                videoUrl = url.trim(),
                transcript = transcript.trim(),
                notes = notes.trim()
            )
        )

    suspend fun updateYoutubeSummary(id: Long, summary: String) = dao.updateYoutubeSummary(id, summary)
    suspend fun deleteYoutubeItem(id: Long) = dao.deleteYoutubeItem(id)
}
