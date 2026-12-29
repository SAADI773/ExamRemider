package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID
import java.util.concurrent.TimeUnit

interface ExamDataSource {
    fun observeExams(userId: String): Flow<List<Exam>>
    fun observePreferences(userId: String): Flow<UserPreferences>
    suspend fun createExam(draft: Exam): Result<String>
    suspend fun updateExam(exam: Exam): Result<Unit>
    suspend fun toggleReminderStage(
        examId: String,
        stage: ReminderStage,
        enabled: Boolean
    ): Result<Unit>
    suspend fun toggleCompleted(examId: String, completed: Boolean): Result<Unit>
    suspend fun deleteExam(examId: String): Result<Unit>
    suspend fun saveDefaultPreferences(prefs: UserPreferences): Result<Unit>
}

/**
 * Purely local in-memory data source used exclusively when the user taps
 * "Try Demo Account" to preview and test the UI without signing in or
 * touching Firestore.
 */
class InMemoryDemoExamDataSource(
    private val demoUserId: String = DEMO_USER_ID
) : ExamDataSource {

    private val examsFlow = MutableStateFlow(seedExams(demoUserId))
    private val preferencesFlow = MutableStateFlow(
        UserPreferences(
            userId = demoUserId,
            defaultRemind3Days = true,
            defaultRemind2Days = true,
            defaultRemind1Day = true,
            defaultRemind1Hour = true
        )
    )

    override fun observeExams(userId: String): Flow<List<Exam>> =
        examsFlow.map { list ->
            list.sortedWith(
                compareBy<Exam> { it.completed }
                    .thenBy { it.examTimeMillis }
            )
        }

    override fun observePreferences(userId: String): Flow<UserPreferences> = preferencesFlow

    override suspend fun createExam(draft: Exam): Result<String> {
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter an exam title."))
        }
        val newId = "demo_${UUID.randomUUID().toString().take(8)}"
        val created = draft.copy(
            id = newId,
            userId = demoUserId,
            title = trimmedTitle.take(80),
            courseCode = draft.courseCode.trim().take(24),
            room = draft.room.trim().take(80),
            seat = draft.seat.trim().take(32),
            notes = draft.notes.trim().take(500)
        )
        examsFlow.update { it + created }
        return Result.success(newId)
    }

    override suspend fun updateExam(exam: Exam): Result<Unit> {
        examsFlow.update { list ->
            list.map { existing ->
                if (existing.id == exam.id) {
                    exam.copy(
                        userId = demoUserId,
                        title = exam.title.trim().take(80),
                        courseCode = exam.courseCode.trim().take(24),
                        room = exam.room.trim().take(80),
                        seat = exam.seat.trim().take(32),
                        notes = exam.notes.trim().take(500)
                    )
                } else {
                    existing
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleReminderStage(
        examId: String,
        stage: ReminderStage,
        enabled: Boolean
    ): Result<Unit> {
        examsFlow.update { list ->
            list.map { exam ->
                if (exam.id == examId) exam.withStageEnabled(stage, enabled) else exam
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleCompleted(examId: String, completed: Boolean): Result<Unit> {
        examsFlow.update { list ->
            list.map { exam ->
                if (exam.id == examId) exam.copy(completed = completed) else exam
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteExam(examId: String): Result<Unit> {
        examsFlow.update { list -> list.filterNot { it.id == examId } }
        return Result.success(Unit)
    }

    override suspend fun saveDefaultPreferences(prefs: UserPreferences): Result<Unit> {
        preferencesFlow.value = prefs.copy(userId = demoUserId)
        return Result.success(Unit)
    }

    companion object {
        const val DEMO_USER_ID = "demo_local_user"
        const val DEMO_DISPLAY_NAME = "Demo Student"
        const val DEMO_EMAIL = "Local preview · Sample data"

        private fun seedExams(uid: String): List<Exam> {
            val now = System.currentTimeMillis()
            val hour = TimeUnit.HOURS.toMillis(1)
            val minute = TimeUnit.MINUTES.toMillis(1)
            val day = TimeUnit.DAYS.toMillis(1)

            return listOf(
                Exam(
                    id = "demo_calculus",
                    userId = uid,
                    title = "Calculus II Midterm",
                    courseCode = "MATH-204",
                    subjectKey = SubjectCategory.MATH.key,
                    examTimeMillis = now + 2 * hour + 18 * minute,
                    durationMinutes = 90,
                    room = "Science Hall 204",
                    seat = "B-14",
                    notes = "Focus on integration by parts, Taylor series, and convergence tests. Bring approved scientific calculator and student ID.",
                    remind3Days = true,
                    remind2Days = true,
                    remind1Day = true,
                    remind1Hour = true,
                    completed = false
                ),
                Exam(
                    id = "demo_algorithms",
                    userId = uid,
                    title = "Data Structures & Algorithms",
                    courseCode = "CS-301",
                    subjectKey = SubjectCategory.CS.key,
                    examTimeMillis = now + day + 16 * hour,
                    durationMinutes = 120,
                    room = "Engineering Lab 3",
                    seat = "Desk 22",
                    notes = "Review graph traversals (BFS/DFS), Dijkstra's shortest path, dynamic programming, and balanced binary trees.",
                    remind3Days = true,
                    remind2Days = true,
                    remind1Day = true,
                    remind1Hour = true,
                    completed = false
                ),
                Exam(
                    id = "demo_chemistry",
                    userId = uid,
                    title = "Organic Chemistry Practical",
                    courseCode = "CHEM-210",
                    subjectKey = SubjectCategory.SCIENCE.key,
                    examTimeMillis = now + 2 * day + 11 * hour,
                    durationMinutes = 120,
                    room = "Chem Wing B-102",
                    seat = "Bench 7",
                    notes = "Pack lab coat, safety goggles, and signed pre-lab notebook. Revise reaction mechanisms from chapters 6–9.",
                    remind3Days = true,
                    remind2Days = true,
                    remind1Day = true,
                    remind1Hour = true,
                    completed = false
                ),
                Exam(
                    id = "demo_history",
                    userId = uid,
                    title = "Modern World History Final",
                    courseCode = "HIST-105",
                    subjectKey = SubjectCategory.HUMANITIES.key,
                    examTimeMillis = now + 5 * day + 4 * hour,
                    durationMinutes = 180,
                    room = "Auditorium West",
                    seat = "Row F · 9",
                    notes = "Prepare outline arguments for 20th-century treaties, economic shifts, and primary source essay prompts.",
                    remind3Days = true,
                    remind2Days = true,
                    remind1Day = true,
                    remind1Hour = true,
                    completed = false
                ),
                Exam(
                    id = "demo_law",
                    userId = uid,
                    title = "Business & Contract Law Quiz",
                    courseCode = "LAW-112",
                    subjectKey = SubjectCategory.LAW.key,
                    examTimeMillis = now - 2 * day,
                    durationMinutes = 60,
                    room = "Room 110",
                    seat = "A-04",
                    notes = "Completed — offer, acceptance, consideration, and remedies.",
                    remind3Days = true,
                    remind2Days = true,
                    remind1Day = true,
                    remind1Hour = true,
                    completed = true
                )
            )
        }
    }
}
