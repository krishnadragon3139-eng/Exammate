package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ProjectEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        NotebookEntity::class,
        NotebookSourceEntity::class,
        NotebookOutputEntity::class,
        FlashcardEntity::class,
        QuizRecordEntity::class,
        StudyTaskEntity::class,
        MemoryItemEntity::class,
        StudySessionEntity::class,
        YoutubeStudyItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExamMateDatabase : RoomDatabase() {
    abstract fun dao(): ExamMateDao

    companion object {
        @Volatile
        private var instance: ExamMateDatabase? = null

        fun getInstance(context: Context): ExamMateDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExamMateDatabase::class.java,
                    "exammate_local.db"
                ).build().also { instance = it }
            }
    }
}
