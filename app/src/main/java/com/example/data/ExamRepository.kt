package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ExamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ExamDataSource {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun examsCollection(uid: String) =
        db.collection("users").document(uid).collection("exams")

    private fun preferencesDoc(uid: String) =
        db.collection("users").document(uid).collection("preferences").document("default")

    override fun observeExams(userId: String): Flow<List<Exam>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/exams"
        emitAll(
            examsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Exam::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<Exam> { it.completed }
                            .thenBy { it.examTimeMillis }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/preferences/default"
        emitAll(
            preferencesDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = userId)
                    } else {
                        UserPreferences(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createExam(draft: Exam): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams"
        return try {
            val uid = requireUserId()
            val trimmedTitle = draft.title.trim()
            require(trimmedTitle.length in 1..80) { "Exam title must be 1 to 80 characters." }
            require(draft.examTimeMillis > 0L) { "Please pick a valid exam date and time." }
            require(draft.durationMinutes in 15..720) { "Duration must be between 15 and 720 minutes." }

            val courseCode = draft.courseCode.trim().take(24)
            val room = draft.room.trim().take(80)
            val seat = draft.seat.trim().take(32)
            val notes = draft.notes.trim().take(500)

            val docRef = examsCollection(uid).document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to trimmedTitle,
                "subjectKey" to SubjectCategory.fromKey(draft.subjectKey).key,
                "examTimeMillis" to draft.examTimeMillis,
                "durationMinutes" to draft.durationMinutes,
                "remind3Days" to draft.remind3Days,
                "remind2Days" to draft.remind2Days,
                "remind1Day" to draft.remind1Day,
                "remind1Hour" to draft.remind1Hour,
                "completed" to draft.completed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (courseCode.isNotEmpty()) payload["courseCode"] = courseCode
            if (room.isNotEmpty()) payload["room"] = room
            if (seat.isNotEmpty()) payload["seat"] = seat
            if (notes.isNotEmpty()) payload["notes"] = notes

            val cleanPayload = payload.filterValues { it != null }
            docRef.set(cleanPayload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateExam(exam: Exam): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/${exam.id}"
        return try {
            val uid = requireUserId()
            require(exam.id.isNotBlank()) { "Exam ID must not be blank." }
            val trimmedTitle = exam.title.trim()
            require(trimmedTitle.length in 1..80) { "Exam title must be 1 to 80 characters." }
            require(exam.examTimeMillis > 0L) { "Please pick a valid exam date and time." }
            require(exam.durationMinutes in 15..720) { "Duration must be between 15 and 720 minutes." }

            val docRef = examsCollection(uid).document(exam.id)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "title" to trimmedTitle,
                "courseCode" to exam.courseCode.trim().take(24),
                "subjectKey" to SubjectCategory.fromKey(exam.subjectKey).key,
                "examTimeMillis" to exam.examTimeMillis,
                "durationMinutes" to exam.durationMinutes,
                "room" to exam.room.trim().take(80),
                "seat" to exam.seat.trim().take(32),
                "notes" to exam.notes.trim().take(500),
                "remind3Days" to exam.remind3Days,
                "remind2Days" to exam.remind2Days,
                "remind1Day" to exam.remind1Day,
                "remind1Hour" to exam.remind1Hour,
                "completed" to exam.completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminderStage(
        examId: String,
        stage: ReminderStage,
        enabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            val fieldName = when (stage) {
                ReminderStage.THREE_DAYS -> "remind3Days"
                ReminderStage.TWO_DAYS -> "remind2Days"
                ReminderStage.ONE_DAY -> "remind1Day"
                ReminderStage.ONE_HOUR -> "remind1Hour"
            }
            val docRef = examsCollection(uid).document(examId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    fieldName to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleCompleted(examId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            val docRef = examsCollection(uid).document(examId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteExam(examId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exams/$examId"
        return try {
            val uid = requireUserId()
            require(examId.isNotBlank()) { "Exam ID must not be blank." }
            val docRef = examsCollection(uid).document(examId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveDefaultPreferences(prefs: UserPreferences): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/default"
        return try {
            val uid = requireUserId()
            val docRef = preferencesDoc(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "defaultRemind3Days" to prefs.defaultRemind3Days,
                        "defaultRemind2Days" to prefs.defaultRemind2Days,
                        "defaultRemind1Day" to prefs.defaultRemind1Day,
                        "defaultRemind1Hour" to prefs.defaultRemind1Hour,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "defaultRemind3Days" to prefs.defaultRemind3Days,
                        "defaultRemind2Days" to prefs.defaultRemind2Days,
                        "defaultRemind1Day" to prefs.defaultRemind1Day,
                        "defaultRemind1Hour" to prefs.defaultRemind1Hour,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
