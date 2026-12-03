package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.network.NetworkModule
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class CalendarErrorMapperTest {
    private val mapper = CalendarErrorMapper(NetworkModule.provideJson())

    @Test
    fun mapsUnauthorized() {
        assertEquals(CalendarFailure.Unauthorized(), mapper.map(http(401)))
    }

    @Test
    fun mapsQuotaExhaustedApartFromForbidden() {
        assertEquals(CalendarFailure.QuotaExceeded(), mapper.map(http(403, QUOTA_BODY)))
    }

    @Test
    fun mapsRateLimitReasonsOnForbidden() {
        assertEquals(CalendarFailure.RateLimited(), mapper.map(http(403, USER_RATE_LIMIT_BODY)))
    }

    @Test
    fun mapsPlainForbidden() {
        assertEquals(CalendarFailure.Forbidden(), mapper.map(http(403, "{}")))
    }

    @Test
    fun mapsGoneAndNotFoundToNotFound() {
        assertEquals(CalendarFailure.NotFound(), mapper.map(http(404)))
        assertEquals(CalendarFailure.NotFound(), mapper.map(http(410)))
    }

    @Test
    fun mapsConflictAndPreconditionFailures() {
        assertEquals(CalendarFailure.Conflict(), mapper.map(http(409)))
        assertEquals(CalendarFailure.Conflict(), mapper.map(http(412)))
    }

    @Test
    fun mapsTooManyRequestsAndServerErrorsAsTransient() {
        val rateLimited = mapper.map(http(429))
        val serverError = mapper.map(http(503))

        assertEquals(CalendarFailure.RateLimited(), rateLimited)
        assertEquals(CalendarFailure.ServerError(), serverError)
        assertTrue(rateLimited.isTransient())
        assertTrue(serverError.isTransient())
    }

    @Test
    fun mapsMalformedResponsesAndNetworkFailures() {
        assertEquals(CalendarFailure.MalformedResponse(), mapper.map(SerializationException("bad")))
        val network = mapper.map(IOException("offline"))
        assertEquals(CalendarFailure.NetworkUnavailable(), network)
        assertTrue(network.isTransient())
    }

    @Test
    fun mapsUnknownErrorsToUnexpected() {
        assertEquals(CalendarFailure.Unexpected(), mapper.map(IllegalStateException("boom")))
    }

    @Test
    fun translatesGoneAndPreconditionForTheEngine() {
        assertEquals(404, syncStatus(410))
        assertEquals(409, syncStatus(412))
        assertEquals(429, syncStatus(403, QUOTA_BODY))
        assertEquals(403, syncStatus(403, "{}"))
        assertEquals(400, syncStatus(400))
    }

    @Test
    fun translatesMalformedResponsesAndLeavesTransportErrorsAlone() {
        val translated = mapper.toRemoteSyncException(SerializationException("bad"))

        assertEquals(422, translated?.statusCode)
        assertNull(mapper.toRemoteSyncException(IOException("offline")))
    }

    @Test
    fun sanitisedMessagesNeverContainTheRawBody() {
        val translated = requireNotNull(mapper.toRemoteSyncException(http(500, "{}")))

        assertTrue(translated.message.orEmpty().isNotBlank())
        assertTrue(!translated.message.orEmpty().contains("{"))
    }

    private fun syncStatus(code: Int, body: String = "{}"): Int? =
        mapper.toRemoteSyncException(http(code, body))?.statusCode

    private fun http(code: Int, body: String = "{}"): HttpException = HttpException(
        Response.error<Any>(code, body.toResponseBody(JSON_MEDIA_TYPE)),
    )

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val QUOTA_BODY = """{"error":{"code":403,"errors":[{"reason":"quotaExceeded"}]}}"""
        const val USER_RATE_LIMIT_BODY =
            """{"error":{"code":403,"errors":[{"reason":"userRateLimitExceeded"}]}}"""
    }
}
