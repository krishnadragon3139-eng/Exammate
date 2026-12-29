package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamMateDao {
    // Profile
    @Query("SELECT * FROM user_profiles WHERE userId = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :uid LIMIT 1")
    suspend fun getProfile(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: UserProfileEntity)

    // Projects
    @Query("SELECT * FROM projects WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeProjects(uid: String): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    // Conversations & Messages
    @Query("SELECT * FROM conversations WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeConversations(uid: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM chat_messages WHERE userId = :uid AND conversationId = :conversationId ORDER BY createdAtMillis ASC")
    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(entity: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ChatMessageEntity)

    @Query("UPDATE conversations SET lastMessagePreview = :preview, modelUsed = :modelUsed, messageCount = messageCount + 1, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun touchConversation(id: String, preview: String, modelUsed: String, updatedAt: Long)

    @Query("UPDATE conversations SET title = :title, lastMessagePreview = :preview, modelUsed = :modelUsed, messageCount = messageCount + 1, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun touchConversationWithTitle(id: String, title: String, preview: String, modelUsed: String, updatedAt: Long)

    @Query("UPDATE conversations SET pinned = :pinned, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setConversationPinned(id: String, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM chat_messages WHERE conversationId = :id")
    suspend fun deleteMessagesForConversation(id: String)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    // Notebooks, Sources & Outputs
    @Query("SELECT * FROM notebooks WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeNotebooks(uid: String): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebook_sources WHERE userId = :uid AND notebookId = :notebookId ORDER BY createdAtMillis DESC")
    fun observeSources(uid: String, notebookId: String): Flow<List<NotebookSourceEntity>>

    @Query("SELECT * FROM notebook_outputs WHERE userId = :uid AND notebookId = :notebookId ORDER BY createdAtMillis DESC")
    fun observeOutputs(uid: String, notebookId: String): Flow<List<NotebookOutputEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(entity: NotebookEntity)

    @Query("DELETE FROM notebook_sources WHERE notebookId = :id")
    suspend fun deleteSourcesForNotebook(id: String)

    @Query("DELETE FROM notebook_outputs WHERE notebookId = :id")
    suspend fun deleteOutputsForNotebook(id: String)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(entity: NotebookSourceEntity)

    @Query("DELETE FROM notebook_sources WHERE notebookId = :notebookId AND id = :sourceId")
    suspend fun deleteSource(notebookId: String, sourceId: String)

    @Query("SELECT COUNT(*) FROM notebook_sources WHERE notebookId = :notebookId")
    suspend fun countSources(notebookId: String): Long

    @Query("UPDATE notebooks SET sourceCount = :count, updatedAtMillis = :updatedAt WHERE id = :notebookId")
    suspend fun updateNotebookSourceCount(notebookId: String, count: Long, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutput(entity: NotebookOutputEntity)

    @Query("DELETE FROM notebook_outputs WHERE notebookId = :notebookId AND id = :outputId")
    suspend fun deleteOutput(notebookId: String, outputId: String)

    // Flashcards
    @Query("SELECT * FROM flashcards WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeFlashcards(uid: String): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(entity: FlashcardEntity)

    @Query("UPDATE flashcards SET mastered = :mastered, reviewCount = reviewCount + 1, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun reviewFlashcard(id: String, mastered: Boolean, updatedAt: Long)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: String)

    // Quizzes
    @Query("SELECT * FROM quizzes WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeQuizzes(uid: String): Flow<List<QuizRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(entity: QuizRecordEntity)

    // Tasks
    @Query("SELECT * FROM study_tasks WHERE userId = :uid ORDER BY dueDateMillis ASC")
    fun observeTasks(uid: String): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(entity: StudyTaskEntity)

    @Query("UPDATE study_tasks SET completed = :completed, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun toggleTask(id: String, completed: Boolean, updatedAt: Long)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    // Memories
    @Query("SELECT * FROM memories WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeMemories(uid: String): Flow<List<MemoryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entity: MemoryItemEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: String)

    // Study Sessions
    @Query("SELECT * FROM study_sessions WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeSessions(uid: String): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(entity: StudySessionEntity)

    // YouTube Items
    @Query("SELECT * FROM youtube_items WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeYoutubeItems(uid: String): Flow<List<YoutubeStudyItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYoutubeItem(entity: YoutubeStudyItemEntity)

    @Query("UPDATE youtube_items SET aiSummary = :summary, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateYoutubeSummary(id: String, summary: String, updatedAt: Long)

    @Query("DELETE FROM youtube_items WHERE id = :id")
    suspend fun deleteYoutubeItem(id: String)
}
