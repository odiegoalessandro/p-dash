package dev.personaldashboard.core.youtube

/**
 * Actionable YouTube failure. Permanent failures never retry; transient failures
 * are safe for the worker to retry with backoff. Carries no body, URL or token.
 */
sealed interface YouTubeFailure {
    /** The token is missing or expired; the user must authorize again. */
    data object Unauthorized : YouTubeFailure

    /** Daily quota exhausted; retrying cannot help until the quota resets. */
    data object QuotaExceeded : YouTubeFailure

    data class RateLimited(val retryAfterMillis: Long? = null) : YouTubeFailure

    /** Scope or permission problem; retrying cannot help. */
    data object Forbidden : YouTubeFailure

    /** The requested item is gone; callers drop it from the cache. */
    data object NotFound : YouTubeFailure

    data class ServerError(val statusCode: Int) : YouTubeFailure

    data object NetworkUnavailable : YouTubeFailure

    data object MalformedResponse : YouTubeFailure

    data class Unexpected(val statusCode: Int?) : YouTubeFailure
}

/** True when retrying later may succeed without user interaction. */
internal fun YouTubeFailure.isTransient(): Boolean =
    this is YouTubeFailure.RateLimited ||
        this is YouTubeFailure.ServerError ||
        this is YouTubeFailure.NetworkUnavailable
