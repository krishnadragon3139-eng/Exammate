package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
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
import com.google.firebase.Timestamp
import org.json.JSONArray
import java.util.Date

internal fun encodeStringList(list: List<String>): String =
    JSONArray().apply { list.forEach { put(it) } }.toString()

internal fun decodeStringList(raw: String): List<String> = runCatching {
    val arr = JSONArray(raw)
    List(arr.length()) { idx -> arr.optString(idx) }
}.getOrDefault(emptyList())

private fun Long.toTimestamp(): Timestamp = Timestamp(Date(this))

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val country: String,
    val language: String,
    val educationLevel: String,
    val gradeOrCourse: String,
    val learningStyle: String,
    val examGoalsJson: String,
    val subjectsJson: String,
    val onboardingCompleted: Boolean,
    val defaultModel: String,
    val themeMode: String,
    val memoryEnabled: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = UserProfile(
        userId = userId,
        name = name,
        country = country,
        language = language,
        educationLevel = educationLevel,
        gradeOrCourse = gradeOrCourse,
        learningStyle = learningStyle,
        examGoals = decodeStringList(examGoalsJson),
        subjects = decodeStringList(subjectsJson),
        onboardingCompleted = onboardingCompleted,
        defaultModel = defaultModel,
        themeMode = themeMode,
        memoryEnabled = memoryEnabled,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val description: String,
    val subject: String,
    val instructions: String,
    val archived: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Project(
        id = id,
        userId = userId,
        name = name,
        description = description,
        subject = subject,
        instructions = instructions,
        archived = archived,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val mode: String,
    val projectId: String?,
    val notebookId: String?,
    val pinned: Boolean,
    val archived: Boolean,
    val modelUsed: String,
    val lastMessagePreview: String,
    val messageCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Conversation(
        id = id,
        userId = userId,
        title = title,
        mode = mode,
        projectId = projectId,
        notebookId = notebookId,
        pinned = pinned,
        archived = archived,
        modelUsed = modelUsed,
        lastMessagePreview = lastMessagePreview,
        messageCount = messageCount,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val conversationId: String,
    val role: String,
    val text: String,
    val mode: String,
    val modelUsed: String,
    val citedSourceTitlesJson: String,
    val createdAtMillis: Long
) {
    fun toModel() = ChatMessage(
        id = id,
        userId = userId,
        role = role,
        text = text,
        mode = mode,
        modelUsed = modelUsed,
        citedSourceTitles = decodeStringList(citedSourceTitlesJson),
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val subject: String,
    val academicLevel: String,
    val instructions: String,
    val projectId: String?,
    val sourceCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Notebook(
        id = id,
        userId = userId,
        title = title,
        description = description,
        subject = subject,
        academicLevel = academicLevel,
        instructions = instructions,
        projectId = projectId,
        sourceCount = sourceCount,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "notebook_sources")
data class NotebookSourceEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val notebookId: String,
    val title: String,
    val sourceType: String,
    val content: String,
    val referenceUrl: String?,
    val status: String,
    val wordCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = NotebookSource(
        id = id,
        userId = userId,
        title = title,
        sourceType = sourceType,
        content = content,
        referenceUrl = referenceUrl,
        status = status,
        wordCount = wordCount,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "notebook_outputs")
data class NotebookOutputEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val notebookId: String,
    val title: String,
    val outputType: String,
    val content: String,
    val modelUsed: String,
    val createdAtMillis: Long
) {
    fun toModel() = NotebookOutput(
        id = id,
        userId = userId,
        title = title,
        outputType = outputType,
        content = content,
        modelUsed = modelUsed,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val topic: String,
    val subject: String,
    val question: String,
    val answer: String,
    val difficulty: String,
    val sourceRef: String?,
    val notebookId: String?,
    val mastered: Boolean,
    val reviewCount: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = Flashcard(
        id = id,
        userId = userId,
        topic = topic,
        subject = subject,
        question = question,
        answer = answer,
        difficulty = difficulty,
        sourceRef = sourceRef,
        notebookId = notebookId,
        mastered = mastered,
        reviewCount = reviewCount,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "quizzes")
data class QuizRecordEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val subject: String,
    val examName: String,
    val totalQuestions: Long,
    val correctAnswers: Long,
    val aiGenerated: Boolean,
    val createdAtMillis: Long
) {
    fun toModel() = QuizRecord(
        id = id,
        userId = userId,
        title = title,
        subject = subject,
        examName = examName,
        totalQuestions = totalQuestions,
        correctAnswers = correctAnswers,
        aiGenerated = aiGenerated,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val subject: String,
    val dueDateMillis: Long,
    val taskType: String,
    val priority: String,
    val completed: Boolean,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = StudyTask(
        id = id,
        userId = userId,
        title = title,
        subject = subject,
        dueDateMillis = dueDateMillis,
        taskType = taskType,
        priority = priority,
        completed = completed,
        notes = notes,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "memories")
data class MemoryItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val layer: String,
    val content: String,
    val provenance: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = MemoryItem(
        id = id,
        userId = userId,
        layer = layer,
        content = content,
        provenance = provenance,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val topic: String,
    val durationMinutes: Long,
    val sessionType: String,
    val createdAtMillis: Long
) {
    fun toModel() = StudySession(
        id = id,
        userId = userId,
        subject = subject,
        topic = topic,
        durationMinutes = durationMinutes,
        sessionType = sessionType,
        createdAt = createdAtMillis.toTimestamp()
    )
}

@Entity(tableName = "youtube_items")
data class YoutubeStudyItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val channel: String,
    val videoUrl: String,
    val transcript: String,
    val aiSummary: String,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toModel() = YoutubeStudyItem(
        id = id,
        userId = userId,
        title = title,
        channel = channel,
        videoUrl = videoUrl,
        transcript = transcript,
        aiSummary = aiSummary,
        notes = notes,
        createdAt = createdAtMillis.toTimestamp(),
        updatedAt = updatedAtMillis.toTimestamp()
    )
}
