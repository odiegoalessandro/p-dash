package dev.personaldashboard.core.tasks.error

import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.api.GoogleErrorEnvelope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Classifies a failed Google Tasks call. The Google error envelope is parsed only
 * to read the documented reason codes; message text and response bodies are never
 * logged or retained. A 403 with a quota reason is reported as [TasksFailure.QuotaExceeded]
 * so the UI can tell the user to wait instead of suggesting a retry.
 */
internal class TasksErrorMapper @Inject constructor(
    private val json: Json,
) {
    fun map(error: Throwable): TasksFailure = when (error) {
        is HttpException -> mapHttp(error)
        is SerializationException -> TasksFailure.MalformedResponse
        is SocketTimeoutException, is IOException -> TasksFailure.NetworkUnavailable
        else -> TasksFailure.Unexpected(null)
    }

    private fun mapHttp(error: HttpException): TasksFailure {
        val code = error.code()
        return when {
            code == TasksEndpoints.STATUS_UNAUTHORIZED -> TasksFailure.Unauthorized
            code == TasksEndpoints.STATUS_FORBIDDEN -> mapForbidden(error)
            code == TasksEndpoints.STATUS_NOT_FOUND -> TasksFailure.NotFound
            code == TasksEndpoints.STATUS_TOO_MANY_REQUESTS -> TasksFailure.RateLimited(retryAfterMillis(error))
            code in TasksEndpoints.STATUS_SERVER_ERROR_MIN..TasksEndpoints.STATUS_SERVER_ERROR_MAX ->
                TasksFailure.ServerError(code)
            else -> TasksFailure.Unexpected(code)
        }
    }

    private fun mapForbidden(error: HttpException): TasksFailure = when (error.errorReason()) {
        TasksEndpoints.REASON_QUOTA_EXCEEDED -> TasksFailure.QuotaExceeded
        TasksEndpoints.REASON_RATE_LIMIT_EXCEEDED, TasksEndpoints.REASON_USER_RATE_LIMIT_EXCEEDED ->
            TasksFailure.RateLimited(retryAfterMillis(error))
        else -> TasksFailure.Forbidden
    }

    private fun HttpException.errorReason(): String? {
        val body = response()?.errorBody()?.string()
        val envelope = body?.let { raw ->
            runCatching { json.decodeFromString<GoogleErrorEnvelope>(raw) }.getOrNull()
        }
        val details = envelope?.error?.errors.orEmpty()
        return details.firstOrNull { it.reason == TasksEndpoints.REASON_QUOTA_EXCEEDED }?.reason
            ?: details.firstOrNull()?.reason
    }

    private fun retryAfterMillis(error: HttpException): Long? =
        error.response()?.headers()?.get(TasksEndpoints.RETRY_AFTER_HEADER)?.trim()?.toLongOrNull()
            ?.let { seconds -> (seconds * TasksEndpoints.MILLIS_PER_SECOND).coerceAtLeast(0L) }
}
