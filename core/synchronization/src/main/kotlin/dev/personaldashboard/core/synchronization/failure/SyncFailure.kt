package dev.personaldashboard.core.synchronization.failure

/** A stable, machine-readable reason for a failed synchronization attempt. */
enum class SyncFailureCode {
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    RATE_LIMITED,
    SERVER_ERROR,
    UNAUTHORIZED,
    REJECTED,
    NOT_FOUND,
    VALIDATION,
    DUPLICATE,
    AMBIGUOUS_CREATE,
    MISSING_REMOTE_ID,
    CONFLICT,
}

/**
 * The structured reason persisted in an outbox operation's `lastError`. The
 * code is the stable part; the detail is diagnostic context.
 */
data class SyncFailure(
    val code: SyncFailureCode,
    val detail: String,
    val statusCode: Int? = null,
) {
    fun toLastError(): String = buildString {
        append(code.name)
        statusCode?.let { append(" (").append(it).append(')') }
        append(": ").append(detail)
    }
}
