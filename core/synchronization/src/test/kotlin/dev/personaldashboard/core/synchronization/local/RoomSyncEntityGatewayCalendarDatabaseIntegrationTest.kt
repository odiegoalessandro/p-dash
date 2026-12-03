package dev.personaldashboard.core.synchronization.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class RoomSyncEntityGatewayCalendarDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase
    private lateinit var gateway: RoomSyncEntityGateway

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        gateway = RoomSyncEntityGateway(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun applyRemoteIdentityWritesTheReferenceTheEngineReadsBack() = runTest {
        seed()
        assertEquals(
            RemoteReference(remoteId = null, remoteVersion = null),
            gateway.remoteReference(ACCOUNT_ID, SyncEntityType.CALENDAR_EVENT, EVENT_ID),
        )

        gateway.applyRemoteIdentity(
            ACCOUNT_ID,
            SyncEntityType.CALENDAR_EVENT,
            EVENT_ID,
            RemoteEntity("remote-event-1", "etag-1"),
        )

        assertEquals(
            RemoteReference(remoteId = "remote-event-1", remoteVersion = "etag-1"),
            gateway.remoteReference(ACCOUNT_ID, SyncEntityType.CALENDAR_EVENT, EVENT_ID),
        )
    }

    @Test
    fun applyPayloadWritesTheMergedEvent() = runTest {
        seed()
        val merged = event(summary = "Dentist (moved)", reminderMinutes = 15)

        gateway.applyPayload(
            ACCOUNT_ID,
            SyncEntityType.CALENDAR_EVENT,
            EVENT_ID,
            CalendarEventPayloadCodec.encode(merged),
            RemoteEntity("remote-event-1", "etag-2"),
        )

        val stored = database.calendarEventDao().getById(ACCOUNT_ID, EVENT_ID)
        assertEquals("Dentist (moved)", stored?.summary)
        assertEquals(15, stored?.reminderMinutes)
        assertEquals(NOW.plusSeconds(7_200), stored?.startAt)
        assertEquals("remote-event-1", stored?.remoteId)
        assertEquals("etag-2", stored?.remoteVersion)
    }

    @Test
    fun applyPayloadPersistsARemoteTombstone() = runTest {
        seed()

        gateway.applyPayload(
            ACCOUNT_ID,
            SyncEntityType.CALENDAR_EVENT,
            EVENT_ID,
            CalendarEventPayloadCodec.encode(event(isDeleted = true)),
            RemoteEntity("remote-event-1", "etag-3"),
        )

        assertTrue(database.calendarEventDao().getById(ACCOUNT_ID, EVENT_ID)?.isDeleted == true)
    }

    @Test
    fun deleteLocalRemovesTheTombstoneRow() = runTest {
        seed()

        gateway.deleteLocal(ACCOUNT_ID, SyncEntityType.CALENDAR_EVENT, EVENT_ID)

        assertNull(database.calendarEventDao().getById(ACCOUNT_ID, EVENT_ID))
    }

    private suspend fun seed() {
        database.accountDao().upsert(
            AccountEntity(
                id = ACCOUNT_ID,
                email = "$ACCOUNT_ID@example.com",
                displayName = null,
                updatedAt = NOW,
            ),
        )
        database.calendarEventDao().upsert(
            CalendarEventEntity(
                id = EVENT_ID,
                accountId = ACCOUNT_ID,
                calendarId = "calendar-1",
                summary = "Dentist",
                startAt = NOW,
                endAt = NOW.plusSeconds(3_600),
                timeZone = "America/Sao_Paulo",
                description = null,
                reminderMinutes = 30,
                updatedAt = NOW,
                remoteId = null,
                remoteVersion = null,
                isDeleted = false,
            ),
        )
    }

    private fun event(
        summary: String = "Dentist",
        reminderMinutes: Int? = 30,
        isDeleted: Boolean = false,
    ): CalendarEvent = CalendarEvent(
        id = EVENT_ID,
        accountId = ACCOUNT_ID,
        calendarId = "calendar-1",
        summary = summary,
        startAt = NOW.plusSeconds(7_200),
        endAt = NOW.plusSeconds(10_800),
        timeZone = "America/Sao_Paulo",
        description = "Bring insurance card",
        reminderMinutes = reminderMinutes,
        updatedAt = NOW,
        remoteId = "remote-event-1",
        remoteVersion = "etag-1",
        isDeleted = isDeleted,
    )

    private companion object {
        const val ACCOUNT_ID = "account-1"
        const val EVENT_ID = "event-1"
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
    }
}
