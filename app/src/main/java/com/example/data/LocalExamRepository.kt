package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.supabase.SupabaseClient
import com.example.data.supabase.SupabaseSession
import com.example.security.SecureSessionStorage
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface SyncStatus {
    data object LocalOnly : SyncStatus
    data object Ready : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val lastSyncedAtMillis: Long) : SyncStatus
    data class Error(val message: String) : SyncStatus
}

/**
 * Local-first + Supabase cloud-backed repository.
 * SharedPreferences acts as an instant offline cache; when SUPABASE_URL and SUPABASE_ANON_KEY
 * are configured via AI Studio Secrets, cloud-backed accounts authenticate via Supabase Auth
 * and sync exams & preferences with Postgres + Row Level Security.
 */
class LocalExamRepository(
    context: Context,
    private val supabase: SupabaseClient = SupabaseClient()
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureSessionStorage = SecureSessionStorage(context.applicationContext)
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isSupabaseConfigured: Boolean
        get() = supabase.isConfigured

    private val _supabaseSession = MutableStateFlow(loadSupabaseSession())
    private val _syncStatus = MutableStateFlow<SyncStatus>(
        if (!supabase.isConfigured) SyncStatus.LocalOnly
        else if (_supabaseSession.value != null) SyncStatus.Ready
        else SyncStatus.LocalOnly
    )
    val syncStatus = _syncStatus.asStateFlow()

    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: Flow<List<LocalAccount>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow(resolveInitialActiveAccount())
    val activeAccount = _activeAccount.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(safeGetString(KEY_THEME_MODE)))
    val themeMode = _themeMode.asStateFlow()

    private val _accentPalette = MutableStateFlow(
        AppAccentPalette.fromKey(safeGetString(KEY_ACCENT_PALETTE))
    )
    val accentPalette = _accentPalette.asStateFlow()

    private val _seenIntros = MutableStateFlow(loadSeenIntros())
    val seenIntros = _seenIntros.asStateFlow()

    private val _catCompanionEnabled = MutableStateFlow(
        try {
            prefs.getBoolean(KEY_CAT_COMPANION_ENABLED, true)
        } catch (_: Exception) {
            true
        }
    )
    val catCompanionEnabled = _catCompanionEnabled.asStateFlow()

    private val _examsByAccount = MutableStateFlow(loadAllExams())
    private val _prefsByAccount = MutableStateFlow(loadAllUserPreferences())

    private fun safeGetString(key: String): String? = try {
        prefs.getString(key, null)
    } catch (_: Exception) {
        null
    }

    private fun resolveInitialActiveAccount(): LocalAccount? {
        val activeId = safeGetString(KEY_ACTIVE_ACCOUNT_ID) ?: return null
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

        val fallbackSlug = cleanName.lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .ifBlank { "student_${UUID.randomUUID().toString().take(4)}" }
        val account = LocalAccount(
            id = "acct_${UUID.randomUUID().toString().take(10)}",
            fullName = cleanName.take(60),
            email = cleanEmail.ifEmpty { "$fallbackSlug@local.study" },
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
        val session = _supabaseSession.value
        if (session != null && supabase.isConfigured) {
            syncScope.launch { supabase.signOut(session.accessToken) }
        }
        clearSupabaseSession()
        if (current?.isDemo == true) {
            val cleaned = _examsByAccount.value.toMutableMap()
            cleaned.remove(DEMO_ACCOUNT.id)
            _examsByAccount.value = cleaned
        }
        _syncStatus.value = SyncStatus.LocalOnly
        prefs.edit().remove(KEY_ACTIVE_ACCOUNT_ID).apply()
        _activeAccount.value = null
    }

    suspend fun checkSupabaseConnection(): Result<String> = supabase.checkConnection()

    suspend fun signUpWithSupabase(
        fullName: String,
        email: String,
        password: String,
        department: String
    ): Result<Boolean> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (!cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        val res = supabase.signUp(cleanEmail, password, cleanName, department)
        return res.map { session ->
            if (session == null) {
                false // Email confirmation required
            } else {
                activateSupabaseSession(session)
                syncWithSupabase()
                true
            }
        }
    }

    suspend fun signInWithSupabase(
        email: String,
        password: String
    ): Result<LocalAccount> {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }
        return supabase.signIn(cleanEmail, password).map { session ->
            val account = activateSupabaseSession(session)
            syncWithSupabase()
            account
        }
    }

    suspend fun syncWithSupabase(): Result<Int> {
        if (!supabase.isConfigured) {
            _syncStatus.value = SyncStatus.LocalOnly
            return Result.failure(IllegalStateException("Add SUPABASE_URL and SUPABASE_ANON_KEY in Secrets first."))
        }
        val currentAccount = _activeAccount.value
        if (currentAccount == null || !currentAccount.isCloudBacked) {
            _syncStatus.value = SyncStatus.LocalOnly
            return Result.failure(IllegalStateException("Sign in with a Supabase cloud account to sync."))
        }

        _syncStatus.value = SyncStatus.Syncing
        val validSession = ensureFreshSession()
            .getOrElse { err ->
                _syncStatus.value = SyncStatus.Error(err.message ?: "Session expired")
                return Result.failure(err)
            }

        val userId = validSession.userId
        val remoteExams = supabase.fetchExams(validSession.accessToken, userId)
            .getOrElse { err ->
                _syncStatus.value = SyncStatus.Error(err.message ?: "Unable to fetch exams")
                return Result.failure(err)
            }

        // Merge local cache and remote rows using latest updatedAtMillis
        val localList = _examsByAccount.value[userId].orEmpty()
        val remoteById = remoteExams.associateBy { it.id }
        val localById = localList.associateBy { it.id }
        val allIds = (remoteById.keys + localById.keys)

        val merged = mutableListOf<Exam>()
        val toPush = mutableListOf<Exam>()
        for (id in allIds) {
            val local = localById[id]
            val remote = remoteById[id]
            when {
                local != null && remote == null -> {
                    merged.add(local)
                    toPush.add(local)
                }
                remote != null && local == null -> {
                    merged.add(remote)
                }
                local != null && remote != null -> {
                    if (local.updatedAtMillis > remote.updatedAtMillis) {
                        merged.add(local)
                        toPush.add(local)
                    } else {
                        merged.add(remote)
                    }
                }
            }
        }

        for (exam in toPush) {
            supabase.upsertExam(validSession.accessToken, userId, exam)
        }

        val updatedMap = _examsByAccount.value.toMutableMap()
        updatedMap[userId] = merged
        _examsByAccount.value = updatedMap
        persistExams(updatedMap.filterKeys { it != DEMO_ACCOUNT.id })

        // Sync preferences + theme
        supabase.fetchPreferences(validSession.accessToken, userId).onSuccess { remotePrefs ->
            if (remotePrefs != null) {
                val prefsMap = _prefsByAccount.value.toMutableMap()
                prefsMap[userId] = remotePrefs.prefs
                _prefsByAccount.value = prefsMap
                persistUserPreferences(prefsMap)
                _themeMode.value = remotePrefs.themeMode
                _accentPalette.value = remotePrefs.accentPalette
                prefs.edit()
                    .putString(KEY_THEME_MODE, remotePrefs.themeMode.key)
                    .putString(KEY_ACCENT_PALETTE, remotePrefs.accentPalette.key)
                    .apply()
            } else {
                val localPrefs = _prefsByAccount.value[userId] ?: UserPreferences(accountId = userId)
                supabase.upsertPreferences(
                    validSession.accessToken,
                    userId,
                    localPrefs,
                    _themeMode.value,
                    _accentPalette.value
                )
            }
        }

        _syncStatus.value = SyncStatus.Synced(System.currentTimeMillis())
        return Result.success(merged.size)
    }

    private fun activateSupabaseSession(session: SupabaseSession): LocalAccount {
        saveSupabaseSession(session)
        val cloudAccount = session.toLocalAccount()
        val others = _accounts.value.filterNot { it.id == cloudAccount.id }
        val updated = others + cloudAccount
        _accounts.value = updated
        saveAccounts(updated)
        setActiveAccount(cloudAccount)
        _syncStatus.value = SyncStatus.Ready
        return cloudAccount
    }

    private suspend fun ensureFreshSession(): Result<SupabaseSession> {
        val session = _supabaseSession.value
            ?: return Result.failure(IllegalStateException("No active Supabase session."))
        if (!session.isExpiredOrNearExpiry) return Result.success(session)
        return supabase.refreshSession(session.refreshToken).onSuccess { refreshed ->
            saveSupabaseSession(refreshed)
        }
    }

    private fun mirrorExamAsync(accountId: String, exam: Exam) {
        if (!supabase.isConfigured || accountId == DEMO_ACCOUNT.id) return
        if (_activeAccount.value?.isCloudBacked != true || _activeAccount.value?.id != accountId) return
        syncScope.launch {
            val session = ensureFreshSession().getOrNull() ?: return@launch
            supabase.upsertExam(session.accessToken, session.userId, exam)
                .onSuccess { _syncStatus.value = SyncStatus.Synced(System.currentTimeMillis()) }
                .onFailure { _syncStatus.value = SyncStatus.Error(it.message ?: "Sync pending") }
        }
    }

    private fun deleteExamRemoteAsync(accountId: String, examId: String) {
        if (!supabase.isConfigured || accountId == DEMO_ACCOUNT.id) return
        if (_activeAccount.value?.isCloudBacked != true || _activeAccount.value?.id != accountId) return
        syncScope.launch {
            val session = ensureFreshSession().getOrNull() ?: return@launch
            supabase.deleteExam(session.accessToken, session.userId, examId)
                .onSuccess { _syncStatus.value = SyncStatus.Synced(System.currentTimeMillis()) }
                .onFailure { _syncStatus.value = SyncStatus.Error(it.message ?: "Delete sync pending") }
        }
    }

    private fun mirrorPreferencesAsync(accountId: String) {
        if (!supabase.isConfigured || accountId == DEMO_ACCOUNT.id) return
        if (_activeAccount.value?.isCloudBacked != true || _activeAccount.value?.id != accountId) return
        val prefsSnapshot = _prefsByAccount.value[accountId] ?: UserPreferences(accountId = accountId)
        val themeSnapshot = _themeMode.value
        val paletteSnapshot = _accentPalette.value
        syncScope.launch {
            val session = ensureFreshSession().getOrNull() ?: return@launch
            supabase.upsertPreferences(
                session.accessToken,
                session.userId,
                prefsSnapshot,
                themeSnapshot,
                paletteSnapshot
            )
        }
    }

    private fun setActiveAccount(account: LocalAccount) {
        prefs.edit().putString(KEY_ACTIVE_ACCOUNT_ID, account.id).apply()
        _activeAccount.value = account
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
        _activeAccount.value?.id?.let { mirrorPreferencesAsync(it) }
    }

    fun setAccentPalette(palette: AppAccentPalette) {
        _accentPalette.value = palette
        prefs.edit().putString(KEY_ACCENT_PALETTE, palette.key).apply()
        _activeAccount.value?.id?.let { mirrorPreferencesAsync(it) }
    }

    fun markIntroSeen(intro: PageIntroId) {
        val updated = HashSet(_seenIntros.value).apply { add(intro.key) }
        _seenIntros.value = updated.toSet()
        prefs.edit().putStringSet(KEY_SEEN_INTROS, HashSet(updated)).apply()
    }

    fun skipAllIntros() {
        val all = PageIntroId.entries.map { it.key }.toHashSet()
        _seenIntros.value = all.toSet()
        prefs.edit().putStringSet(KEY_SEEN_INTROS, HashSet(all)).apply()
    }

    fun resetAllIntros() {
        _seenIntros.value = emptySet()
        prefs.edit().remove(KEY_SEEN_INTROS).apply()
    }

    fun setCatCompanionEnabled(enabled: Boolean) {
        _catCompanionEnabled.value = enabled
        prefs.edit().putBoolean(KEY_CAT_COMPANION_ENABLED, enabled).apply()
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
        mirrorExamAsync(accountId, created)
        return Result.success(id)
    }

    fun updateExam(accountId: String, exam: Exam): Result<Unit> {
        val trimmedTitle = exam.title.trim()
        if (trimmedTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter an exam title."))
        }
        val now = System.currentTimeMillis()
        var updatedExam: Exam? = null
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
                    ).also { updatedExam = it }
                } else existing
            }
        }
        updatedExam?.let { mirrorExamAsync(accountId, it) }
        return Result.success(Unit)
    }

    fun toggleReminderStage(
        accountId: String,
        examId: String,
        stage: ReminderStage,
        enabled: Boolean
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        var updatedExam: Exam? = null
        mutateAccountExams(accountId) { list ->
            list.map { exam ->
                if (exam.id == examId) {
                    exam.withStageEnabled(stage, enabled).copy(updatedAtMillis = now)
                        .also { updatedExam = it }
                } else exam
            }
        }
        updatedExam?.let { mirrorExamAsync(accountId, it) }
        return Result.success(Unit)
    }

    fun toggleCompleted(accountId: String, examId: String, completed: Boolean): Result<Unit> {
        val now = System.currentTimeMillis()
        var updatedExam: Exam? = null
        mutateAccountExams(accountId) { list ->
            list.map { exam ->
                if (exam.id == examId) {
                    exam.copy(completed = completed, updatedAtMillis = now)
                        .also { updatedExam = it }
                } else exam
            }
        }
        updatedExam?.let { mirrorExamAsync(accountId, it) }
        return Result.success(Unit)
    }

    fun deleteExam(accountId: String, examId: String): Result<Unit> {
        mutateAccountExams(accountId) { list -> list.filterNot { it.id == examId } }
        deleteExamRemoteAsync(accountId, examId)
        return Result.success(Unit)
    }

    fun restoreExam(accountId: String, exam: Exam): Result<Unit> {
        if (exam.id.isBlank() || exam.title.isBlank()) {
            return Result.failure(IllegalArgumentException("Cannot restore an invalid exam."))
        }
        val restored = exam.copy(accountId = accountId, updatedAtMillis = System.currentTimeMillis())
        mutateAccountExams(accountId) { list ->
            if (list.any { it.id == restored.id }) list else list + restored
        }
        mirrorExamAsync(accountId, restored)
        return Result.success(Unit)
    }

    fun restoreDemoExams(): Result<Int> {
        val updatedMap = _examsByAccount.value.toMutableMap()
        val seeded = seedDemoExams(DEMO_ACCOUNT.id)
        updatedMap[DEMO_ACCOUNT.id] = seeded
        _examsByAccount.value = updatedMap
        return Result.success(seeded.size)
    }

    fun saveDefaultPreferences(accountId: String, userPrefs: UserPreferences): Result<Unit> {
        val updated = _prefsByAccount.value.toMutableMap()
        updated[accountId] = userPrefs.copy(accountId = accountId)
        _prefsByAccount.value = updated
        if (accountId != DEMO_ACCOUNT.id) {
            persistUserPreferences(updated)
            mirrorPreferencesAsync(accountId)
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

    private fun loadSeenIntros(): Set<String> = try {
        prefs.getStringSet(KEY_SEEN_INTROS, emptySet())?.toSet() ?: emptySet()
    } catch (_: Exception) {
        emptySet()
    }

    private fun loadAccounts(): List<LocalAccount> {
        val raw = safeGetString(KEY_ACCOUNTS) ?: return emptyList()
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
                            isCloudBacked = obj.optBoolean("isCloudBacked", false),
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
                    put("isCloudBacked", a.isCloudBacked)
                    put("createdAtMillis", a.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply()
    }

    private fun loadSupabaseSession(): SupabaseSession? {
        // One-time migration: move any legacy plaintext token into encrypted storage and delete plaintext copy
        val legacyRaw = safeGetString(KEY_SUPABASE_SESSION)
        val raw = if (!legacyRaw.isNullOrBlank()) {
            secureSessionStorage.save(legacyRaw)
            prefs.edit().remove(KEY_SUPABASE_SESSION).apply()
            legacyRaw
        } else {
            secureSessionStorage.load()
        } ?: return null

        return try {
            val obj = JSONObject(raw)
            val userId = obj.optString("userId")
            val accessToken = obj.optString("accessToken")
            val refreshToken = obj.optString("refreshToken")
            if (userId.isBlank() || accessToken.isBlank() || refreshToken.isBlank()) return null
            SupabaseSession(
                userId = userId,
                email = obj.optString("email"),
                fullName = obj.optString("fullName"),
                department = obj.optString("department"),
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtMillis = obj.optLong("expiresAtMillis", 0L)
            )
        } catch (_: Exception) {
            secureSessionStorage.clear()
            null
        }
    }

    private fun saveSupabaseSession(session: SupabaseSession) {
        _supabaseSession.value = session
        val obj = JSONObject().apply {
            put("userId", session.userId)
            put("email", session.email)
            put("fullName", session.fullName)
            put("department", session.department)
            put("accessToken", session.accessToken)
            put("refreshToken", session.refreshToken)
            put("expiresAtMillis", session.expiresAtMillis)
        }
        secureSessionStorage.save(obj.toString())
        prefs.edit().remove(KEY_SUPABASE_SESSION).apply()
    }

    private fun clearSupabaseSession() {
        _supabaseSession.value = null
        secureSessionStorage.clear()
        prefs.edit().remove(KEY_SUPABASE_SESSION).apply()
    }

    private fun loadAllExams(): Map<String, List<Exam>> {
        val raw = safeGetString(KEY_EXAMS_MAP) ?: return emptyMap()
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
        val raw = safeGetString(KEY_PREFS_MAP) ?: return emptyMap()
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
        private const val KEY_CAT_COMPANION_ENABLED = "cat_companion_enabled"
        private const val KEY_SUPABASE_SESSION = "supabase_session_json"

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
                    id = "demo_economics",
                    accountId = uid,
                    title = "Macroeconomics Seminar Paper",
                    courseCode = "ECON-220",
                    subjectKey = SubjectCategory.BUSINESS.key,
                    examTimeMillis = now + 10 * day + 3 * hour,
                    durationMinutes = 120,
                    room = "Business Hall 308",
                    seat = "Desk 14",
                    notes = "Review fiscal vs. monetary policy case studies, inflation models, and GDP growth charts.",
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
