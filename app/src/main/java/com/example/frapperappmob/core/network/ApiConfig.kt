package com.example.frapperappmob.core.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Connection details for the Frapper API. [baseUrl] is already normalized. */
data class ApiConfig(
    val baseUrl: String,
    val username: String,
    val password: String,
) {
    // Keep the password out of logs and crash reports.
    override fun toString() = "ApiConfig(baseUrl=$baseUrl, username=$username)"
}

/**
 * Trims the input, requires an `https://` URL with a host and drops trailing slashes.
 * Returns null for anything else, `http://` included.
 */
fun normalizeBaseUrl(input: String): String? {
    val trimmed = input.trim().trimEnd('/')
    if (!trimmed.startsWith("https://", ignoreCase = true)) return null
    val url = trimmed.toHttpUrlOrNull() ?: return null
    if (url.host.isEmpty() || url.query != null || url.fragment != null) return null
    return "https://" + trimmed.substring("https://".length)
}
