package dev.personaldashboard.core.tasks

/**
 * Actionable Tasks failure. Carries no body, URL or token, so it is safe to
 * expose to the UI and the background worker. Permanent failures never retry;
 * transient ones are retried with backoff.
 */
sealed interface TasksFailure {
    /** The token is missing or expired; the user must authorize again. */
    data object Unauthorized : TasksFailure

    /** Daily quota exhausted; retrying cannot help until the quota resets. */
    data object QuotaExceeded : TasksFailure

    data class RateLimited(val retryAfterMillis: Long? = null) : TasksFailure

    /** Scope or permission problem; retrying cannot help. */
    data object Forbidden : TasksFailure

    /** The requested list or task is gone; callers drop it from the cache. */
    data object NotFound : TasksFailure

    data class ServerError(val statusCode: Int) : TasksFailure

    data object NetworkUnavailable : TasksFailure

    data object MalformedResponse : TasksFailure

    data class Unexpected(val statusCode: Int?) : TasksFailure
}

/** True when retrying later may succeed without user interaction. */
internal fun TasksFailure.isTransient(): Boolean =
    this is TasksFailure.RateLimited ||
        this is TasksFailure.ServerError ||
        this is TasksFailure.NetworkUnavailable
