package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.network.NetworkModule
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

class YouTubeErrorMapperTest {
    private val mapper = YouTubeErrorMapper(NetworkModule.provideJson())

    @Test
    fun unauthorizedMapsToReauthorization() {
        assertEquals(YouTubeFailure.Unauthorized, mapper.map(httpError(401)))
    }

    @Test
    fun quotaExceededStopsRetrying() {
        val body = """{"error":{"code":403,"errors":[{"domain":"youtube.quota","reason":"quotaExceeded"}]}}"""

        assertEquals(YouTubeFailure.QuotaExceeded, mapper.map(httpError(403, body)))
    }

    @Test
    fun rateLimitReasonOnForbiddenMapsToRateLimited() {
        val body = """{"error":{"errors":[{"reason":"rateLimitExceeded"}]}}"""

        assertEquals(YouTubeFailure.RateLimited(), mapper.map(httpError(403, body)))
    }

    @Test
    fun forbiddenWithoutKnownReasonStopsRetrying() {
        val body = """{"error":{"errors":[{"reason":"forbidden"}]}}"""

        assertEquals(YouTubeFailure.Forbidden, mapper.map(httpError(403, body)))
    }

    @Test
    fun forbiddenWithUnreadableBodyStillMapsToForbidden() {
        assertEquals(YouTubeFailure.Forbidden, mapper.map(httpError(403, "not-json")))
    }

    @Test
    fun notFoundMapsToNotFound() {
        assertEquals(YouTubeFailure.NotFound, mapper.map(httpError(404)))
    }

    @Test
    fun tooManyRequestsHonoursRetryAfter() {
        val mapped = mapper.map(httpError(429, headers = mapOf("Retry-After" to "2")))

        assertEquals(YouTubeFailure.RateLimited(RETRY_AFTER_MILLIS), mapped)
    }

    @Test
    fun tooManyRequestsWithoutRetryAfterHasNoDelay() {
        assertEquals(YouTubeFailure.RateLimited(null), mapper.map(httpError(429)))
    }

    @Test
    fun serverErrorKeepsTheStatusCode() {
        assertEquals(YouTubeFailure.ServerError(503), mapper.map(httpError(503)))
    }

    @Test
    fun unexpectedStatusKeepsTheStatusCode() {
        assertEquals(YouTubeFailure.Unexpected(418), mapper.map(httpError(418)))
    }

    @Test
    fun serializationFailureMapsToMalformedResponse() {
        assertEquals(YouTubeFailure.MalformedResponse, mapper.map(SerializationException("bad")))
    }

    @Test
    fun ioFailureMapsToNetworkUnavailable() {
        assertEquals(YouTubeFailure.NetworkUnavailable, mapper.map(IOException("offline")))
        assertEquals(YouTubeFailure.NetworkUnavailable, mapper.map(SocketTimeoutException()))
    }

    @Test
    fun unknownFailureMapsToUnexpectedWithoutStatus() {
        assertEquals(YouTubeFailure.Unexpected(null), mapper.map(IllegalStateException("boom")))
    }

    private fun httpError(
        code: Int,
        body: String = "",
        headers: Map<String, String> = emptyMap(),
    ): HttpException {
        val errorBody = body.toResponseBody(JSON_MEDIA_TYPE)
        val rawResponse = Response.Builder()
            .request(Request.Builder().url("https://www.googleapis.com/youtube/v3/").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("error")
            .headers(Headers.headersOf(*headers.flatMap { listOf(it.key, it.value) }.toTypedArray()))
            .body(errorBody)
            .build()
        return HttpException(RetrofitResponse.error<Unit>(errorBody, rawResponse))
    }

    private companion object {
        const val RETRY_AFTER_MILLIS = 2_000L
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
