package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Phase 1 local-first repository backed by SharedPreferences JSON storage.
 * Handles local student accounts, instant Demo Mode, per-account exams,
 * default reminder preferences, Day/Night + accent palette theme settings,
 * and first-time page intro tracking.
 */
class LocalExamRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: Flow<List<LocalAccount>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow(resolveInitialActiveAccount())
    val activeAccount = _activeAccount.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)))
    val themeMode = _themeMode.asStateFlow()

    private val _accentPalette = MutableStateFlow(
        AppAccentPalette.fromKey(prefs.getString(KEY_ACCENT_PALETTE, null))
    )
    val accentPalette = _accentPalette.asStateFlow()

    private val _seenIntros = MutableStateFlow(loadSeenIntros())
    val seenIntros = _seenIntros.asStateFlow()

    private val _examsByAccount = MutableStateFlow(loadAllExams())
    private val _prefsByAccount = MutableStateFlow(loadAllUserPreferences())

    private fun resolveInitialActiveAccount(): LocalAccount? {
        val activeId = prefs.getString(KEY_ACTIVE_ACCOUNT_ID, null) ?: return null
        if (activeId == DEMO_ACCOUNT.id) return null // Never auto-reenter Demo on cold start
        return _accounts.value.firstOrNull { it.id == activeId }
    }

    fun observeExams(accountId: String): Flow<List<Exam>> =
        _examsByAccount.map { map ->
            map[accountId].orEmpty().sortedWith(
                compareBy<Exam> { it.completed }
                    .thenBy { it.examTimeMillis }
            )
        }

    fun observePreferences(accountId: String): Flow<UserPreferences> =
        _prefsByAccount.map { map ->
            map[accountId] ?: UserPreferences(accountId = accountId)
        }

    fun createAccount(fullName: String, email: String, department: String): Result<LocalAccount> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanDept = department.trim().take(60)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (cleanEmail.isNotEmpty() && _accounts.value.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("An account with this email already exists. Use Sign in below."))
        }

        val account = LocalAccount(
            id = "acct_${UUID.randomUUID().toString().take(10)}",
            fullName = cleanName.take(60),
            email = cleanEmail.ifEmpty { "${cleanName.lowercase().replace(Regex("[^a-z0-9]"), "")}@local.study" },
            department = cleanDept,
            isDemo = false,
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = _accounts.value + account
        _accounts.value = updated
        saveAccounts(updated)
        setActiveAccount(account)
        return Result.success(account)
    }

    fun signInToExistingAccount(identifier: String): Result<LocalAccount> {
        val needle = identifier.trim().lowercase()
        if (needle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your email or name to continue."))
        }
        val match = _accounts.value.firstOrNull {
            it.email.equals(needle, ignoreCase = true) ||
                it.fullName.equals(needle, ignoreCase = true)
        } ?: return Result.failure(
            IllegalArgumentException("No saved local account found for \"$identifier\". Create a new account first.")
        )
        setActiveAccount(match)
        return Result.success(match)
    }

    fun enterExistingAccount(account: LocalAccount) {
        setActiveAccount(account)
    }

    fun enterDemoAccount() {
        val updatedMap = _examsByAccount.value.toMutableMap()
        if (updatedMap[DEMO_ACCOUNT.id].isNullOrEmpty()) {
            updatedMap[DEMO_ACCOUNT.id] = seedDemoExams(DEMO_ACCOUNT.id)
            _examsByAccount.value = updatedMap
        }
        _activeAccount.value = DEMO_ACCOUNT
    }

    fun signOut() {
        val current = _activeAccount.value
        if (current?.isDemo == true) {
            val cleaned = _examsByAccount.value.toMutableMap()
            cleaned.remove(DEMO_ACCOUNT.id)
            _examsByAccount.value = cleaned
        }
        prefs.edit().remove(KEY_ACTIVE_ACCOUNT_ID).apply()
        _activeAccount.value = null
    }

    private fun setActiveAccount(account: LocalAccount) {
        prefs.edit().putString(KEY_ACTIVE_ACCOUNT_ID, account.id).apply()
        _activeAccount.value = account
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun setAccentPalette(palette: AppAccentPalette) {
        _accentPalette.value = palette
        prefs.edit().putString(KEY_ACCENT_PALETTE, palette.key).apply()
    }

    fun markIntroSeen(intro: PageIntroId) {
        val updated = _seenIntros.value + intro.key
        _seenIntros.value = updated
        prefs.edit().putStringSet(KEY_SEEN_INTROS, updated).apply()
    }

    fun skipAllIntros() {
        val all = PageIntroId.entries.map { it.key }.toSet()
        _seenIntros.value = all
        prefs.edit().putStringSet(KEY_SEEN_INTROS, all).apply()
    }

    fun resetAllIntros() {
        _seenIntros.value = emptySet()
        prefs.edit().remove(KEY_SEEN_INTROS).apply()
    }

    fun createExam(accountId: String, draft: Exam): Result<String> {
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter an exam title."))
        }
        val now = System.currentTimeMillis()
        val id = "exam_${UUID.randomUUID().toString().take(10)}"
        val created = draft.copy(
            id = id,
            accountId = accountId,
            title = trimmedTitle.take(80),
            courseCode = draft.courseCode.trim().take(24),
            room = draft.room.trim().take(80),
            seat = draft.seat.trim().take(32),
            notes = draft.notes.trim().take(500),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        mutateAccountExams(accountId) { list -> list + created }
        return Result.success(id)
    }

    fun updateExam(accountId: String, exam: Exam): Result<Unit> {
        val trimmedTitle = exam.title.trim()
        if (trimmedTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter an exam title."))
        }
        val now = System.currentTimeMillis()
        mutateAccountExams(accountId) { list ->
            list.map { existing ->
                if (existing.id == exam.id) {
                    exam.copy(
                        accountId = accountId,
                        title = trimmedTitle.take(80),
                        courseCode = exam.courseCode.trim().take(24),
                        room = exam.room.trim().take(80),
                        seat = exam.seat.trim().take(32),
                        notes = exam.notes.trim().take(500),
                        updatedAtMillis = now
                    )
                } else existing
            }
        }
        return Result.success(Unit)
    }

    fun toggleReminderStage(
        accountId: String,
        examId: String,
        stage: ReminderStage,
        enabled: Boolean
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        mutateAccountExams(accountId) { list ->
            list.map { exam ->
                if (exam.id == examId) {
                    exam.withStageEnabled(stage, enabled).copy(updatedAtMillis = now)
                } else exam
            }
        }
        return Result.success(Unit)
    }

    fun toggleCompleted(accountId: String, examId: String, completed: Boolean): Result<Unit> {
        val now = System.currentTimeMillis()
        mutateAccountExams(accountId) { list ->
            list.map { exam ->
                if (exam.id == examId) exam.copy(completed = completed, updatedAtMillis = now)
                else exam
            }
        }
        return Result.success(Unit)
    }

    fun deleteExam(accountId: String, examId: String): Result<Unit> {
        mutateAccountExams(accountId) { list -> list.filterNot { it.id == examId } }
        return Result.success(Unit)
    }

    fun saveDefaultPreferences(accountId: String, userPrefs: UserPreferences): Result<Unit> {
        val updated = _prefsByAccount.value.toMutableMap()
        updated[accountId] = userPrefs.copy(accountId = accountId)
        _prefsByAccount.value = updated
        if (accountId != DEMO_ACCOUNT.id) {
            persistUserPreferences(updated)
        }
        return Result.success(Unit)
    }

    private fun mutateAccountExams(accountId: String, transform: (List<Exam>) -> List<Exam>) {
        val updatedMap = _examsByAccount.value.toMutableMap()
        val current = updatedMap[accountId].orEmpty()
        updatedMap[accountId] = transform(current)
        _examsByAccount.value = updatedMap
        if (accountId != DEMO_ACCOUNT.id) {
            persistExams(updatedMap.filterKeys { it != DEMO_ACCOUNT.id })
        }
    }

    private fun loadSeenIntros(): Set<String> =
        prefs.getStringSet(KEY_SEEN_INTROS, emptySet())?.toSet() ?: emptySet()

    private fun loadAccounts(): List<LocalAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("fullName")
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        LocalAccount(
                            id = id,
                            fullName = name,
                            email = obj.optString("email"),
                            department = obj.optString("department"),
                            isDemo = false,
                            createdAtMillis = obj.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAccounts(list: List<LocalAccount>) {
        val array = JSONArray()
        for (a in list) {
            array.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("fullName", a.fullName)
                    put("email", a.email)
                    put("department", a.department)
                    put("createdAtMillis", a.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply()
    }

    private fun loadAllExams(): Map<String, List<Exam>> {
        val raw = prefs.getString(KEY_EXAMS_MAP, null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val acctId = keys.next()
                    val arr = root.optJSONArray(acctId) ?: continue
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id")
                            val title = obj.optString("title")
                            if (id.isBlank() || title.isBlank()) continue
                            add(
                                Exam(
                                    id = id,
                                    accountId = acctId,
                                    title = title,
                                    courseCode = obj.optString("courseCode"),
                                    subjectKey = obj.optString("subjectKey", SubjectCategory.GENERAL.key),
                                    examTimeMillis = obj.optLong("examTimeMillis", 0L),
                                    durationMinutes = obj.optInt("durationMinutes", 90),
                                    room = obj.optString("room"),
                                    seat = obj.optString("seat"),
                                    notes = obj.optString("notes"),
                                    remind3Days = obj.optBoolean("remind3Days", true),
                                    remind2Days = obj.optBoolean("remind2Days", true),
                                    remind1Day = obj.optBoolean("remind1Day", true),
                                    remind1Hour = obj.optBoolean("remind1Hour", true),
                                    completed = obj.optBoolean("completed", false),
                                    createdAtMillis = obj.optLong("createdAtMillis", 0L),
                                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                                )
                            )
                        }
                    }
                    put(acctId, list)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistExams(map: Map<String, List<Exam>>) {
        val root = JSONObject()
        for ((acctId, list) in map) {
            val arr = JSONArray()
            for (e in list) {
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("courseCode", e.courseCode)
                        put("subjectKey", e.subjectKey)
                        put("examTimeMillis", e.examTimeMillis)
                        put("durationMinutes", e.durationMinutes)
                        put("room", e.room)
                        put("seat", e.seat)
                        put("notes", e.notes)
                        put("remind3Days", e.remind3Days)
                        put("remind2Days", e.remind2Days)
                        put("remind1Day", e.remind1Day)
                        put("remind1Hour", e.remind1Hour)
                        put("completed", e.completed)
                        put("createdAtMillis", e.createdAtMillis)
                        put("updatedAtMillis", e.updatedAtMillis)
                    }
                )
            }
            root.put(acctId, arr)
        }
        prefs.edit().putString(KEY_EXAMS_MAP, root.toString()).apply()
    }

    private fun loadAllUserPreferences(): Map<String, UserPreferences> {
        val raw = prefs.getString(KEY_PREFS_MAP, null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val acctId = keys.next()
                    val obj = root.optJSONObject(acctId) ?: continue
                    put(
                        acctId,
                        UserPreferences(
                            accountId = acctId,
                            defaultRemind3Days = obj.optBoolean("d3", true),
                            defaultRemind2Days = obj.optBoolean("d2", true),
                            defaultRemind1Day = obj.optBoolean("d1", true),
                            defaultRemind1Hour = obj.optBoolean("h1", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistUserPreferences(map: Map<String, UserPreferences>) {
        val root = JSONObject()
        for ((acctId, p) in map) {
            if (acctId == DEMO_ACCOUNT.id) continue
            root.put(
                acctId,
                JSONObject().apply {
                    put("d3", p.defaultRemind3Days)
                    put("d2", p.defaultRemind2Days)
                    put("d1", p.defaultRemind1Day)
                    put("h1", p.defaultRemind1Hour)
                }
            )
        }
        prefs.edit().putString(KEY_PREFS_MAP, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "exam_reminder_local_store"
        private const val KEY_ACCOUNTS = "accounts_json"
        private const val KEY_ACTIVE_ACCOUNT_ID = "active_account_id"
        private const val KEY_EXAMS_MAP = "exams_by_account_json"
        private const val KEY_PREFS_MAP = "prefs_by_account_json"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_PALETTE = "accent_palette"
        private const val KEY_SEEN_INTROS = "seen_page_intros"

        val DEMO_ACCOUNT = LocalAccount(
            id = "demo_local_user",
            fullName = "Demo Student",
            email = "demo@preview.local",
            department = "Interactive UI Preview",
            isDemo = true
        )

        private fun seedDemoExams(uid: String): List<Exam> {
            val now = System.currentTimeMillis()
            val hour = TimeUnit.HOURS.toMillis(1)
            val minute = TimeUnit.MINUTES.toMillis(1)
            val day = TimeUnit.DAYS.toMillis(1)

            return listOf(
                Exam(
                    id = "demo_calculus",
                    accountId = uid,
                    title = "Calculus II Midterm",
                    courseCode = "MATH-204",
                    subjectKey = SubjectCategory.MATH.key,
                    examTimeMillis = now + 2 * hour + 18 * minute,
                    durationMinutes = 90,
                    room = "Science Hall 204",
                    seat = "B-14",
                    notes = "Focus on integration by parts, Taylor series, and convergence tests. Bring approved calculator & student ID.",
                    remind3Days = true, remind2Days = true, remind1Day = true, remind1Hour = true
                ),
                Exam(
                    id = "demo_algorithms",
                    accountId = uid,
                    title = "Data Structures & Algorithms",
                    courseCode = "CS-301",
                    subjectKey = SubjectCategory.CS.key,
                    examTimeMillis = now + day + 16 * hour,
                    durationMinutes = 120,
                    room = "Engineering Lab 3",
                    seat = "Desk 22",
                    notes = "Review BFS/DFS, Dijkstra's shortest path, dynamic programming, and balanced binary trees.",
                    remind3Days = true, remind2Days = true, remind1Day = true, remind1Hour = true
                ),
                Exam(
                    id = "demo_chemistry",
                    accountId = uid,
                    title = "Organic Chemistry Practical",
                    courseCode = "CHEM-210",
                    subjectKey = SubjectCategory.SCIENCE.key,
                    examTimeMillis = now + 2 * day + 11 * hour,
                    durationMinutes = 120,
                    room = "Chem Wing B-102",
                    seat = "Bench 7",
                    notes = "Pack lab coat, safety goggles, and signed pre-lab notebook. Revise reaction mechanisms ch. 6–9.",
                    remind3Days = true, remind2Days = true, remind1Day = true, remind1Hour = true
                ),
                Exam(
                    id = "demo_history",
                    accountId = uid,
                    title = "Modern World History Final",
                    courseCode = "HIST-105",
                    subjectKey = SubjectCategory.HUMANITIES.key,
                    examTimeMillis = now + 5 * day + 4 * hour,
                    durationMinutes = 180,
                    room = "Auditorium West",
                    seat = "Row F · 9",
                    notes = "Prepare essay outlines for 20th-century treaties, economic shifts, and primary source prompts.",
                    remind3Days = true, remind2Days = true, remind1Day = true, remind1Hour = true
                ),
                Exam(
                    id = "demo_law",
                    accountId = uid,
                    title = "Business & Contract Law Quiz",
                    courseCode = "LAW-112",
                    subjectKey = SubjectCategory.LAW.key,
                    examTimeMillis = now - 2 * day,
                    durationMinutes = 60,
                    room = "Room 110",
                    seat = "A-04",
                    notes = "Completed — offer, acceptance, consideration, and remedies.",
                    completed = true
                )
            )
        }
    }
}
