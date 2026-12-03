package dev.personaldashboard.core.calendar

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.calendar.api.CalendarApi
import dev.personaldashboard.core.calendar.api.CalendarRemoteReader
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.network.NetworkModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomCalendarRepositoryDatabaseIntegrationTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var repository: RoomCalendarRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/calendar/v3/").toString(), CalendarApi::class.java)
        repository = RoomCalendarRepository(
            database = database,
            transaction = LocalMutationTransaction(database),
            reader = CalendarRemoteReader(api, CalendarErrorMapper(NetworkModule.provideJson())),
            clock = Clock.fixed(NOW, ZoneOffset.UTC),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeWindowMergesSelectedCalendarsAndSortsByStart() = runTest {
        seedAccount()
        seedSelection("primary")
        seedSelection("work")
        seedEvent(id = "later", calendarId = "primary", startAt = NOW.plusSeconds(7_200))
        seedEvent(id = "sooner", calendarId = "work", startAt = NOW.plusSeconds(3_600))
        seedEvent(id = "outside", calendarId = "primary", startAt = NOW.plusSeconds(40 * 86_400L))

        val events = repository.observeWindow(ACCOUNT, WINDOW_FROM, WINDOW_UNTIL).first()

        assertEquals(listOf("sooner", "later"), events.map { it.id })
    }

    @Test
    fun observeWindowIsEmptyWithoutASelection() = runTest {
        seedAccount()

        assertTrue(repository.observeWindow(ACCOUNT, WINDOW_FROM, WINDOW_UNTIL).first().isEmpty())
    }

    @Test
    fun observeWindowHidesTombstones() = runTest {
        seedAccount()
        seedSelection("primary")
        seedEvent(id = "gone", isDeleted = true)

        assertTrue(repository.observeWindow(ACCOUNT, WINDOW_FROM, WINDOW_UNTIL).first().isEmpty())
    }

    @Test
    fun createEventWritesTheRowAndTheCreateOperationTogether() = runTest {
        seedAccount()
        seedSelection("primary")

        val created = requireNotNull(repository.createEvent(ACCOUNT, "primary", draft()))

        assertEquals(32, created.id.length)
        assertEquals("Planning", created.summary)
        assertEquals(NOW, created.updatedAt)
        val persisted = database.calendarEventDao().getById(ACCOUNT, created.id)
        assertNotNull(persisted)
        assertEquals("primary", persisted?.calendarId)
        assertEquals(10, persisted?.reminderMinutes)

        val operation = database.outboxOperationDao().observeAll(ACCOUNT).first().single()
        assertEquals(SyncEntityType.CALENDAR_EVENT, operation.entityType)
        assertEquals(OutboxOperationType.CREATE, operation.operationType)
        assertEquals(created.id, operation.entityLocalId)
        assertNull(operation.basePayloadJson)
        assertNull(operation.remoteVersion)
        assertEquals("Planning", CalendarEventPayloadCodec.decode(operation.payloadJson).summary)
    }

    @Test
    fun createEventRejectsInvalidDraftsWithoutWriting() = runTest {
        seedAccount()
        seedSelection("primary")

        val created = repository.createEvent(ACCOUNT, "primary", draft(summary = " "))

        assertNull(created)
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT).first().isEmpty())
    }

    @Test
    fun createEventRejectsUnselectedCalendars() = runTest {
        seedAccount()
        seedSelection("primary")

        assertNull(repository.createEvent(ACCOUNT, "other", draft()))
    }

    @Test
    fun updateEventCopiesTheDraftAndRecordsABaseline() = runTest {
        seedAccount()
        seedEvent(id = "evt-1", remoteVersion = "\"e1\"")

        val updated = requireNotNull(
            repository.updateEvent(ACCOUNT, "evt-1", draft(summary = "Rescheduled", description = "Notes")),
        )

        assertEquals("Rescheduled", updated.summary)
        assertEquals("Notes", updated.description)
        assertEquals(
            "Rescheduled",
            database.calendarEventDao().getById(ACCOUNT, "evt-1")?.summary,
        )
        val operation = database.outboxOperationDao().observeAll(ACCOUNT).first().single()
        assertEquals(OutboxOperationType.UPDATE, operation.operationType)
        assertEquals("\"e1\"", operation.remoteVersion)
        assertEquals(
            "Standup",
            CalendarEventPayloadCodec.decode(requireNotNull(operation.basePayloadJson)).summary,
        )
    }

    @Test
    fun updateEventIgnoresMissingOrDeletedRows() = runTest {
        seedAccount()
        seedEvent(id = "gone", isDeleted = true)

        assertNull(repository.updateEvent(ACCOUNT, "missing", draft()))
        assertNull(repository.updateEvent(ACCOUNT, "gone", draft()))
    }

    @Test
    fun updateEventRejectsInvalidDrafts() = runTest {
        seedAccount()
        seedEvent(id = "evt-1")

        assertNull(repository.updateEvent(ACCOUNT, "evt-1", draft(summary = "  ")))
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT).first().isEmpty())
    }

    @Test
    fun deleteEventIsANoOpWhenTheRowIsMissing() = runTest {
        seedAccount()

        repository.deleteEvent(ACCOUNT, "missing")

        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT).first().isEmpty())
    }

    @Test
    fun deleteEventTombstonesTheRowAndEnqueuesDelete() = runTest {
        seedAccount()
        seedEvent(id = "evt-1", remoteVersion = "\"e1\"")

        repository.deleteEvent(ACCOUNT, "evt-1")

        assertTrue(database.calendarEventDao().getById(ACCOUNT, "evt-1")?.isDeleted == true)
        val operation = database.outboxOperationDao().observeAll(ACCOUNT).first().single()
        assertEquals(OutboxOperationType.DELETE, operation.operationType)
        assertEquals("Standup", CalendarEventPayloadCodec.decode(operation.payloadJson).summary)
    }

    @Test
    fun refreshUpsertsRemoteEventsAndDropsAbsentRows() = runTest {
        seedAccount()
        seedSelection("primary")
        seedEvent(id = "old-1", startAt = NOW.plusSeconds(86_400))
        enqueue(okBody(calendarsPage("primary")))
        enqueue(okBody(eventsPage(eventJson(id = "evt-r1"))))

        val result = repository.refresh(ACCOUNT)

        assertEquals(CalendarRefreshOutcome.SUCCESS, result.outcome)
        assertTrue(result.failures.isEmpty())
        val synced = database.calendarEventDao().getById(ACCOUNT, "evt-r1")
        assertNotNull(synced)
        assertEquals("evt-r1", synced?.remoteId)
        assertNull(database.calendarEventDao().getById(ACCOUNT, "old-1"))
    }

    @Test
    fun refreshKeepsRowsThatStillHaveUnsyncedWork() = runTest {
        seedAccount()
        seedSelection("primary")
        seedEvent(id = "pending-1", startAt = NOW.plusSeconds(86_400))
        database.outboxOperationDao().upsert(pendingOperation("pending-1"))
        enqueue(okBody(calendarsPage("primary")))
        enqueue(okBody(eventsPage()))

        repository.refresh(ACCOUNT)

        assertNotNull(database.calendarEventDao().getById(ACCOUNT, "pending-1"))
    }

    @Test
    fun refreshTombstonesCancelledEventsThatExistLocally() = runTest {
        seedAccount()
        seedSelection("primary")
        seedEvent(id = "evt-c", startAt = NOW.plusSeconds(86_400))
        enqueue(okBody(calendarsPage("primary")))
        enqueue(okBody(eventsPage(eventJson(id = "evt-c", status = "cancelled"))))

        repository.refresh(ACCOUNT)

        assertTrue(database.calendarEventDao().getById(ACCOUNT, "evt-c")?.isDeleted == true)
    }

    @Test
    fun refreshIgnoresCancelledEventsWithoutALocalRow() = runTest {
        seedAccount()
        seedSelection("primary")
        enqueue(okBody(calendarsPage("primary")))
        enqueue(okBody(eventsPage(eventJson(id = "ghost", status = "cancelled"))))

        repository.refresh(ACCOUNT)

        assertNull(database.calendarEventDao().getById(ACCOUNT, "ghost"))
    }

    @Test
    fun refreshReportsPartialWhenOneCalendarFails() = runTest {
        seedAccount()
        seedSelection("cal-a", summary = "A")
        seedSelection("cal-b", summary = "B")
        enqueue(okBody(calendarsPage("cal-a", "cal-b")))
        enqueue(okBody(eventsPage(eventJson(id = "evt-r1"))))
        enqueue(MockResponse.Builder().code(500).build())

        val result = repository.refresh(ACCOUNT)

        assertEquals(CalendarRefreshOutcome.PARTIAL, result.outcome)
        assertEquals(listOf(CalendarFailure.ServerError()), result.failures)
        assertNotNull(database.calendarEventDao().getById(ACCOUNT, "evt-r1"))
    }

    @Test
    fun refreshFailsWhenEveryCalendarFails() = runTest {
        seedAccount()
        seedSelection("primary")
        enqueue(okBody(calendarsPage("primary")))
        enqueue(MockResponse.Builder().code(500).build())

        val result = repository.refresh(ACCOUNT)

        assertEquals(CalendarRefreshOutcome.FAILED, result.outcome)
        assertEquals(1, result.failures.size)
    }

    @Test
    fun refreshSucceedsWithoutRequestsWhenNothingIsSelected() = runTest {
        seedAccount()

        val result = repository.refresh(ACCOUNT)

        assertEquals(CalendarRefreshOutcome.SUCCESS, result.outcome)
        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun observeSyncStatusesCollapsesOperationsToTheMostSevereState() = runTest {
        seedAccount()
        database.outboxOperationDao().upsert(pendingOperation("e1"))
        database.outboxOperationDao().upsert(
            pendingOperation("e1", operationId = "op-2", sequence = 1)
                .copy(state = OutboxOperationState.CONFLICT),
        )
        database.outboxOperationDao().upsert(
            pendingOperation("t1", operationId = "op-3", sequence = 2)
                .copy(entityType = SyncEntityType.TASK),
        )

        val statuses = repository.observeSyncStatuses(ACCOUNT).first()

        assertEquals(CalendarSyncStatus.CONFLICT, statuses["e1"])
        assertNull(statuses["t1"])
    }

    @Test
    fun availableCalendarsSkipsDeletedEntriesAndSurfacesFailures() = runTest {
        enqueue(
            okBody(
                calendarsJson(
                    """{"id":"cal-1","summary":"One","timeZone":"UTC"}""",
                    """{"id":"cal-2","summary":"Two","deleted":true}""",
                ),
            ),
        )

        val result = repository.availableCalendars(ACCOUNT)

        assertEquals(listOf("cal-1"), result.calendars.map { it.calendarId })
        assertNull(result.failure)

        enqueue(MockResponse.Builder().code(401).build())
        assertEquals(CalendarFailure.Unauthorized(), repository.availableCalendars(ACCOUNT).failure)
    }

    @Test
    fun selectAndDeselectCalendarUpdateTheSelection() = runTest {
        seedAccount()

        repository.selectCalendar(ACCOUNT, "primary", "Primary")
        assertEquals(
            listOf("primary"),
            repository.observeSelectedCalendars(ACCOUNT).first().map { it.calendarId },
        )

        repository.deselectCalendar(ACCOUNT, "primary")
        assertTrue(repository.observeSelectedCalendars(ACCOUNT).first().isEmpty())
    }

    private suspend fun seedAccount() {
        database.accountDao().upsert(AccountEntity(ACCOUNT, "user@example.com", null, NOW))
    }

    private suspend fun seedSelection(calendarId: String, summary: String = calendarId) {
        database.integrationSelectionDao()
            .upsertCalendar(SelectedCalendarEntity(ACCOUNT, calendarId, summary))
    }

    private suspend fun seedEvent(
        id: String,
        calendarId: String = "primary",
        startAt: Instant = NOW.plusSeconds(3_600),
        remoteVersion: String? = null,
        isDeleted: Boolean = false,
    ) {
        database.calendarEventDao().upsert(
            CalendarEventEntity(
                id = id,
                accountId = ACCOUNT,
                calendarId = calendarId,
                summary = "Standup",
                startAt = startAt,
                endAt = startAt.plusSeconds(3_600),
                timeZone = "UTC",
                description = null,
                reminderMinutes = null,
                updatedAt = NOW,
                remoteId = id,
                remoteVersion = remoteVersion,
                isDeleted = isDeleted,
            ),
        )
    }

    private fun pendingOperation(
        localId: String,
        operationId: String = "op-1",
        sequence: Long = 0,
    ): OutboxOperationEntity = OutboxOperationEntity(
        operationId = operationId,
        sequence = sequence,
        accountId = ACCOUNT,
        entityType = SyncEntityType.CALENDAR_EVENT,
        entityLocalId = localId,
        operationType = OutboxOperationType.UPDATE,
        payloadJson = "{}",
        basePayloadJson = null,
        remoteVersion = null,
        state = OutboxOperationState.PENDING,
        attemptCount = 0,
        nextAttemptAt = NOW,
        lastError = null,
        createdAt = NOW,
        updatedAt = NOW,
    )

    private fun draft(
        summary: String = "Planning",
        description: String? = "Agenda",
        reminderMinutes: Int? = 10,
    ): CalendarEventDraft = CalendarEventDraft(
        summary = summary,
        description = description,
        start = "2026-01-03T10:00:00Z",
        end = "2026-01-03T11:00:00Z",
        timeZone = "UTC",
        reminderMinutes = reminderMinutes,
    )

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private fun calendarsPage(vararg ids: String): String = calendarsJson(
        *ids.map { """{"id":"$it","summary":"$it","timeZone":"UTC"}""" }.toTypedArray(),
    )

    private fun calendarsJson(vararg entries: String): String =
        """{"items":[${entries.joinToString(",")}]}"""

    private fun eventsPage(vararg items: String): String = """{"items":[${items.joinToString(",")}]}"""

    private fun eventJson(id: String, status: String? = null): String {
        val statusField = status?.let { ",\"status\":\"$it\"" }.orEmpty()
        return """{"id":"$id","etag":"\"etag-$id\"","summary":"Remote"$statusField,
            "start":{"dateTime":"2026-01-03T10:00:00Z","timeZone":"UTC"},
            "end":{"dateTime":"2026-01-03T11:00:00Z","timeZone":"UTC"}}"""
            .trimIndent()
            .replace("\n", "")
    }

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-01-02T09:00:00Z")
        val WINDOW_FROM: Instant = NOW.minusSeconds(86_400)
        val WINDOW_UNTIL: Instant = NOW.plusSeconds(10 * 86_400L)
    }
}
