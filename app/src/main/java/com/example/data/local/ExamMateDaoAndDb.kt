package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamMateDao {
    // Profile
    @Query("SELECT * FROM local_profile WHERE id = 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    // Projects
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Insert
    suspend fun insertProject(project: ProjectEntity): Long

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    // Conversations & Messages
    @Query("SELECT * FROM conversations ORDER BY pinned DESC, updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Insert
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Query("UPDATE conversations SET pinned = :pinned, updatedAt = :now WHERE id = :id")
    suspend fun setConversationPinned(id: Long, pinned: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET title = :title, lastMessagePreview = :preview, messageCount = messageCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun bumpConversationWithTitle(id: Long, title: String, preview: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET lastMessagePreview = :preview, messageCount = messageCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun bumpConversation(id: Long, preview: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    // Notebooks, Sources & Outputs
    @Query("SELECT * FROM notebooks ORDER BY updatedAt DESC")
    fun observeNotebooks(): Flow<List<NotebookEntity>>

    @Insert
    suspend fun insertNotebook(notebook: NotebookEntity): Long

    @Query("UPDATE notebooks SET sourceCount = (SELECT COUNT(*) FROM notebook_sources WHERE notebookId = :notebookId), updatedAt = :now WHERE id = :notebookId")
    suspend fun syncNotebookSourceCount(notebookId: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM notebook_sources WHERE notebookId = :notebookId")
    suspend fun deleteSourcesForNotebook(notebookId: Long)

    @Query("DELETE FROM notebook_outputs WHERE notebookId = :notebookId")
    suspend fun deleteOutputsForNotebook(notebookId: Long)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: Long)

    @Query("SELECT * FROM notebook_sources WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun observeNotebookSources(notebookId: Long): Flow<List<NotebookSourceEntity>>

    @Query("SELECT * FROM notebook_sources ORDER BY createdAt DESC")
    fun observeAllSources(): Flow<List<NotebookSourceEntity>>

    @Insert
    suspend fun insertSource(source: NotebookSourceEntity): Long

    @Query("DELETE FROM notebook_sources WHERE id = :id")
    suspend fun deleteSource(id: Long)

    @Query("SELECT * FROM notebook_outputs WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun observeNotebookOutputs(notebookId: Long): Flow<List<NotebookOutputEntity>>

    @Insert
    suspend fun insertOutput(output: NotebookOutputEntity): Long

    @Query("DELETE FROM notebook_outputs WHERE id = :id")
    suspend fun deleteOutput(id: Long)

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY updatedAt DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Query("UPDATE flashcards SET mastered = :mastered, reviewCount = reviewCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun markFlashcard(id: Long, mastered: Boolean, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: Long)

    // Quiz Records
    @Query("SELECT * FROM quiz_records ORDER BY createdAt DESC")
    fun observeQuizzes(): Flow<List<QuizRecordEntity>>

    @Insert
    suspend fun insertQuizRecord(record: QuizRecordEntity): Long

    // Tasks
    @Query("SELECT * FROM study_tasks ORDER BY completed ASC, dueDateMillis ASC")
    fun observeTasks(): Flow<List<StudyTaskEntity>>

    @Insert
    suspend fun insertTask(task: StudyTaskEntity): Long

    @Query("UPDATE study_tasks SET completed = :completed, updatedAt = :now WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    // Memories
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Insert
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    // Study Sessions
    @Query("SELECT * FROM study_sessions ORDER BY createdAt DESC")
    fun observeSessions(): Flow<List<StudySessionEntity>>

    @Insert
    suspend fun insertSession(session: StudySessionEntity): Long

    // YouTube Items
    @Query("SELECT * FROM youtube_items ORDER BY updatedAt DESC")
    fun observeYoutubeItems(): Flow<List<YoutubeItemEntity>>

    @Insert
    suspend fun insertYoutubeItem(item: YoutubeItemEntity): Long

    @Query("UPDATE youtube_items SET summary = :summary, updatedAt = :now WHERE id = :id")
    suspend fun updateYoutubeSummary(id: Long, summary: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM youtube_items WHERE id = :id")
    suspend fun deleteYoutubeItem(id: Long)
}

@Database(
    entities = [
        ProfileEntity::class,
        ProjectEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        NotebookEntity::class,
        NotebookSourceEntity::class,
        NotebookOutputEntity::class,
        FlashcardEntity::class,
        QuizRecordEntity::class,
        StudyTaskEntity::class,
        MemoryEntity::class,
        StudySessionEntity::class,
        YoutubeItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExamMateDatabase : RoomDatabase() {
    abstract fun dao(): ExamMateDao

    companion object {
        @Volatile
        private var INSTANCE: ExamMateDatabase? = null

        fun getInstance(context: Context): ExamMateDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExamMateDatabase::class.java,
                    "exammate_private_local.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
