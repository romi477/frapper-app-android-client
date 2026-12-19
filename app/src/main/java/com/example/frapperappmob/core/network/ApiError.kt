package com.example.frapperappmob.core.network

import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

sealed interface ApiError {
    data object Unauthorized : ApiError
    data object NotFound : ApiError
    /** A 4xx with a `detail` message, usually 422. */
    data class Validation(val message: String, val code: Int = 422) : ApiError
    data class Http(val code: Int) : ApiError
    data object Network : ApiError
}

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** Runs an API call and turns every failure into an [ApiError]. Cancellation still propagates. */
suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(block())
} catch (e: HttpException) {
    ApiResult.Failure(e.toApiError())
} catch (e: IOException) {
    ApiResult.Failure(ApiError.Network)
} catch (e: SerializationException) {
    // A body that is not Frapper JSON usually means the URL points at another server.
    ApiResult.Failure(ApiError.Network)
}

private fun HttpException.toApiError(): ApiError {
    val code = code()
    return when {
        code == 401 -> ApiError.Unauthorized
        code == 404 -> ApiError.NotFound
        code in 400..499 -> parseErrorDetail(response()?.errorBody()?.string())
            ?.let { ApiError.Validation(it, code) } ?: ApiError.Http(code)
        else -> ApiError.Http(code)
    }
}

/** FastAPI `detail` is either a string or a list of `{ msg }`; returns the first message. */
internal fun parseErrorDetail(body: String?): String? {
    if (body.isNullOrBlank()) return null
    val detail = runCatching { Json.parseToJsonElement(body).jsonObject["detail"] }.getOrNull()
    return when (detail) {
        is JsonPrimitive -> detail.content.takeIf { detail.isString }
        is JsonArray -> (detail.firstOrNull() as? JsonObject)?.get("msg")?.jsonPrimitive?.content
        else -> null
    }?.takeIf { it.isNotBlank() }
}
