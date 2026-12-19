package com.example.frapperappmob.core.network

import java.io.IOException
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/** Retrofit base URL; [BaseUrlInterceptor] swaps it for the configured server. */
const val PLACEHOLDER_BASE_URL = "https://frapper.invalid/"

/**
 * A request tagged with an [ApiConfig] (Retrofit `@Tag`) uses that config, e.g. to test
 * details that are not saved yet; other requests use the saved one.
 */
private fun Request.config(current: () -> ApiConfig?): ApiConfig =
    tag(ApiConfig::class.java) ?: current() ?: throw IOException("Server is not configured")

class BaseUrlInterceptor(private val current: () -> ApiConfig?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != PLACEHOLDER_BASE_URL.toHttpUrl().host) {
            return chain.proceed(request)
        }
        val base = request.config(current).baseUrl.toHttpUrl()
        val url = base.newBuilder()
            .apply { request.url.encodedPathSegments.forEach { addEncodedPathSegment(it) } }
            .encodedQuery(request.url.encodedQuery)
            .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }
}

class BasicAuthInterceptor(private val current: () -> ApiConfig?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val config = request.config(current)
        val header = Credentials.basic(config.username, config.password, Charsets.UTF_8)
        return chain.proceed(request.newBuilder().header("Authorization", header).build())
    }
}
