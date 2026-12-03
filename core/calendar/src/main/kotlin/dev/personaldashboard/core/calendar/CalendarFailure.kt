package dev.personaldashboard.core.calendar

/** Sanitised reasons a Calendar call can fail. Messages never carry tokens or raw bodies. */
sealed interface CalendarFailure {
    val message: String

    /** A request needed an access token the user has not granted or has revoked. */
    data class Unauthorized(
        override val message: String = "Calendar access was not authorised.",
    ) : CalendarFailure

    /** An authenticated user without permission for this calendar. */
    data class Forbidden(
        override val message: String = "This calendar cannot be modified.",
    ) : CalendarFailure

    /** The quota or per-user rate limit was exhausted. */
    data class RateLimited(
        override val message: String = "Calendar request was rate limited.",
        val retryAfterMillis: Long? = null,
    ) : CalendarFailure

    /** The project's daily quota is exhausted and retrying soon will not help. */
    data class QuotaExceeded(
        override val message: String = "Calendar quota is exhausted.",
    ) : CalendarFailure

    data class NotFound(
        override val message: String = "The calendar event no longer exists.",
    ) : CalendarFailure

    data class Conflict(
        override val message: String = "The calendar event changed on another device.",
    ) : CalendarFailure

    data class ServerError(
        override val message: String = "Google Calendar is temporarily unavailable.",
    ) : CalendarFailure

    data class NetworkUnavailable(
        override val message: String = "No network connection.",
    ) : CalendarFailure

    data class MalformedResponse(
        override val message: String = "Google Calendar sent an unexpected response.",
    ) : CalendarFailure

    data class Unexpected(
        override val message: String = "Calendar request failed.",
    ) : CalendarFailure

    /** Failures worth retrying on a later refresh. */
    fun isTransient(): Boolean = when (this) {
        is RateLimited, is ServerError, is NetworkUnavailable -> true
        else -> false
    }
}
