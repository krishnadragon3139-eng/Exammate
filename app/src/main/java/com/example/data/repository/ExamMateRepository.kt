package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ExamMateRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        path: String,
        query: Query,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile ---
    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(profile: UserProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            val cleanName = profile.name.trim().ifBlank { "Scholar" }.take(120)
            val safeModel = if (profile.defaultModel in listOf("AUTO", "HYDROGEN", "FLASH_LITE")) profile.defaultModel else "AUTO"
            val safeTheme = if (profile.themeMode in listOf("DARK", "LIGHT", "SYSTEM")) profile.themeMode else "LIGHT"
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "country" to profile.country.trim().ifBlank { "India" }.take(80),
                    "language" to profile.language.trim().ifBlank { "English" }.take(60),
                    "educationLevel" to profile.educationLevel.trim().ifBlank { "High School" }.take(80),
                    "gradeOrCourse" to profile.gradeOrCourse.trim().ifBlank { "Class 12" }.take(100),
                    "learningStyle" to profile.learningStyle.trim().ifBlank { "Step-by-Step Explanations" }.take(80),
                    "examGoals" to profile.examGoals.take(10),
                    "subjects" to profile.subjects.take(15),
                    "onboardingCompleted" to true,
                    "defaultModel" to safeModel,
                    "themeMode" to safeTheme,
                    "memoryEnabled" to profile.memoryEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val patch = mapOf(
                    "name" to cleanName,
                    "country" to profile.country.trim().ifBlank { "India" }.take(80),
                    "language" to profile.language.trim().ifBlank { "English" }.take(60),
                    "educationLevel" to profile.educationLevel.trim().ifBlank { "High School" }.take(80),
                    "gradeOrCourse" to profile.gradeOrCourse.trim().ifBlank { "Class 12" }.take(100),
                    "learningStyle" to profile.learningStyle.trim().ifBlank { "Step-by-Step Explanations" }.take(80),
                    "examGoals" to profile.examGoals.take(10),
                    "subjects" to profile.subjects.take(15),
                    "onboardingCompleted" to true,
                    "defaultModel" to safeModel,
                    "themeMode" to safeTheme,
                    "memoryEnabled" to profile.memoryEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(patch).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureProfileExists(defaultName: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to defaultName.trim().ifBlank { "Scholar" }.take(120),
                    "country" to "India",
                    "language" to "English",
                    "educationLevel" to "High School",
                    "gradeOrCourse" to "Class 12",
                    "learningStyle" to "Step-by-Step Explanations",
                    "examGoals" to emptyList<String>(),
                    "subjects" to listOf("Mathematics", "Physics", "Chemistry"),
                    "onboardingCompleted" to true,
                    "defaultModel" to "AUTO",
                    "themeMode" to "LIGHT",
                    "memoryEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Projects ---
    fun observeProjects(uid: String): Flow<List<Project>> =
        observeCollection(
            uid, "users/$uid/projects",
            userDoc(uid).collection("projects").orderBy("updatedAt", Query.Direction.DESCENDING),
            Project::class.java
        )

    suspend fun createProject(name: String, subject: String, description: String, instructions: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("projects").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(120),
                "description" to description.trim().take(1000),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "instructions" to instructions.trim().take(2000),
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(id: String): Result<Unit> = deleteSubdoc("projects", id)

    // --- Conversations & Messages ---
    fun observeConversations(uid: String): Flow<List<Conversation>> =
        observeCollection(
            uid, "users/$uid/conversations",
            userDoc(uid).collection("conversations").orderBy("updatedAt", Query.Direction.DESCENDING),
            Conversation::class.java
        )

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> =
        observeCollection(
            uid, "users/$uid/conversations/$conversationId/messages",
            userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING),
            ChatMessage::class.java
        )

    suspend fun createConversation(title: String, mode: String, notebookId: String? = null): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document()
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Study Session" }.take(160),
                "mode" to mode.take(60),
                "notebookId" to notebookId?.takeIf { it.isNotBlank() },
                "pinned" to false,
                "archived" to false,
                "modelUsed" to "gemini-4-hydrogen",
                "lastMessagePreview" to "",
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        mode: String,
        modelUsed: String,
        citations: List<String> = emptyList(),
        newTitle: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val safeRole = if (role == "user") "user" else "model"
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            val msgPayload = mapOf(
                "userId" to uid,
                "role" to safeRole,
                "text" to text.take(60000),
                "mode" to mode.take(60),
                "modelUsed" to modelUsed.take(80),
                "citedSourceTitles" to citations.take(10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            val preview = text.replace('\n', ' ').trim().take(240)
            val convUpdate = mutableMapOf<String, Any>(
                "lastMessagePreview" to preview,
                "modelUsed" to modelUsed.take(80),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newTitle.isNullOrBlank()) {
                convUpdate["title"] = newTitle.trim().take(160)
            }
            convRef.update(convUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(id: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document(id)
            path = ref.path
            ref.update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(id: String): Result<Unit> = deleteSubdoc("conversations", id)

    // --- Notebooks, Sources & Outputs ---
    fun observeNotebooks(uid: String): Flow<List<Notebook>> =
        observeCollection(
            uid, "users/$uid/notebooks",
            userDoc(uid).collection("notebooks").orderBy("updatedAt", Query.Direction.DESCENDING),
            Notebook::class.java
        )

    fun observeSources(uid: String, notebookId: String): Flow<List<NotebookSource>> =
        observeCollection(
            uid, "users/$uid/notebooks/$notebookId/sources",
            userDoc(uid).collection("notebooks").document(notebookId)
                .collection("sources").orderBy("createdAt", Query.Direction.DESCENDING),
            NotebookSource::class.java
        )

    fun observeOutputs(uid: String, notebookId: String): Flow<List<NotebookOutput>> =
        observeCollection(
            uid, "users/$uid/notebooks/$notebookId/outputs",
            userDoc(uid).collection("notebooks").document(notebookId)
                .collection("outputs").orderBy("createdAt", Query.Direction.DESCENDING),
            NotebookOutput::class.java
        )

    suspend fun createNotebook(title: String, subject: String, level: String, description: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notebooks"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notebooks").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(140),
                "description" to description.trim().take(1000),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "academicLevel" to level.trim().ifBlank { "High School" }.take(80),
                "sourceCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotebook(id: String): Result<Unit> = deleteSubdoc("notebooks", id)

    suspend fun addSource(
        notebookId: String,
        title: String,
        sourceType: String,
        content: String,
        referenceUrl: String?
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notebooks/$notebookId/sources"
        return try {
            val uid = requireUserId()
            val nbRef = userDoc(uid).collection("notebooks").document(notebookId)
            val srcRef = nbRef.collection("sources").document()
            path = srcRef.path
            val safeType = if (sourceType in listOf("TEXT", "MARKDOWN", "URL", "YOUTUBE", "FILE")) sourceType else "TEXT"
            val clean = content.trim().take(120000)
            val words = clean.split(Regex("\\s+")).count { it.isNotBlank() }.toLong().coerceAtMost(200000L)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Untitled Source" }.take(180),
                "sourceType" to safeType,
                "content" to clean,
                "referenceUrl" to referenceUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                "status" to "READY",
                "wordCount" to words,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            srcRef.set(payload).await()
            nbRef.update(mapOf("sourceCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(srcRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSource(notebookId: String, sourceId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notebooks/$notebookId/sources/$sourceId"
        return try {
            val uid = requireUserId()
            val nbRef = userDoc(uid).collection("notebooks").document(notebookId)
            val srcRef = nbRef.collection("sources").document(sourceId)
            path = srcRef.path
            srcRef.delete().await()
            val remaining = nbRef.collection("sources").get().await().size().toLong()
            nbRef.update(mapOf("sourceCount" to remaining, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOutput(notebookId: String, title: String, outputType: String, content: String, modelUsed: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notebooks/$notebookId/outputs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notebooks").document(notebookId).collection("outputs").document()
            path = ref.path
            val allowed = listOf("STUDY_GUIDE", "NOTES", "FLASHCARDS", "QUIZ", "GLOSSARY", "MIND_MAP", "WORKSHEET")
            val safeType = if (outputType in allowed) outputType else "NOTES"
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(180),
                "outputType" to safeType,
                "content" to content.trim().take(80000),
                "modelUsed" to modelUsed.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOutput(notebookId: String, outputId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notebooks/$notebookId/outputs/$outputId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notebooks").document(notebookId).collection("outputs").document(outputId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Flashcards ---
    fun observeFlashcards(uid: String): Flow<List<Flashcard>> =
        observeCollection(
            uid, "users/$uid/flashcards",
            userDoc(uid).collection("flashcards").orderBy("updatedAt", Query.Direction.DESCENDING),
            Flashcard::class.java
        )

    suspend fun addFlashcard(
        topic: String,
        subject: String,
        question: String,
        answer: String,
        difficulty: String,
        sourceRef: String?,
        notebookId: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/flashcards"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("flashcards").document()
            path = ref.path
            val safeDiff = if (difficulty in listOf("EASY", "MEDIUM", "HARD")) difficulty else "MEDIUM"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "topic" to topic.trim().ifBlank { "General" }.take(120),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "question" to question.trim().take(1200),
                "answer" to answer.trim().take(3000),
                "difficulty" to safeDiff,
                "sourceRef" to sourceRef?.take(200),
                "notebookId" to notebookId?.take(128),
                "mastered" to false,
                "reviewCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewFlashcard(id: String, mastered: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/flashcards/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("flashcards").document(id)
            path = ref.path
            ref.update(
                mapOf(
                    "mastered" to mastered,
                    "reviewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(id: String): Result<Unit> = deleteSubdoc("flashcards", id)

    // --- Quizzes ---
    fun observeQuizzes(uid: String): Flow<List<QuizRecord>> =
        observeCollection(
            uid, "users/$uid/quizzes",
            userDoc(uid).collection("quizzes").orderBy("createdAt", Query.Direction.DESCENDING),
            QuizRecord::class.java
        )

    suspend fun recordQuiz(title: String, subject: String, examName: String, total: Long, correct: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizzes"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("quizzes").document()
            path = ref.path
            val safeTotal = total.coerceIn(1L, 200L)
            val safeCorrect = correct.coerceIn(0L, safeTotal)
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Practice Quiz" }.take(160),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "examName" to examName.trim().ifBlank { "Gemini Practice" }.take(100),
                "totalQuestions" to safeTotal,
                "correctAnswers" to safeCorrect,
                "aiGenerated" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Tasks ---
    fun observeTasks(uid: String): Flow<List<StudyTask>> =
        observeCollection(
            uid, "users/$uid/tasks",
            userDoc(uid).collection("tasks").orderBy("dueDateMillis", Query.Direction.ASCENDING),
            StudyTask::class.java
        )

    suspend fun addTask(title: String, subject: String, dueMillis: Long, type: String, priority: String, notes: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val safeType = if (type in listOf("STUDY", "ASSIGNMENT", "EXAM", "REVISION")) type else "STUDY"
            val safePriority = if (priority in listOf("LOW", "MEDIUM", "HIGH")) priority else "MEDIUM"
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(180),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "dueDateMillis" to dueMillis.coerceAtLeast(0L),
                "taskType" to safeType,
                "priority" to safePriority,
                "completed" to false,
                "notes" to notes.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(id: String, completed: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(id)
            path = ref.path
            ref.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(id: String): Result<Unit> = deleteSubdoc("tasks", id)

    // --- Memories ---
    fun observeMemories(uid: String): Flow<List<MemoryItem>> =
        observeCollection(
            uid, "users/$uid/memories",
            userDoc(uid).collection("memories").orderBy("updatedAt", Query.Direction.DESCENDING),
            MemoryItem::class.java
        )

    suspend fun addMemory(layer: String, content: String, provenance: String = "Added by student"): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document()
            path = ref.path
            val safeLayer = if (layer in listOf("PROFILE", "PROJECT", "NOTEBOOK", "CONVERSATION", "PROGRESS")) layer else "PROFILE"
            val payload = mapOf(
                "userId" to uid,
                "layer" to safeLayer,
                "content" to content.trim().take(2000),
                "provenance" to provenance.take(240),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(id: String): Result<Unit> = deleteSubdoc("memories", id)

    // --- Study Sessions ---
    fun observeSessions(uid: String): Flow<List<StudySession>> =
        observeCollection(
            uid, "users/$uid/study_sessions",
            userDoc(uid).collection("study_sessions").orderBy("createdAt", Query.Direction.DESCENDING),
            StudySession::class.java
        )

    suspend fun logSession(subject: String, topic: String, minutes: Long, type: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_sessions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("study_sessions").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "topic" to topic.trim().ifBlank { "Study Sprint" }.take(160),
                "durationMinutes" to minutes.coerceIn(1L, 720L),
                "sessionType" to type.trim().ifBlank { "STUDY" }.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- YouTube Items ---
    fun observeYoutubeItems(uid: String): Flow<List<YoutubeStudyItem>> =
        observeCollection(
            uid, "users/$uid/youtube_items",
            userDoc(uid).collection("youtube_items").orderBy("updatedAt", Query.Direction.DESCENDING),
            YoutubeStudyItem::class.java
        )

    suspend fun addYoutubeItem(title: String, channel: String, url: String, transcript: String, notes: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/youtube_items"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("youtube_items").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(200),
                "channel" to channel.trim().ifBlank { "YouTube" }.take(120),
                "videoUrl" to url.trim().ifBlank { "https://www.youtube.com" }.take(1000),
                "transcript" to transcript.trim().take(100000),
                "notes" to notes.trim().take(10000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateYoutubeSummary(id: String, summary: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/youtube_items/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("youtube_items").document(id)
            path = ref.path
            ref.update(
                mapOf(
                    "aiSummary" to summary.take(40000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteYoutubeItem(id: String): Result<Unit> = deleteSubdoc("youtube_items", id)

    private suspend fun deleteSubdoc(collection: String, id: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collection/$id"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection(collection).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
