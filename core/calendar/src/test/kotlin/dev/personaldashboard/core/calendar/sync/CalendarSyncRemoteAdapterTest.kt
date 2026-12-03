package dev.personaldashboard.core.calendar.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.api.CalendarApi
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarSyncRemoteAdapterTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var adapter: CalendarSyncRemoteAdapter

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/calendar/v3/").toString(), CalendarApi::class.java)
        adapter = CalendarSyncRemoteAdapter(
            api = api,
            errorMapper = CalendarErrorMapper(NetworkModule.provideJson()),
            database = database,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun onlyCalendarEventsAcceptClientGeneratedIds() {
        assertTrue(adapter.supportsClientGeneratedId(SyncEntityType.CALENDAR_EVENT))
        assertFalse(adapter.supportsClientGeneratedId(SyncEntityType.TASK))
    }

    @Test
    fun createReturnsTheExistingRemoteWhenTheTimedOutCreateAlreadyLanded() = runBlocking {
        enqueue(okBody(eventJson()))

        val created = adapter.create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, payload())

        assertEquals("evt01", created.remoteId)
        assertEquals("\"e1\"", created.remoteVersion)
        assertEquals(1, serverRule.server.requestCount)
        assertEquals("GET", serverRule.server.takeRequest().method)
    }

    @Test
    fun createPostsTheClientIdAndExplicitReminders() = runBlocking {
        enqueue(MockResponse.Builder().code(404).build())
        enqueue(okBody("""{"id":"evt01","etag":"\"e2\""}"""))

        val created = adapter.create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, payload())

        assertEquals("evt01", created.remoteId)
        assertEquals("\"e2\"", created.remoteVersion)
        serverRule.server.takeRequest()
        val post = serverRule.server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/calendar/v3/calendars/primary/events", post.url.encodedPath)
        assertEquals("none", post.url.queryParameter("sendUpdates"))
        val body = requireNotNull(post.body).utf8()
        assertTrue(body.contains("\"id\":\"evt01\""))
        assertTrue(body.contains("\"useDefault\":false"))
        assertTrue(body.contains("\"method\":\"popup\""))
        assertFalse(body.contains("attendees"))
    }

    @Test
    fun createRecoversFromAConflictByReadingTheWinner() = runBlocking {
        enqueue(MockResponse.Builder().code(404).build())
        enqueue(MockResponse.Builder().code(409).build())
        enqueue(okBody(eventJson(etag = "winner")))

        val created = adapter.create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, payload())

        assertEquals("evt01", created.remoteId)
        assertEquals("\"winner\"", created.remoteVersion)
        assertEquals(3, serverRule.server.requestCount)
    }

    @Test
    fun createTranslatesServerFailures() {
        enqueue(MockResponse.Builder().code(404).build())
        enqueue(MockResponse.Builder().code(500).build())

        val failure = failureOf {
            adapter.create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, payload())
        }

        assertEquals(500, failure.statusCode)
    }

    @Test
    fun createRejectsAPayloadWithoutACalendar() {
        val failure = failureOf {
            adapter.create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, payload(calendarId = ""))
        }

        assertEquals(422, failure.statusCode)
        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun fetchReturnsNullWhenThereIsNoLocalRowToResolveTheCalendar() = runBlocking {
        assertNull(adapter.fetch(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01"))
        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun fetchTreatsACancelledRemoteAsADeletion() = runBlocking {
        seedLocalEvent()
        enqueue(okBody(eventJson(status = "cancelled")))

        assertNull(adapter.fetch(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01"))
    }

    @Test
    fun fetchBuildsTheSnapshotFromTheRemoteCopy() = runBlocking {
        seedLocalEvent()
        enqueue(okBody(eventJson(summary = "Edited remotely")))

        val snapshot = requireNotNull(adapter.fetch(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01"))

        assertEquals("evt01", snapshot.remoteId)
        assertEquals("\"e1\"", snapshot.remoteVersion)
        val decoded = CalendarEventPayloadCodec.decode(requireNotNull(snapshot.payloadJson))
        assertEquals("evt01", decoded.id)
        assertEquals("Edited remotely", decoded.summary)
    }

    @Test
    fun fetchResolvesTheCalendarFromARowWhoseLocalIdDiffersFromTheRemoteId() = runBlocking {
        seedLocalEvent(id = "local-1")
        database.calendarEventDao()
            .applyRemoteIdentity(ACCOUNT, "local-1", "remote-9", "\"e1\"")
        enqueue(okBody(eventJson(id = "remote-9")))

        val snapshot = requireNotNull(adapter.fetch(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "remote-9"))

        assertEquals("remote-9", snapshot.remoteId)
    }

    @Test
    fun updateUsesThePayloadCalendarWhenNoLocalRowExists() = runBlocking {
        enqueue(okBody(eventJson()))
        enqueue(okBody("""{"id":"evt01","etag":"\"e2\""}"""))

        val updated = adapter.update(
            ACCOUNT,
            SyncEntityType.CALENDAR_EVENT,
            "evt01",
            payload(),
            expectedVersion = null,
        )

        assertEquals("evt01", updated.remoteId)
    }

    @Test
    fun fetchRejectsEntityTypesItDoesNotOwn() {
        val failure = runCatching {
            runBlocking { adapter.fetch(ACCOUNT, SyncEntityType.TASK, "task-1") }
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun updateFailsNotFoundWhenTheRemoteIsGone() {
        runBlocking { seedLocalEvent() }
        enqueue(MockResponse.Builder().code(404).build())

        val failure = failureOf {
            adapter.update(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", payload(), null)
        }

        assertEquals(404, failure.statusCode)
    }

    @Test
    fun updateRefusesEventsWeDoNotOrganise() {
        runBlocking { seedLocalEvent() }
        enqueue(okBody(eventJson(writable = false)))

        val failure = failureOf {
            adapter.update(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", payload(), null)
        }

        assertEquals(403, failure.statusCode)
        assertEquals(1, serverRule.server.requestCount)
    }

    @Test
    fun updatePatchesWithIfMatchAndClearsTheDescription() = runBlocking {
        seedLocalEvent()
        enqueue(okBody(eventJson()))
        enqueue(okBody("""{"id":"evt01","etag":"\"e2\""}"""))

        val updated = adapter.update(
            ACCOUNT,
            SyncEntityType.CALENDAR_EVENT,
            "evt01",
            payload(summary = "Moved", description = null),
            expectedVersion = "\"base\"",
        )

        assertEquals("\"e2\"", updated.remoteVersion)
        serverRule.server.takeRequest()
        val patch = serverRule.server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("\"base\"", patch.headers["If-Match"])
        val body = requireNotNull(patch.body).utf8()
        assertTrue(body.contains("\"summary\":\"Moved\""))
        assertTrue(body.contains("\"description\":\"\""))
    }

    @Test
    fun deleteIsANoOpWhenTheEventWasNeverPushed() = runBlocking {
        adapter.delete(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", null)

        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun deleteToleratesAnEventThatIsAlreadyGone() = runBlocking {
        seedLocalEvent()
        enqueue(MockResponse.Builder().code(404).build())

        adapter.delete(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", null)

        assertEquals(1, serverRule.server.requestCount)
    }

    @Test
    fun deleteSendsIfMatchAndAcceptsGone() = runBlocking {
        seedLocalEvent()
        enqueue(okBody(eventJson()))
        enqueue(MockResponse.Builder().code(410).build())

        adapter.delete(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", expectedVersion = null)

        serverRule.server.takeRequest()
        val delete = serverRule.server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("\"e1\"", delete.headers["If-Match"])
        assertEquals("none", delete.url.queryParameter("sendUpdates"))
    }

    @Test
    fun deleteRefusesEventsWeDoNotOrganise() {
        runBlocking { seedLocalEvent() }
        enqueue(okBody(eventJson(writable = false)))

        val failure = failureOf {
            adapter.delete(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "evt01", null)
        }

        assertEquals(403, failure.statusCode)
    }

    @Test
    fun findCreateCandidatesLooksUpTheDirectIdAndTheWindow() = runBlocking {
        enqueue(MockResponse.Builder().code(404).build())
        enqueue(okBody("""{"items":[${eventJson()}]}"""))

        val candidates = adapter.findCreateCandidates(
            ACCOUNT,
            SyncEntityType.CALENDAR_EVENT,
            payload(),
        )

        assertEquals(listOf("evt01"), candidates.map { it.remoteId })
        serverRule.server.takeRequest()
        val listed = serverRule.server.takeRequest().url
        assertEquals("/calendar/v3/calendars/primary/events", listed.encodedPath)
        assertEquals("2026-01-02T09:50:00Z", listed.queryParameter("timeMin"))
        assertEquals("2026-01-02T11:10:00Z", listed.queryParameter("timeMax"))
    }

    @Test
    fun findCreateCandidatesKeepsTheDirectIdEvenWhenTheWindowIsEmpty() = runBlocking {
        enqueue(okBody(eventJson(etag = "direct")))
        enqueue(okBody("""{"items":[]}"""))

        val candidates = adapter.findCreateCandidates(
            ACCOUNT,
            SyncEntityType.CALENDAR_EVENT,
            payload(),
        )

        assertEquals(listOf("evt01"), candidates.map { it.remoteId })
        assertEquals("\"direct\"", candidates.single().remoteVersion)
        assertEquals(2, serverRule.server.requestCount)
    }

    @Test
    fun findCreateCandidatesReturnsEmptyWithoutACalendar() = runBlocking {
        val candidates = adapter.findCreateCandidates(
            ACCOUNT,
            SyncEntityType.CALENDAR_EVENT,
            payload(calendarId = ""),
        )

        assertTrue(candidates.isEmpty())
        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun findCreateCandidatesRejectsMalformedPayloads() {
        val failure = failureOf {
            adapter.findCreateCandidates(ACCOUNT, SyncEntityType.CALENDAR_EVENT, "not-json")
        }

        assertEquals(422, failure.statusCode)
    }

    private suspend fun seedLocalEvent(id: String = "evt01", calendarId: String = "primary") {
        database.accountDao().upsert(AccountEntity(ACCOUNT, "user@example.com", null, NOW))
        database.integrationSelectionDao()
            .upsertCalendar(SelectedCalendarEntity(ACCOUNT, calendarId, "Primary"))
        database.calendarEventDao().upsert(
            CalendarEventEntity(
                id = id,
                accountId = ACCOUNT,
                calendarId = calendarId,
                summary = "Standup",
                startAt = Instant.parse(START),
                endAt = Instant.parse(END),
                timeZone = "UTC",
                description = null,
                reminderMinutes = null,
                updatedAt = NOW,
                remoteId = id,
                remoteVersion = "\"e1\"",
                isDeleted = false,
            ),
        )
    }

    private fun payload(
        calendarId: String = "primary",
        summary: String = "Standup",
        description: String? = null,
    ): String = CalendarEventPayloadCodec.encode(
        CalendarEvent(
            id = "evt01",
            accountId = ACCOUNT,
            calendarId = calendarId,
            summary = summary,
            startAt = Instant.parse(START),
            endAt = Instant.parse(END),
            timeZone = "UTC",
            description = description,
            reminderMinutes = 10,
            updatedAt = NOW,
            remoteId = null,
        ),
    )

    private fun failureOf(block: suspend () -> Unit): RemoteSyncException =
        runCatching { runBlocking { block() } }.exceptionOrNull() as? RemoteSyncException
            ?: error("expected a RemoteSyncException")

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private fun eventJson(
        id: String = "evt01",
        etag: String = "e1",
        status: String? = null,
        writable: Boolean = true,
        summary: String = "Standup",
    ): String {
        val statusField = status?.let { ",\"status\":\"$it\"" }.orEmpty()
        return """
            {"id":"$id","etag":"\"$etag\"","summary":"$summary"$statusField,
            "start":{"dateTime":"$START","timeZone":"UTC"},
            "end":{"dateTime":"$END","timeZone":"UTC"},
            "organizer":{"self":$writable}}
        """.trimIndent().replace("\n", "")
    }

    private companion object {
        const val ACCOUNT = "account-1"
        const val START = "2026-01-02T10:00:00Z"
        const val END = "2026-01-02T11:00:00Z"
        val NOW: Instant = Instant.parse("2026-01-01T00:00:00Z")
    }
}
