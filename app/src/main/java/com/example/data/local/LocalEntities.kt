package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Scholar",
    val country: String = "India",
    val language: String = "English",
    val educationLevel: String = "High School",
    val gradeOrCourse: String = "Class 12",
    val learningStyle: String = "Step-by-Step Explanations",
    val examGoalsCsv: String = "",
    val subjectsCsv: String = "Mathematics,Physics,Chemistry",
    val themeMode: String = "LIGHT",
    val memoryEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subject: String,
    val description: String = "",
    val instructions: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val mode: String,
    val notebookId: Long? = null,
    val pinned: Boolean = false,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String,
    val text: String,
    val mode: String,
    val engineBadge: String,
    val citationsCsv: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val academicLevel: String,
    val description: String = "",
    val sourceCount: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notebook_sources")
data class NotebookSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val title: String,
    val sourceType: String,
    val content: String,
    val referenceUrl: String? = null,
    val wordCount: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notebook_outputs")
data class NotebookOutputEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val title: String,
    val outputType: String,
    val content: String,
    val engineBadge: String = "Offline Engine • 0 API",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val subject: String,
    val question: String,
    val answer: String,
    val difficulty: String = "MEDIUM",
    val sourceRef: String = "Local",
    val mastered: Boolean = false,
    val reviewCount: Long = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_records")
data class QuizRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val examName: String,
    val totalQuestions: Long,
    val correctAnswers: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val dueDateMillis: Long,
    val taskType: String,
    val priority: String,
    val completed: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val layer: String,
    val content: String,
    val provenance: String = "Saved locally",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val topic: String,
    val durationMinutes: Long,
    val sessionType: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "youtube_items")
data class YoutubeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val channel: String,
    val videoUrl: String,
    val transcript: String = "",
    val summary: String = "",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
