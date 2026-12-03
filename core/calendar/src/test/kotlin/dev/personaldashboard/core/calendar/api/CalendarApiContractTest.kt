package dev.personaldashboard.core.calendar.api

import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.CalendarFailure
import dev.personaldashboard.core.network.NetworkModule
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException

class CalendarApiContractTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val mapper = CalendarErrorMapper(NetworkModule.provideJson())

    @Test
    fun calendarListSendsPagingAndTheMinimumAccessRole() {
        enqueue(okBody("""{"items":[{"id":"primary","summary":"Me","timeZone":"UTC"}]}"""))

        runBlocking {
            api().calendarList(maxResults = 250, minAccessRole = "reader", pageToken = null)
        }

        val request = serverRule.server.takeRequest()
        assertEquals("/calendar/v3/users/me/calendarList", request.url.encodedPath)
        assertEquals("250", request.url.queryParameter("maxResults"))
        assertEquals("reader", request.url.queryParameter("minAccessRole"))
    }

    @Test
    fun listEventsSendsTheWindowOrderingAndDeletedRows() {
        enqueue(okBody("""{"items":[]}"""))

        runBlocking {
            api().listEvents(
                calendarId = "primary",
                timeMin = "2026-01-01T00:00:00Z",
                timeMax = "2026-02-01T00:00:00Z",
                options = CalendarEndpoints.eventListQuery(showDeleted = true, pageToken = "page-2"),
            )
        }

        val url = serverRule.server.takeRequest().url
        assertEquals("/calendar/v3/calendars/primary/events", url.encodedPath)
        assertEquals("2026-01-01T00:00:00Z", url.queryParameter("timeMin"))
        assertEquals("2026-02-01T00:00:00Z", url.queryParameter("timeMax"))
        assertEquals("true", url.queryParameter("singleEvents"))
        assertEquals("startTime", url.queryParameter("orderBy"))
        assertEquals("true", url.queryParameter("showDeleted"))
        assertEquals("250", url.queryParameter("maxResults"))
        assertEquals("page-2", url.queryParameter("pageToken"))
    }

    @Test
    fun insertSendsTheClientIdWithNotificationSuppression() {
        enqueue(okBody("""{"id":"abc12345","etag":"etag-1"}"""))

        runBlocking {
            api().insertEvent(
                calendarId = "primary",
                sendUpdates = "none",
                body = EventInsertBody(
                    id = "abc12345",
                    summary = "Standup",
                    description = "Daily",
                    start = EventDateTimeBody("2026-01-02T10:00:00Z", "UTC"),
                    end = EventDateTimeBody("2026-01-02T11:00:00Z", "UTC"),
                    reminders = EventRemindersBody(
                        useDefault = false,
                        overrides = listOf(EventReminderOverrideBody("popup", 10)),
                    ),
                ),
            )
        }

        val request = serverRule.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/calendar/v3/calendars/primary/events", request.url.encodedPath)
        assertEquals("none", request.url.queryParameter("sendUpdates"))
        val body = requireNotNull(request.body).utf8()
        assertTrue(body.contains("\"id\":\"abc12345\""))
        assertTrue(body.contains("\"useDefault\":false"))
        assertTrue(body.contains("\"method\":\"popup\""))
        assertFalse(body.contains("attendees"))
    }

    @Test
    fun patchSendsIfMatchAndCanClearTheDescription() {
        enqueue(okBody("""{"id":"abc12345","etag":"etag-2"}"""))

        runBlocking {
            api().patchEvent(
                calendarId = "primary",
                eventId = "abc12345",
                sendUpdates = "none",
                ifMatch = "\"etag-1\"",
                body = EventPatchBody(
                    summary = "Standup",
                    description = "",
                    start = EventDateTimeBody("2026-01-02T10:00:00Z", "UTC"),
                    end = EventDateTimeBody("2026-01-02T11:00:00Z", "UTC"),
                    reminders = EventRemindersBody(useDefault = false),
                ),
            )
        }

        val request = serverRule.server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/calendar/v3/calendars/primary/events/abc12345", request.url.encodedPath)
        assertEquals("\"etag-1\"", request.headers["If-Match"])
        assertTrue(requireNotNull(request.body).utf8().contains("\"description\":\"\""))
    }

    @Test
    fun deleteSendsIfMatchWithNotificationsSuppressed() {
        enqueue(MockResponse.Builder().code(204).build())

        runBlocking {
            api().deleteEvent(
                calendarId = "primary",
                eventId = "abc12345",
                sendUpdates = "none",
                ifMatch = "\"etag-1\"",
            )
        }

        val request = serverRule.server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/calendar/v3/calendars/primary/events/abc12345", request.url.encodedPath)
        assertEquals("none", request.url.queryParameter("sendUpdates"))
        assertEquals("\"etag-1\"", request.headers["If-Match"])
    }

    @Test
    fun httpFailuresAreClassifiedByTheErrorMapper() {
        enqueue(MockResponse.Builder().code(401).build())
        val unauthorized = runBlocking { api().getEvent("primary", "missing", null) }
        assertFalse(unauthorized.isSuccessful)
        assertEquals(CalendarFailure.Unauthorized(), mapper.map(HttpException(unauthorized)))

        enqueue(MockResponse.Builder().code(429).build())
        val rateLimited = runBlocking {
            api().listEvents(
                calendarId = "primary",
                timeMin = A,
                timeMax = B,
                options = CalendarEndpoints.eventListQuery(showDeleted = true, pageToken = null),
            )
        }
        assertFalse(rateLimited.isSuccessful)
        assertEquals(CalendarFailure.RateLimited(), mapper.map(HttpException(rateLimited)))

        enqueue(MockResponse.Builder().code(500).build())
        val serverError = runBlocking { api().calendarList(250, "reader", null) }
        assertFalse(serverError.isSuccessful)
        assertEquals(CalendarFailure.ServerError(), mapper.map(HttpException(serverError)))
    }

    @Test
    fun quotaReasonsOnForbiddenMapToQuotaExceeded() {
        enqueue(
            MockResponse.Builder()
                .code(403)
                .addHeader("Content-Type", "application/json")
                .body("""{"error":{"errors":[{"reason":"quotaExceeded"}]}}""")
                .build(),
        )

        val forbidden = runBlocking { api().calendarList(250, "reader", null) }

        assertFalse(forbidden.isSuccessful)
        assertEquals(CalendarFailure.QuotaExceeded(), mapper.map(HttpException(forbidden)))
    }

    @Test
    fun malformedJsonMapsToMalformedResponse() {
        enqueue(okBody("not-json"))

        val thrown = failureOf { api().getEvent("primary", "abc12345", null) }

        assertTrue(thrown is SerializationException)
        assertEquals(CalendarFailure.MalformedResponse(), mapper.map(thrown))
    }

    private fun api(): CalendarApi =
        NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/calendar/v3/").toString(), CalendarApi::class.java)

    private fun failureOf(block: suspend () -> Unit): Throwable =
        runCatching { runBlocking { block() } }.exceptionOrNull()
            ?: error("expected the call to fail")

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private companion object {
        const val A = "2026-01-01T00:00:00Z"
        const val B = "2026-02-01T00:00:00Z"
    }
}
