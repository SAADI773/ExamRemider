package com.example.security

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Shared input, URL, and identifier validation helpers used across cloud sync,
 * deep-link routing, study material links, and alarm broadcasts.
 */
object SecurityValidators {
    private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,80}$")
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    /** Ensures IDs passed into routes, deep links, and PostgREST filters contain only safe characters. */
    fun isSafeIdentifier(value: String?): Boolean =
        !value.isNullOrBlank() && SAFE_ID_REGEX.matches(value)

    /**
     * Validates an external study material link:
     * - strictly requires HTTPS
     * - requires a non-blank host
     * - blocks embedded credentials (user:pass@host)
     * - blocks loopback, link-local, and private network hosts
     */
    fun isSafeExternalHttpsUrl(rawUrl: String?): Boolean {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isEmpty() || candidate.length > 500) return false
        if (candidate.any { it.isISOControl() }) return false
        val parsed = candidate.toHttpUrlOrNull() ?: return false
        return isSafePublicHttpsHttpUrl(parsed)
    }

    /**
     * Validates a parsed HTTPS endpoint (used for both Supabase base URL and external links).
     */
    fun isSafePublicHttpsHttpUrl(parsed: HttpUrl): Boolean {
        if (parsed.scheme != "https") return false
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
        val host = parsed.host.trim().lowercase().trim('[', ']')
        if (host.isBlank()) return false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return false
        if (host == "::1" || host == "0:0:0:0:0:0:0:1" || host == "::") return false
        if (host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) return false

        val ipv4Match = IPV4_REGEX.matchEntire(host)
        if (ipv4Match != null) {
            val octets = ipv4Match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size != 4 || octets.any { it !in 0..255 }) return false
            val (a, b) = octets[0] to octets[1]
            if (a == 0 || a == 10 || a == 127) return false
            if (a == 169 && b == 254) return false // Link-local / cloud metadata
            if (a == 172 && b in 16..31) return false // RFC 1918
            if (a == 192 && b == 168) return false // RFC 1918
        }
        return true
    }

    /** Strips control characters and caps length for untrusted server error text shown in UI. */
    fun sanitizeDisplayText(raw: String?, maxLength: Int = 200): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLength)
    }
}
