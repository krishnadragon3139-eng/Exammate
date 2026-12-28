package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val name: String = "Scholar",
    val country: String = "India",
    val language: String = "English",
    val educationLevel: String = "High School",
    val gradeOrCourse: String = "Class 12",
    val learningStyle: String = "Step-by-Step Explanations",
    val examGoals: List<String> = emptyList(),
    val subjects: List<String> = listOf("Mathematics", "Physics", "Chemistry"),
    val onboardingCompleted: Boolean = true,
    val defaultModel: String = "AUTO",
    val themeMode: String = "LIGHT",
    val memoryEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Project(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val subject: String = "General",
    val instructions: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val mode: String = "GENERAL_AI",
    val projectId: String? = null,
    val notebookId: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val modelUsed: String = "gemini-4-hydrogen",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val mode: String = "GENERAL_AI",
    val modelUsed: String = "gemini-4-hydrogen",
    val citedSourceTitles: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Notebook(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "General",
    val academicLevel: String = "High School",
    val instructions: String = "",
    val projectId: String? = null,
    val sourceCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotebookSource(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceType: String = "TEXT",
    val content: String = "",
    val referenceUrl: String? = null,
    val status: String = "READY",
    val wordCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotebookOutput(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val outputType: String = "STUDY_GUIDE",
    val content: String = "",
    val modelUsed: String = "gemini-4-hydrogen",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val subject: String = "General",
    val question: String = "",
    val answer: String = "",
    val difficulty: String = "MEDIUM",
    val sourceRef: String? = null,
    val notebookId: String? = null,
    val mastered: Boolean = false,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val examName: String = "Gemini Practice",
    val totalQuestions: Long = 0L,
    val correctAnswers: Long = 0L,
    val aiGenerated: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val dueDateMillis: Long = System.currentTimeMillis() + 86_400_000L,
    val taskType: String = "STUDY",
    val priority: String = "MEDIUM",
    val completed: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val layer: String = "PROFILE",
    val content: String = "",
    val provenance: String = "Added by student",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General",
    val topic: String = "",
    val durationMinutes: Long = 30L,
    val sessionType: String = "STUDY",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class YoutubeStudyItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val channel: String = "",
    val videoUrl: String = "",
    val transcript: String = "",
    val aiSummary: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedFlashcardDraft(
    val question: String,
    val answer: String,
    val difficulty: String
)
