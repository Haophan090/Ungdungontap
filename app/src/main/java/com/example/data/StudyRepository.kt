package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ChatMessage
import com.example.model.ExamResult
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.model.QuizQuestion
import com.example.model.StudySet
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("Vui lòng đăng nhập bằng Google để lưu dữ liệu.")
        check(current == expectedUid) { "Tài khoản đăng nhập đã thay đổi." }
        return current
    }

    fun observeStudySets(userId: String): Flow<List<StudySet>> = flow {
        val path = "users/$userId/studySets"
        emitAll(
            db.collection("users").document(userId).collection("studySets")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudySet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveStudySet(
        userId: String,
        title: String,
        subject: String,
        description: String,
        sourceLabel: String,
        questions: List<QuizQuestion>
    ): Result<String> {
        var path = "users/$userId/studySets"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("studySets").document()
            path = docRef.path
            val safeQuestions = questions.take(200)
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Bộ đề ôn tập" }.take(120),
                "subject" to subject.trim().ifBlank { "Khác" }.take(60),
                "description" to description.trim().take(500),
                "sourceLabel" to sourceLabel.trim().ifBlank { "Tự tạo" }.take(80),
                "questionCount" to safeQuestions.size,
                "questions" to safeQuestions.map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudySet(userId: String, setId: String): Result<Unit> {
        val path = "users/$userId/studySets/$setId"
        return try {
            val uid = requireUserId(userId)
            require(setId.isNotBlank())
            db.collection("users").document(uid).collection("studySets").document(setId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeFlashcardDecks(userId: String): Flow<List<FlashcardDeck>> = flow {
        val path = "users/$userId/flashcards"
        emitAll(
            db.collection("users").document(userId).collection("flashcards")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FlashcardDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveFlashcardDeck(
        userId: String,
        title: String,
        subject: String,
        description: String,
        cards: List<FlashcardItem>
    ): Result<String> {
        var path = "users/$userId/flashcards"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("flashcards").document()
            path = docRef.path
            val safeCards = cards.take(150)
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Bộ thẻ nhớ mới" }.take(120),
                "subject" to subject.trim().ifBlank { "Khác" }.take(60),
                "description" to description.trim().take(400),
                "cards" to safeCards.map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDeckCards(
        userId: String,
        deckId: String,
        cards: List<FlashcardItem>
    ): Result<Unit> {
        val path = "users/$userId/flashcards/$deckId"
        return try {
            val uid = requireUserId(userId)
            require(deckId.isNotBlank())
            db.collection("users").document(uid).collection("flashcards").document(deckId)
                .update(
                    mapOf(
                        "cards" to cards.take(150).map { it.toFirestoreMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcardDeck(userId: String, deckId: String): Result<Unit> {
        val path = "users/$userId/flashcards/$deckId"
        return try {
            val uid = requireUserId(userId)
            require(deckId.isNotBlank())
            db.collection("users").document(uid).collection("flashcards").document(deckId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeExamResults(userId: String): Flow<List<ExamResult>> = flow {
        val path = "users/$userId/examResults"
        emitAll(
            db.collection("users").document(userId).collection("examResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ExamResult::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveExamResult(
        userId: String,
        setTitle: String,
        subject: String,
        mode: String,
        score: Int,
        correctCount: Int,
        totalCount: Int,
        durationSeconds: Int
    ): Result<Unit> {
        var path = "users/$userId/examResults"
        return try {
            val uid = requireUserId(userId)
            val safeTotal = totalCount.coerceIn(1, 500)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val safeScore = score.coerceIn(0, 100)
            val safeDuration = durationSeconds.coerceIn(0, 14400)
            val safeMode = if (mode == "MOCK_EXAM") "MOCK_EXAM" else "PRACTICE"
            val docRef = db.collection("users").document(uid).collection("examResults").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "setTitle" to setTitle.trim().ifBlank { "Bài kiểm tra" }.take(120),
                "subject" to subject.trim().ifBlank { "Khác" }.take(60),
                "mode" to safeMode,
                "score" to safeScore,
                "correctCount" to safeCorrect,
                "totalCount" to safeTotal,
                "durationSeconds" to safeDuration,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/chatMessages"
        emitAll(
            db.collection("users").document(userId).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveChatMessage(
        userId: String,
        role: String,
        text: String,
        hasImage: Boolean
    ): Result<Unit> {
        var path = "users/$userId/chatMessages"
        return try {
            val uid = requireUserId(userId)
            val safeRole = if (role == "model") "model" else "user"
            val docRef = db.collection("users").document(uid).collection("chatMessages").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "role" to safeRole,
                "text" to text.trim().ifBlank { "…" }.take(8000),
                "hasImage" to hasImage,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatMessages(userId: String): Result<Unit> {
        val path = "users/$userId/chatMessages"
        return try {
            val uid = requireUserId(userId)
            val snap = db.collection("users").document(uid).collection("chatMessages").get().await()
            if (snap.documents.isNotEmpty()) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
