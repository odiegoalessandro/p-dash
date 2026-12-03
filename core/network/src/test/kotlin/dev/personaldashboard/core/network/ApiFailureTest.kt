package dev.personaldashboard.core.network

import kotlinx.serialization.SerializationException
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

class ApiFailureTest {

    @Test
    fun httpStatusCodesMapToActionableFailures() {
        assertEquals(ApiFailure.Unauthorized, ApiFailure.fromHttpStatus(401))
        assertEquals(ApiFailure.Forbidden, ApiFailure.fromHttpStatus(403))
        assertEquals(ApiFailure.NotFound, ApiFailure.fromHttpStatus(404))
        assertEquals(ApiFailure.Timeout, ApiFailure.fromHttpStatus(408))
        assertEquals(ApiFailure.ServerError(500), ApiFailure.fromHttpStatus(500))
        assertEquals(ApiFailure.ServerError(599), ApiFailure.fromHttpStatus(599))
    }

    @Test
    fun unlistedClientErrorsAreUnexpected() {
        assertEquals(ApiFailure.Unexpected(418), ApiFailure.fromHttpStatus(418))
    }

    @Test
    fun rateLimitKeepsRetryAfterHint() {
        assertEquals(ApiFailure.RateLimited(120_000L), ApiFailure.fromHttpStatus(429, 120_000L))
        assertEquals(ApiFailure.RateLimited(null), ApiFailure.fromHttpStatus(429))
    }

    @Test
    fun httpExceptionUsesStatusAndRetryAfterHeader() {
        assertEquals(ApiFailure.Unauthorized, httpError(401).toApiFailure())
        assertEquals(ApiFailure.RateLimited(120_000L), httpError(429, "120").toApiFailure())
    }

    @Test
    fun retryAfterIsClampedAndIgnoredWhenNotNumeric() {
        assertEquals(ApiFailure.RateLimited(0L), httpError(429, "-5").toApiFailure())
        assertEquals(ApiFailure.RateLimited(null), httpError(429, "soon").toApiFailure())
    }

    @Test
    fun transportAndSerializationFailuresAreClassified() {
        assertEquals(ApiFailure.Timeout, SocketTimeoutException().toApiFailure())
        assertEquals(ApiFailure.MalformedResponse, SerializationException("bad json").toApiFailure())
        assertEquals(ApiFailure.NetworkUnavailable, IOException().toApiFailure())
        assertEquals(ApiFailure.Unexpected(null), IllegalStateException().toApiFailure())
    }

    private fun httpError(code: Int, retryAfter: String? = null): HttpException {
        val rawResponse = Response.Builder()
            .request(Request.Builder().url(SAMPLE_URL).build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("error")
            .body("".toResponseBody(null))
            .apply { if (retryAfter != null) header(RETRY_AFTER_HEADER, retryAfter) }
            .build()
        return HttpException(
            retrofit2.Response.error<Unit>("".toResponseBody(null), rawResponse),
        )
    }

    private companion object {
        const val SAMPLE_URL = "https://example.com/"
        const val RETRY_AFTER_HEADER = "Retry-After"
    }
}
