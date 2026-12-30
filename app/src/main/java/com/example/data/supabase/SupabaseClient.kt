package com.example.data.supabase

import com.example.data.Exam
import com.example.data.LocalAccount
import com.example.data.SubjectCategory
import com.example.data.UserPreferences
import com.example.security.SecurityValidators
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseSession(
    val userId: String,
    val email: String,
    val fullName: String,
    val department: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long
) {
    val isExpiredOrNearExpiry: Boolean
        get() = System.currentTimeMillis() >= (expiresAtMillis - 60_000L)

    fun toLocalAccount(): LocalAccount = LocalAccount(
        id = userId,
        fullName = fullName.ifBlank { email.substringBefore("@").ifBlank { "Student" } },
        email = email,
        department = department,
        isDemo = false,
        isCloudBacked = true
    )
}

data class RemotePreferences(
    val prefs: UserPreferences,
    val themeMode: ThemeMode,
    val accentPalette: AppAccentPalette
)

/**
 * Lightweight HTTPS client for Supabase Auth (GoTrue) and PostgREST APIs.
 * Uses only the publishable anon key + per-user Bearer JWT protected by Row Level Security.
 * Never logs credentials, passwords, or tokens.
 */
class SupabaseClient(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    private fun jsonBody(json: JSONObject) =
        json.toString().toRequestBody(JSON_MEDIA_TYPE)

    private fun requireBaseUrl() = SupabaseConfig.baseHttpUrl
        ?: throw IllegalStateException("Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in Secrets.")

    private fun requireAnonKey(): String = SupabaseConfig.anonKey.takeIf { it.isNotEmpty() }
        ?: throw IllegalStateException("Supabase anon key is missing. Add SUPABASE_ANON_KEY in Secrets.")

    private fun Request.Builder.withSupabaseHeaders(accessToken: String? = null): Request.Builder {
        header("apikey", requireAnonKey())
        header("Accept", "application/json")
        if (!accessToken.isNullOrBlank()) {
            header("Authorization", "Bearer $accessToken")
        }
        return this
    }

    suspend fun checkConnection(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("auth/v1/settings")
                .build()
            val req = Request.Builder()
                .url(url)
                .get()
                .withSupabaseHeaders()
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    throw IllegalStateException("Supabase returned HTTP ${res.code}: ${extractErrorMessage(res.body?.string())}")
                }
                "Connected to Supabase (${url.host})"
            }
        }
    }

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        department: String
    ): Result<SupabaseSession?> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("auth/v1/signup")
                .build()
            val payload = JSONObject().apply {
                put("email", email.trim().lowercase())
                put("password", password)
                put(
                    "data",
                    JSONObject().apply {
                        put("full_name", fullName.trim().take(60))
                        put("department", department.trim().take(60))
                    }
                )
            }
            val req = Request.Builder()
                .url(url)
                .post(jsonBody(payload))
                .withSupabaseHeaders()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Sign up failed (HTTP ${res.code})" })
                }
                // Returns null if email confirmation is required by the Supabase project
                parseSession(raw, fallbackName = fullName, fallbackDept = department)
            }
        }
    }

    suspend fun signIn(
        email: String,
        password: String
    ): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("auth/v1/token")
                .addQueryParameter("grant_type", "password")
                .build()
            val payload = JSONObject().apply {
                put("email", email.trim().lowercase())
                put("password", password)
            }
            val req = Request.Builder()
                .url(url)
                .post(jsonBody(payload))
                .withSupabaseHeaders()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Invalid email or password" })
                }
                parseSession(raw) ?: throw IllegalStateException("Supabase returned an empty session.")
            }
        }
    }

    suspend fun refreshSession(refreshToken: String): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("auth/v1/token")
                .addQueryParameter("grant_type", "refresh_token")
                .build()
            val payload = JSONObject().apply {
                put("refresh_token", refreshToken)
            }
            val req = Request.Builder()
                .url(url)
                .post(jsonBody(payload))
                .withSupabaseHeaders()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Session expired. Please sign in again." })
                }
                parseSession(raw) ?: throw IllegalStateException("Unable to refresh session.")
            }
        }
    }

    suspend fun signOut(accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("auth/v1/logout")
                .build()
            val req = Request.Builder()
                .url(url)
                .post("{}".toRequestBody(JSON_MEDIA_TYPE))
                .withSupabaseHeaders(accessToken)
                .build()
            httpClient.newCall(req).execute().use { Unit }
        }
    }

    suspend fun fetchExams(accessToken: String, userId: String): Result<List<Exam>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(SecurityValidators.isSafeIdentifier(userId)) { "Invalid user identifier." }
                val url = requireBaseUrl().newBuilder()
                    .addPathSegments("rest/v1/exams")
                    .addQueryParameter("select", "*")
                    .addQueryParameter("user_id", "eq.$userId")
                    .addQueryParameter("order", "exam_time_millis.asc")
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .withSupabaseHeaders(accessToken)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Failed to load exams (HTTP ${res.code})" })
                    }
                    val arr = JSONArray(raw.ifBlank { "[]" })
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id")
                            val title = obj.optString("title")
                            if (id.isBlank() || title.isBlank()) continue
                            add(
                                Exam(
                                    id = id,
                                    accountId = userId,
                                    title = title,
                                    courseCode = obj.optString("course_code"),
                                    subjectKey = obj.optString("subject_key", SubjectCategory.GENERAL.key),
                                    examTimeMillis = obj.optLong("exam_time_millis", 0L),
                                    durationMinutes = obj.optInt("duration_minutes", 90).coerceAtLeast(1),
                                    room = obj.optString("room"),
                                    seat = obj.optString("seat"),
                                    notes = obj.optString("notes"),
                                    remind3Days = obj.optBoolean("remind_3_days", true),
                                    remind2Days = obj.optBoolean("remind_2_days", true),
                                    remind1Day = obj.optBoolean("remind_1_day", true),
                                    remind1Hour = obj.optBoolean("remind_1_hour", true),
                                    completed = obj.optBoolean("completed", false),
                                    createdAtMillis = obj.optLong("created_at_millis", System.currentTimeMillis()),
                                    updatedAtMillis = obj.optLong("updated_at_millis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun upsertExam(accessToken: String, userId: String, exam: Exam): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = requireBaseUrl().newBuilder()
                    .addPathSegments("rest/v1/exams")
                    .addQueryParameter("on_conflict", "id")
                    .build()
                val payload = JSONObject().apply {
                    put("id", exam.id)
                    put("user_id", userId)
                    put("title", exam.title.trim().take(80))
                    put("course_code", exam.courseCode.trim().take(24))
                    put("subject_key", exam.subjectKey)
                    put("exam_time_millis", exam.examTimeMillis)
                    put("duration_minutes", exam.durationMinutes.coerceIn(1, 1440))
                    put("room", exam.room.trim().take(80))
                    put("seat", exam.seat.trim().take(32))
                    put("notes", exam.notes.trim().take(500))
                    put("remind_3_days", exam.remind3Days)
                    put("remind_2_days", exam.remind2Days)
                    put("remind_1_day", exam.remind1Day)
                    put("remind_1_hour", exam.remind1Hour)
                    put("completed", exam.completed)
                    put("created_at_millis", exam.createdAtMillis)
                    put("updated_at_millis", exam.updatedAtMillis)
                }
                val req = Request.Builder()
                    .url(url)
                    .post(jsonBody(payload))
                    .withSupabaseHeaders(accessToken)
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        val raw = res.body?.string().orEmpty()
                        throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Failed to sync exam (HTTP ${res.code})" })
                    }
                }
            }
        }

    suspend fun deleteExam(accessToken: String, userId: String, examId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(SecurityValidators.isSafeIdentifier(userId)) { "Invalid user identifier." }
                require(SecurityValidators.isSafeIdentifier(examId)) { "Invalid exam identifier." }
                val url = requireBaseUrl().newBuilder()
                    .addPathSegments("rest/v1/exams")
                    .addQueryParameter("id", "eq.$examId")
                    .addQueryParameter("user_id", "eq.$userId")
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .delete()
                    .withSupabaseHeaders(accessToken)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        val raw = res.body?.string().orEmpty()
                        throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Failed to delete exam (HTTP ${res.code})" })
                    }
                }
            }
        }

    suspend fun fetchPreferences(accessToken: String, userId: String): Result<RemotePreferences?> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(SecurityValidators.isSafeIdentifier(userId)) { "Invalid user identifier." }
                val url = requireBaseUrl().newBuilder()
                    .addPathSegments("rest/v1/user_preferences")
                    .addQueryParameter("select", "*")
                    .addQueryParameter("user_id", "eq.$userId")
                    .addQueryParameter("limit", "1")
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .withSupabaseHeaders(accessToken)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Failed to load preferences (HTTP ${res.code})" })
                    }
                    val arr = JSONArray(raw.ifBlank { "[]" })
                    val obj = arr.optJSONObject(0) ?: return@use null
                    RemotePreferences(
                        prefs = UserPreferences(
                            accountId = userId,
                            defaultRemind3Days = obj.optBoolean("default_remind_3_days", true),
                            defaultRemind2Days = obj.optBoolean("default_remind_2_days", true),
                            defaultRemind1Day = obj.optBoolean("default_remind_1_day", true),
                            defaultRemind1Hour = obj.optBoolean("default_remind_1_hour", true)
                        ),
                        themeMode = ThemeMode.fromKey(obj.optString("theme_mode", "")),
                        accentPalette = AppAccentPalette.fromKey(obj.optString("accent_palette", ""))
                    )
                }
            }
        }

    suspend fun upsertPreferences(
        accessToken: String,
        userId: String,
        prefs: UserPreferences,
        themeMode: ThemeMode,
        accentPalette: AppAccentPalette
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = requireBaseUrl().newBuilder()
                .addPathSegments("rest/v1/user_preferences")
                .addQueryParameter("on_conflict", "user_id")
                .build()
            val payload = JSONObject().apply {
                put("user_id", userId)
                put("default_remind_3_days", prefs.defaultRemind3Days)
                put("default_remind_2_days", prefs.defaultRemind2Days)
                put("default_remind_1_day", prefs.defaultRemind1Day)
                put("default_remind_1_hour", prefs.defaultRemind1Hour)
                put("theme_mode", themeMode.key)
                put("accent_palette", accentPalette.key)
            }
            val req = Request.Builder()
                .url(url)
                .post(jsonBody(payload))
                .withSupabaseHeaders(accessToken)
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val raw = res.body?.string().orEmpty()
                    throw IllegalStateException(extractErrorMessage(raw).ifBlank { "Failed to sync preferences (HTTP ${res.code})" })
                }
            }
        }
    }

    private fun parseSession(
        raw: String,
        fallbackName: String = "",
        fallbackDept: String = ""
    ): SupabaseSession? {
        if (raw.isBlank()) return null
        val obj = JSONObject(raw)
        val accessToken = obj.optString("access_token")
        val refreshToken = obj.optString("refresh_token")
        if (accessToken.isBlank() || refreshToken.isBlank()) return null

        val userObj = obj.optJSONObject("user") ?: return null
        val userId = userObj.optString("id")
        if (userId.isBlank()) return null

        val email = userObj.optString("email")
        val meta = userObj.optJSONObject("user_metadata")
        val fullName = meta?.optString("full_name")?.takeIf { it.isNotBlank() } ?: fallbackName
        val department = meta?.optString("department")?.takeIf { it.isNotBlank() } ?: fallbackDept
        val expiresIn = obj.optLong("expires_in", 3600L).coerceAtLeast(60L)
        return SupabaseSession(
            userId = userId,
            email = email,
            fullName = fullName,
            department = department,
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L
        )
    }

    private fun extractErrorMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return try {
            val obj = JSONObject(raw)
            val msg = obj.optString("error_description")
                .ifBlank { obj.optString("msg") }
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("error") }
            SecurityValidators.sanitizeDisplayText(msg, maxLength = 200)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followSslRedirects(false)
            .retryOnConnectionFailure(true)
            .build()
    }
}
