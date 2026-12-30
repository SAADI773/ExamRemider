package com.example.data.supabase

import com.example.BuildConfig
import com.example.security.SecurityValidators
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Reads Supabase project configuration injected from AI Studio Secrets via BuildConfig.
 * Gracefully reports unconfigured when placeholders or empty strings are present.
 */
object SupabaseConfig {
    private val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val rawAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val baseHttpUrl: HttpUrl?
        get() {
            val candidate = rawUrl
            if (candidate.isEmpty() || candidate.contains("YOUR_SUPABASE", ignoreCase = true)) {
                return null
            }
            val parsed = candidate.toHttpUrlOrNull() ?: return null
            // Enforce public HTTPS only; reject userinfo, loopback, link-local, and private IPs
            if (!SecurityValidators.isSafePublicHttpsHttpUrl(parsed)) return null
            return parsed
        }

    val anonKey: String
        get() {
            val key = rawAnonKey
            if (key.isEmpty() || key.contains("YOUR_SUPABASE", ignoreCase = true)) return ""
            return key
        }

    val isConfigured: Boolean
        get() = baseHttpUrl != null && anonKey.isNotEmpty()
}
