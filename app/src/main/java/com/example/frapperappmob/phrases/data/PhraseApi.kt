package com.example.frapperappmob.phrases.data

import com.example.frapperappmob.core.network.ApiConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

/** Null query parameters are left out, so the server applies its defaults. */
interface PhraseApi {
    /** [config] overrides the saved connection details, e.g. to test new ones. */
    @GET("api/phrase/stats")
    suspend fun stats(@Tag config: ApiConfig? = null): StatsDto

    @GET("api/phrase/target-tag")
    suspend fun targetTag(@Query("lang") lang: String, @Query("tag") tag: String?): List<PhraseDto>

    @GET("api/phrase/fetch-tail")
    suspend fun fetchTail(
        @Query("lang") lang: String,
        @Query("tail") tail: Int?,
        @Query("count") count: Int?,
    ): List<PhraseDto>

    @GET("api/phrase/fetch-count")
    suspend fun fetchCount(@Query("lang") lang: String, @Query("count") count: Int?): List<PhraseDto>

    @GET("api/phrase/fetch-slice")
    suspend fun fetchSlice(
        @Query("lang") lang: String,
        @Query("since_id") sinceId: Int,
        @Query("count") count: Int?,
    ): List<PhraseDto>

    @GET("api/phrase/fetch-date")
    suspend fun fetchDate(@Query("lang") lang: String, @Query("date") date: String): List<PhraseDto>

    @GET("api/phrase/date-count")
    suspend fun dateCount(@Query("lang") lang: String, @Query("date") date: String): CountDto

    @GET("api/phrase/{id}")
    suspend fun byId(@Path("id") id: Int, @Query("lang") lang: String): List<PhraseDto>

    @POST("api/phrase/manual")
    suspend fun create(@Query("lang") lang: String, @Body body: PhraseUpdateDto): PhraseDto

    @PATCH("api/phrase/{id}")
    suspend fun update(@Path("id") id: Int, @Query("lang") lang: String, @Body body: PhraseUpdateDto): PhraseDto

    @DELETE("api/phrase/{id}")
    suspend fun delete(@Path("id") id: Int, @Query("lang") lang: String)
}

@Serializable
data class StatsDto(
    val pl: LangStatsDto,
    val en: LangStatsDto,
)

@Serializable
data class PhraseUpdateDto(
    val target: String,
    val translate: String,
    @SerialName("target_mask") val targetMask: String,
    @SerialName("translate_mask") val translateMask: String,
)

@Serializable
data class CountDto(val count: Int = 0)

@Serializable
data class LangStatsDto(
    val count: Int = 0,
    @SerialName("max_id") val maxId: Int = 0,
)

@Serializable
data class PhraseDto(
    val id: Int,
    val target: String = "",
    val translate: String = "",
    @SerialName("target_tag") val targetTag: String? = null,
    @SerialName("target_mask") val targetMask: String? = null,
    @SerialName("translate_mask") val translateMask: String? = null,
    @SerialName("message_date") val messageDate: String? = null,
)
