package dev.personaldashboard.core.tasks.error

import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.tasks.TasksFailure
import kotlinx.serialization.SerializationException
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import retrofit2.Response as RetrofitResponse

class TasksErrorMapperTest {
    private val mapper = TasksErrorMapper(NetworkModule.provideJson())

    @Test
    fun unauthorizedStopsRetrying() {
        assertEquals(TasksFailure.Unauthorized, mapper.map(httpError(401)))
    }

    @Test
    fun quotaExceededStopsRetrying() {
        val body = """{"error":{"code":403,"errors":[{"reason":"quotaExceeded"}]}}"""

        assertEquals(TasksFailure.QuotaExceeded, mapper.map(httpError(403, body)))
    }

    @Test
    fun rateLimitReasonsOnForbiddenMapToRateLimited() {
        val body = """{"error":{"errors":[{"reason":"rateLimitExceeded"}]}}"""

        assertEquals(TasksFailure.RateLimited(null), mapper.map(httpError(403, body)))
        assertEquals(
            TasksFailure.RateLimited(null),
            mapper.map(httpError(403, """{"error":{"errors":[{"reason":"userRateLimitExceeded"}]}}""")),
        )
    }

    @Test
    fun forbiddenWithoutAKnownReasonStopsRetrying() {
        val body = """{"error":{"errors":[{"reason":"forbidden"}]}}"""

        assertEquals(TasksFailure.Forbidden, mapper.map(httpError(403, body)))
    }

    @Test
    fun forbiddenWithAnUnreadableBodyStillMapsToForbidden() {
        assertEquals(TasksFailure.Forbidden, mapper.map(httpError(403, "not-json")))
    }

    @Test
    fun notFoundMapsToNotFound() {
        assertEquals(TasksFailure.NotFound, mapper.map(httpError(404)))
    }

    @Test
    fun tooManyRequestsHonoursRetryAfterSeconds() {
        assertEquals(
            TasksFailure.RateLimited(RETRY_AFTER_MILLIS),
            mapper.map(httpError(429, headers = mapOf("Retry-After" to " 3 "))),
        )
    }

    @Test
    fun tooManyRequestsWithoutAUsableRetryAfterHasNoDelay() {
        assertEquals(TasksFailure.RateLimited(null), mapper.map(httpError(429)))
        assertEquals(
            TasksFailure.RateLimited(null),
            mapper.map(httpError(429, headers = mapOf("Retry-After" to "soon"))),
        )
    }

    @Test
    fun serverErrorsKeepTheStatusCode() {
        assertEquals(TasksFailure.ServerError(500), mapper.map(httpError(500)))
        assertEquals(TasksFailure.ServerError(599), mapper.map(httpError(599)))
    }

    @Test
    fun otherStatusesBecomeUnexpectedWithTheStatusCode() {
        assertEquals(TasksFailure.Unexpected(418), mapper.map(httpError(418)))
    }

    @Test
    fun serializationFailuresBecomeMalformedResponse() {
        assertEquals(TasksFailure.MalformedResponse, mapper.map(SerializationException("bad")))
    }

    @Test
    fun transportFailuresBecomeNetworkUnavailable() {
        assertEquals(TasksFailure.NetworkUnavailable, mapper.map(IOException("offline")))
        assertEquals(TasksFailure.NetworkUnavailable, mapper.map(SocketTimeoutException()))
    }

    @Test
    fun unknownFailuresBecomeUnexpectedWithoutAStatus() {
        assertEquals(TasksFailure.Unexpected(null), mapper.map(IllegalStateException("boom")))
    }

    private fun httpError(
        code: Int,
        body: String = "",
        headers: Map<String, String> = emptyMap(),
    ): HttpException {
        val errorBody = body.toResponseBody(JSON_MEDIA_TYPE)
        val rawResponse = Response.Builder()
            .request(Request.Builder().url("https://tasks.googleapis.com/tasks/v1/").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("error")
            .headers(Headers.headersOf(*headers.flatMap { listOf(it.key, it.value) }.toTypedArray()))
            .body(errorBody)
            .build()
        return HttpException(RetrofitResponse.error<Unit>(errorBody, rawResponse))
    }

    private companion object {
        const val RETRY_AFTER_MILLIS = 3_000L
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
