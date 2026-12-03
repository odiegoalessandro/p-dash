package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.youtube.api.GoogleErrorEnvelope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Classifies a failed call. The Google error envelope is parsed only to read the
 * documented reason codes; message text and response bodies are never logged or
 * retained.
 */
internal class YouTubeErrorMapper @Inject constructor(
    private val json: Json,
) {
    fun map(error: Throwable): YouTubeFailure = when (error) {
        is HttpException -> mapHttp(error)
        is SerializationException -> YouTubeFailure.MalformedResponse
        is SocketTimeoutException, is IOException -> YouTubeFailure.NetworkUnavailable
        else -> YouTubeFailure.Unexpected(null)
    }

    private fun mapHttp(error: HttpException): YouTubeFailure {
        val code = error.code()
        return when {
            code == STATUS_UNAUTHORIZED -> YouTubeFailure.Unauthorized
            code == STATUS_FORBIDDEN -> mapForbidden(error)
            code == STATUS_NOT_FOUND -> YouTubeFailure.NotFound
            code == STATUS_TOO_MANY_REQUESTS -> YouTubeFailure.RateLimited(retryAfterMillis(error))
            code in STATUS_SERVER_ERROR_MIN..STATUS_SERVER_ERROR_MAX -> YouTubeFailure.ServerError(code)
            else -> YouTubeFailure.Unexpected(code)
        }
    }

    private fun mapForbidden(error: HttpException): YouTubeFailure = when (error.errorReason()) {
        REASON_QUOTA_EXCEEDED -> YouTubeFailure.QuotaExceeded
        REASON_RATE_LIMIT_EXCEEDED, REASON_USER_RATE_LIMIT_EXCEEDED ->
            YouTubeFailure.RateLimited(retryAfterMillis(error))
        else -> YouTubeFailure.Forbidden
    }

    private fun HttpException.errorReason(): String? {
        val body = response()?.errorBody()?.string() ?: return null
        val envelope = runCatching {
            json.decodeFromString<GoogleErrorEnvelope>(body)
        }.getOrNull() ?: return null
        val details = envelope.error?.errors.orEmpty()
        return details.firstOrNull { it.reason == REASON_QUOTA_EXCEEDED }?.reason
            ?: details.firstOrNull { it.domain == DOMAIN_YOUTUBE_QUOTA }?.reason
            ?: details.firstOrNull()?.reason
    }

    private fun retryAfterMillis(error: HttpException): Long? =
        error.response()?.headers()?.get(RETRY_AFTER_HEADER)?.trim()?.toLongOrNull()
            ?.let { seconds -> (seconds * MILLIS_PER_SECOND).coerceAtLeast(0L) }

    private companion object {
        const val STATUS_UNAUTHORIZED = 401
        const val STATUS_FORBIDDEN = 403
        const val STATUS_NOT_FOUND = 404
        const val STATUS_TOO_MANY_REQUESTS = 429
        const val STATUS_SERVER_ERROR_MIN = 500
        const val STATUS_SERVER_ERROR_MAX = 599
        const val RETRY_AFTER_HEADER = "Retry-After"
        const val MILLIS_PER_SECOND = 1_000L
        const val DOMAIN_YOUTUBE_QUOTA = "youtube.quota"
        const val REASON_QUOTA_EXCEEDED = "quotaExceeded"
        const val REASON_RATE_LIMIT_EXCEEDED = "rateLimitExceeded"
        const val REASON_USER_RATE_LIMIT_EXCEEDED = "userRateLimitExceeded"
    }
}

/** Internal signal that wraps a classified failure so refresh can return it typed. */
internal class YouTubeRemoteFailure(
    val failure: YouTubeFailure,
) : RuntimeException()
