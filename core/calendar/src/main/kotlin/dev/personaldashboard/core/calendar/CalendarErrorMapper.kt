package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.calendar.api.GoogleErrorEnvelope
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

/**
 * Turns Retrofit/OkHttp failures into [CalendarFailure]s. The raw message is read
 * only to extract Google's error reasons; user-facing text stays sanitised.
 */
class CalendarErrorMapper @Inject constructor(
    private val json: Json,
) {
    fun map(error: Throwable): CalendarFailure = when (error) {
        is HttpException -> fromHttp(error.code(), error.response()?.errorBody()?.string())
        is SerializationException -> CalendarFailure.MalformedResponse()
        is IOException -> CalendarFailure.NetworkUnavailable()
        else -> CalendarFailure.Unexpected()
    }

    private fun fromHttp(status: Int, body: String?): CalendarFailure {
        val reasons = reasonsOf(body)
        return when (status) {
            CalendarEndpoints.STATUS_UNAUTHORIZED -> CalendarFailure.Unauthorized()
            CalendarEndpoints.STATUS_FORBIDDEN -> when {
                isQuota(reasons) -> CalendarFailure.QuotaExceeded()
                isRateLimit(reasons) -> CalendarFailure.RateLimited()
                else -> CalendarFailure.Forbidden()
            }
            CalendarEndpoints.STATUS_NOT_FOUND,
            CalendarEndpoints.STATUS_GONE,
            -> CalendarFailure.NotFound()

            CalendarEndpoints.STATUS_CONFLICT,
            CalendarEndpoints.STATUS_PRECONDITION_FAILED,
            -> CalendarFailure.Conflict()

            CalendarEndpoints.STATUS_TOO_MANY_REQUESTS -> CalendarFailure.RateLimited()
            CalendarEndpoints.STATUS_UNPROCESSABLE_ENTITY -> CalendarFailure.MalformedResponse()
            in CalendarEndpoints.STATUS_SERVER_ERROR_MIN..CalendarEndpoints.STATUS_SERVER_ERROR_MAX ->
                CalendarFailure.ServerError()

            else -> CalendarFailure.Unexpected()
        }
    }

    private fun reasonsOf(body: String?): List<String> {
        if (body.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(GoogleErrorEnvelope.serializer(), body)
                .error?.errors?.mapNotNull { it.reason } ?: emptyList()
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    private fun isQuota(reasons: List<String>): Boolean =
        CalendarEndpoints.REASON_QUOTA_EXCEEDED in reasons

    private fun isRateLimit(reasons: List<String>): Boolean =
        CalendarEndpoints.REASON_RATE_LIMIT_EXCEEDED in reasons ||
            CalendarEndpoints.REASON_USER_RATE_LIMIT_EXCEEDED in reasons

    /**
     * The sync engine treats 410 and 412 as permanent rejections and 403 as
     * permanent even when it is only a rate limit. Translate those here so the
     * engine's conservative matrix produces the right outcome without editing
     * `:core:synchronization`.
     */
    fun toRemoteSyncException(error: Throwable): RemoteSyncException? = when (error) {
        is HttpException -> {
            val status = error.code()
            val translated = when (status) {
                CalendarEndpoints.STATUS_GONE -> CalendarEndpoints.STATUS_NOT_FOUND
                CalendarEndpoints.STATUS_PRECONDITION_FAILED -> CalendarEndpoints.STATUS_CONFLICT
                CalendarEndpoints.STATUS_FORBIDDEN -> {
                    val reasons = reasonsOf(error.response()?.errorBody()?.string())
                    if (isQuota(reasons) || isRateLimit(reasons)) {
                        CalendarEndpoints.STATUS_TOO_MANY_REQUESTS
                    } else {
                        status
                    }
                }
                else -> status
            }
            RemoteSyncException(translated, sanitised(status))
        }
        is SerializationException -> RemoteSyncException(
            CalendarEndpoints.STATUS_UNPROCESSABLE_ENTITY,
            "Google Calendar sent an unexpected response.",
        )
        else -> null
    }

    private fun sanitised(status: Int): String = when (status) {
        CalendarEndpoints.STATUS_UNAUTHORIZED -> "Calendar access was not authorised."
        CalendarEndpoints.STATUS_FORBIDDEN -> "This calendar cannot be modified."
        CalendarEndpoints.STATUS_NOT_FOUND,
        CalendarEndpoints.STATUS_GONE,
        -> "The calendar event no longer exists."
        CalendarEndpoints.STATUS_CONFLICT,
        CalendarEndpoints.STATUS_PRECONDITION_FAILED,
        -> "The calendar event changed on another device."
        CalendarEndpoints.STATUS_TOO_MANY_REQUESTS -> "Calendar request was rate limited."
        else -> "Calendar request failed with status $status."
    }
}
