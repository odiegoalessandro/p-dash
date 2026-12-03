package dev.personaldashboard.core.calendar.api

import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.CalendarFailure
import dev.personaldashboard.core.network.NetworkModule
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class CalendarRemoteReaderTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val reader by lazy {
        CalendarRemoteReader(
            api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
                .create(serverRule.server.url("/calendar/v3/").toString(), CalendarApi::class.java),
            errorMapper = CalendarErrorMapper(NetworkModule.provideJson()),
        )
    }

    @Test
    fun readEventsAssemblesEveryPageUntilTheTokenIsGone() = runBlocking {
        enqueue(okBody(eventsPage(eventJson(id = "evt-1"), nextPageToken = "page-2")))
        enqueue(okBody(eventsPage(eventJson(id = "evt-2"))))

        val read = reader.readEvents(ACCOUNT, CALENDAR, FROM, UNTIL, fallbackTimeZone = null)

        assertTrue(read.complete)
        assertNull(read.failure)
        assertEquals(listOf("evt-1", "evt-2"), read.items.map { it.event.id })
        assertEquals(2, serverRule.server.requestCount)
    }

    @Test
    fun readEventsStopsAtThePageCapAndReportsAnIncompleteWindow() = runBlocking {
        repeat(10) { page ->
            enqueue(okBody(eventsPage(eventJson(id = "evt-$page"), nextPageToken = "page-${page + 1}")))
        }

        val read = reader.readEvents(ACCOUNT, CALENDAR, FROM, UNTIL, fallbackTimeZone = null)

        assertFalse(read.complete)
        assertNull(read.failure)
        assertEquals(10, read.items.size)
        assertEquals(10, serverRule.server.requestCount)
    }

    @Test
    fun readEventsKeepsThePagesItHasWhenALaterPageFails() = runBlocking {
        enqueue(okBody(eventsPage(eventJson(id = "evt-1"), nextPageToken = "page-2")))
        enqueue(MockResponse.Builder().code(500).build())

        val read = reader.readEvents(ACCOUNT, CALENDAR, FROM, UNTIL, fallbackTimeZone = null)

        assertFalse(read.complete)
        assertEquals(CalendarFailure.ServerError(), read.failure)
        assertEquals(listOf("evt-1"), read.items.map { it.event.id })
    }

    @Test
    fun readEventsTreatsAnEmptySuccessBodyAsMalformed() = runBlocking {
        enqueue(MockResponse.Builder().code(204).build())

        val read = reader.readEvents(ACCOUNT, CALENDAR, FROM, UNTIL, fallbackTimeZone = null)

        assertFalse(read.complete)
        assertEquals(CalendarFailure.MalformedResponse(), read.failure)
    }

    @Test
    fun readEventsSendsTheWindowAndOrdering() = runBlocking {
        enqueue(okBody(eventsPage()))

        reader.readEvents(ACCOUNT, CALENDAR, FROM, UNTIL, fallbackTimeZone = null)

        val url = serverRule.server.takeRequest().url
        assertEquals("/calendar/v3/calendars/$CALENDAR/events", url.encodedPath)
        assertEquals(FROM.toString(), url.queryParameter("timeMin"))
        assertEquals(UNTIL.toString(), url.queryParameter("timeMax"))
        assertEquals("true", url.queryParameter("singleEvents"))
        assertEquals("true", url.queryParameter("showDeleted"))
        assertEquals("startTime", url.queryParameter("orderBy"))
    }

    @Test
    fun listCalendarsSkipsDeletedAndBlankEntries() = runBlocking {
        enqueue(
            okBody(
                """
                {"items":[
                  {"id":"cal-1","summary":"Work","timeZone":"UTC"},
                  {"id":"cal-2","summary":"Gone","deleted":true},
                  {"id":" ","summary":"Blank"},
                  {"summary":"No id"}
                ]}
                """.trimIndent(),
            ),
        )

        val result = reader.listCalendars(ACCOUNT)

        assertNull(result.failure)
        assertEquals(listOf("cal-1"), result.calendars.map { it.calendarId })
        assertEquals("Work", result.calendars.single().summary)
    }

    @Test
    fun listCalendarsReportsTheClassifiedFailure() = runBlocking {
        enqueue(MockResponse.Builder().code(401).build())

        val result = reader.listCalendars(ACCOUNT)

        assertEquals(CalendarFailure.Unauthorized(), result.failure)
        assertTrue(result.calendars.isEmpty())
    }

    @Test
    fun timeZoneMapSkipsEntriesWithoutAUsableZone() = runBlocking {
        enqueue(
            okBody(
                """
                {"items":[
                  {"id":"cal-1","summary":"Work","timeZone":"America/Sao_Paulo"},
                  {"id":"cal-2","summary":"No zone"},
                  {"id":"cal-3","summary":"Blank zone","timeZone":" "}
                ]}
                """.trimIndent(),
            ),
        )

        val zones = reader.timeZoneMap()

        assertEquals(mapOf("cal-1" to "America/Sao_Paulo"), zones)
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private fun eventsPage(vararg items: String, nextPageToken: String? = null): String {
        val token = nextPageToken?.let { ",\"nextPageToken\":\"$it\"" }.orEmpty()
        return """{"items":[${items.joinToString(",")}]$token}"""
    }

    private fun eventJson(id: String, summary: String = "Standup"): String =
        """
        {"id":"$id","etag":"\"etag-$id\"","summary":"$summary",
         "start":{"dateTime":"2026-01-02T10:00:00Z","timeZone":"UTC"},
         "end":{"dateTime":"2026-01-02T11:00:00Z","timeZone":"UTC"}}
        """.trimIndent()

    private companion object {
        const val ACCOUNT = "account-1"
        const val CALENDAR = "primary"
        val FROM: Instant = Instant.parse("2026-01-01T00:00:00Z")
        val UNTIL: Instant = Instant.parse("2026-02-01T00:00:00Z")
    }
}
