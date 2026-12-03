package dev.personaldashboard.core.network

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Actionable classification of a failed integration call. Deliberately carries no
 * URL, header, token or server message, so it is safe to surface and log.
 */
sealed interface ApiFailure {
    data object Unauthorized : ApiFailure
    data object Forbidden : ApiFailure
    data object NotFound : ApiFailure
    data class RateLimited(val retryAfterMillis: Long?) : ApiFailure
    data class ServerError(val statusCode: Int) : ApiFailure
    data object Timeout : ApiFailure
    data object NetworkUnavailable : ApiFailure
    data object MalformedResponse : ApiFailure
    data class Unexpected(val statusCode: Int?) : ApiFailure

    companion object {
        fun fromHttpStatus(statusCode: Int, retryAfterMillis: Long? = null): ApiFailure =
            when (statusCode) {
                STATUS_UNAUTHORIZED -> Unauthorized
                STATUS_FORBIDDEN -> Forbidden
                STATUS_NOT_FOUND -> NotFound
                STATUS_REQUEST_TIMEOUT -> Timeout
                STATUS_TOO_MANY_REQUESTS -> RateLimited(retryAfterMillis)
                in STATUS_SERVER_ERROR_MIN..STATUS_SERVER_ERROR_MAX -> ServerError(statusCode)
                else -> Unexpected(statusCode)
            }
    }
}

fun Throwable.toApiFailure(): ApiFailure = when (this) {
    is HttpException -> ApiFailure.fromHttpStatus(code(), retryAfterMillis())
    is SocketTimeoutException -> ApiFailure.Timeout
    is SerializationException -> ApiFailure.MalformedResponse
    is IOException -> ApiFailure.NetworkUnavailable
    else -> ApiFailure.Unexpected(null)
}

private fun HttpException.retryAfterMillis(): Long? =
    response()?.headers()?.get(RETRY_AFTER_HEADER)?.trim()?.toLongOrNull()?.let { seconds ->
        (seconds * MILLIS_PER_SECOND).coerceAtLeast(0L)
    }

private const val STATUS_UNAUTHORIZED = 401
private const val STATUS_FORBIDDEN = 403
private const val STATUS_NOT_FOUND = 404
private const val STATUS_REQUEST_TIMEOUT = 408
private const val STATUS_TOO_MANY_REQUESTS = 429
private const val STATUS_SERVER_ERROR_MIN = 500
private const val STATUS_SERVER_ERROR_MAX = 599
private const val RETRY_AFTER_HEADER = "Retry-After"
private const val MILLIS_PER_SECOND = 1_000L
