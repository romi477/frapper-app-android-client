package com.example.frapperappmob.core.network

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

fun createOkHttpClient(current: () -> ApiConfig?): OkHttpClient = OkHttpClient.Builder()
    .addInterceptor(BaseUrlInterceptor(current))
    .addInterceptor(BasicAuthInterceptor(current))
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

fun createRetrofit(client: OkHttpClient, baseUrl: String = PLACEHOLDER_BASE_URL): Retrofit =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(ApiJson.asConverterFactory("application/json".toMediaType()))
        .build()
