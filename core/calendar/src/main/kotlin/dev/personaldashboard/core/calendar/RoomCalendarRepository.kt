package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.calendar.api.CalendarEventsRead
import dev.personaldashboard.core.calendar.api.CalendarRemoteReader
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.database.outbox.OutboxTarget
import dev.personaldashboard.core.database.outbox.RemoteBaseline
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.database.transaction.MutationScope
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SelectedCalendar
import dev.personaldashboard.core.model.SyncEntityType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Offline-first calendar repository: Room is the only observable source and each
 * mutation commits the event with its outbox operation. The remote read path
 * refreshes the local window and never overwrites a row that still has unsynced
 * work.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomCalendarRepository @Inject constructor(
    private val database: PDashDatabase,
    private val transaction: LocalMutationTransaction,
    private val reader: CalendarRemoteReader,
    private val clock: Clock,
) : CalendarRepository {

    override fun observeSelectedCalendars(accountId: String): Flow<List<SelectedCalendar>> =
        database.integrationSelectionDao().observeCalendars(accountId).map { calendars ->
            calendars.map { it.toDomain() }
        }

    override fun observeWindow(
        accountId: String,
        from: Instant,
        until: Instant,
    ): Flow<List<CalendarEvent>> =
        observeSelectedCalendars(accountId).flatMapLatest { calendars ->
            if (calendars.isEmpty()) {
                flowOf(emptyList())
            } else {
                val flows = calendars.map { calendar ->
                    database.calendarEventDao()
                        .observeRange(accountId, calendar.calendarId, from, until)
                        .map { rows -> rows.map(CalendarEventEntity::toDomain) }
                }
                combine(flows) { perCalendar -> perCalendar.flatMap { it }.sortedBy { it.startAt } }
            }
        }

    override fun observeSyncStatuses(accountId: String): Flow<Map<String, CalendarSyncStatus>> =
        database.outboxOperationDao().observeAll(accountId).map(CalendarSyncStatusMapper::map)

    override suspend fun availableCalendars(accountId: String): CalendarListResult =
        reader.listCalendars(accountId)

    override suspend fun selectCalendar(accountId: String, calendarId: String, summary: String) {
        val calendar = SelectedCalendar(
            accountId = accountId,
            calendarId = calendarId,
            summary = summary,
        )
        database.integrationSelectionDao().upsertCalendar(calendar.toEntity())
    }

    override suspend fun deselectCalendar(accountId: String, calendarId: String) {
        database.integrationSelectionDao().deleteCalendar(accountId, calendarId)
    }

    override suspend fun refresh(accountId: String): CalendarRefreshResult {
        val calendars = database.integrationSelectionDao().getCalendars(accountId)
        if (calendars.isEmpty()) return CalendarRefreshResult(CalendarRefreshOutcome.SUCCESS)

        val now = Instant.now(clock)
        val from = now.minus(Duration.ofDays(CalendarEndpoints.WINDOW_DAYS_PAST))
        val until = now.plus(Duration.ofDays(CalendarEndpoints.WINDOW_DAYS_FUTURE))
        val zones = reader.timeZoneMap()
        val protected = database.protectedLocalIds(accountId)

        var succeeded = 0
        val failures = mutableListOf<CalendarFailure>()
        calendars.forEach { calendar ->
            val read = reader.readEvents(
                accountId = accountId,
                calendarId = calendar.calendarId,
                from = from,
                until = until,
                fallbackTimeZone = zones[calendar.calendarId],
            )
            if (read.failure != null) {
                failures += read.failure
                return@forEach
            }
            succeeded++
            applyRead(
                accountId = accountId,
                window = WindowRead(calendar.calendarId, from, until, read),
                protected = protected,
            )
        }

        val outcome = when {
            succeeded == calendars.size -> CalendarRefreshOutcome.SUCCESS
            succeeded == 0 -> CalendarRefreshOutcome.FAILED
            else -> CalendarRefreshOutcome.PARTIAL
        }
        return CalendarRefreshResult(outcome = outcome, failures = failures)
    }

    override suspend fun createEvent(
        accountId: String,
        calendarId: String,
        draft: CalendarEventDraft,
    ): CalendarEvent? = run {
        val validated = (CalendarEventDraftValidator.validate(draft) as? CalendarEventDraftResult.Valid)
            ?.draft ?: return@run null
        val selected = database.integrationSelectionDao()
            .getCalendars(accountId)
            .any { it.calendarId == calendarId }
        if (!selected) return@run null

        val now = Instant.now(clock)
        transaction.commit {
            val event = CalendarEvent(
                id = CalendarEventIds.newEventId(),
                accountId = accountId,
                calendarId = calendarId,
                summary = validated.summary,
                startAt = validated.startAt,
                endAt = validated.endAt,
                timeZone = validated.timeZone.id,
                description = validated.description,
                reminderMinutes = validated.reminderMinutes,
                updatedAt = now,
            )
            calendarEvents.upsert(event.toEntity())
            outbox.enqueue(
                target = event.outboxTarget(),
                operationType = OutboxOperationType.CREATE,
                payloadJson = CalendarEventPayloadCodec.encode(event),
                now = now,
            )
            event
        }
    }

    override suspend fun updateEvent(
        accountId: String,
        eventId: String,
        draft: CalendarEventDraft,
    ): CalendarEvent? {
        val validated = (CalendarEventDraftValidator.validate(draft) as? CalendarEventDraftResult.Valid)
            ?.draft ?: return null
        val now = Instant.now(clock)
        return transaction.commit {
            val existing = calendarEvents.getById(accountId, eventId)?.toDomain()
            if (existing == null || existing.isDeleted) return@commit null
            val updated = existing.copy(
                summary = validated.summary,
                description = validated.description,
                startAt = validated.startAt,
                endAt = validated.endAt,
                timeZone = validated.timeZone.id,
                reminderMinutes = validated.reminderMinutes,
                updatedAt = now,
            )
            calendarEvents.upsert(updated.toEntity())
            enqueueMutation(existing, updated, OutboxOperationType.UPDATE, now)
            updated
        }
    }

    override suspend fun deleteEvent(accountId: String, eventId: String) {
        val now = Instant.now(clock)
        transaction.commit {
            val existing = calendarEvents.getById(accountId, eventId)?.toDomain()
            if (existing == null || existing.isDeleted) return@commit
            val tombstone = existing.copy(isDeleted = true, updatedAt = now)
            calendarEvents.upsert(tombstone.toEntity())
            enqueueMutation(existing, tombstone, OutboxOperationType.DELETE, now)
        }
    }

    private suspend fun MutationScope.enqueueMutation(
        base: CalendarEvent,
        updated: CalendarEvent,
        operationType: OutboxOperationType,
        now: Instant,
    ) {
        outbox.enqueue(
            target = updated.outboxTarget(),
            operationType = operationType,
            payloadJson = CalendarEventPayloadCodec.encode(updated),
            baseline = RemoteBaseline(
                payloadJson = CalendarEventPayloadCodec.encode(base),
                remoteVersion = base.remoteVersion,
            ),
            now = now,
        )
    }

    private suspend fun applyRead(
        accountId: String,
        window: WindowRead,
        protected: Set<String>,
    ) {
        val calendarId = window.calendarId
        val dao = database.calendarEventDao()
        val localWindow = dao.observeRange(accountId, calendarId, window.from, window.until).first()
        val remoteIds = mutableSetOf<String>()

        window.read.items.forEach { remote ->
            val event = remote.event
            remoteIds += event.id
            if (event.id in protected) return@forEach
            val existsLocally = dao.getById(accountId, event.id) != null
            // A cancelled event with no local row has nothing to tombstone.
            if (remote.cancelled && !existsLocally) return@forEach
            dao.upsert(event.toEntity())
        }

        if (window.read.complete) {
            localWindow
                .filter { it.remoteId != null && it.id !in remoteIds && it.id !in protected }
                .forEach { dao.deleteById(accountId, it.id) }
        }
    }
}

private data class WindowRead(
    val calendarId: String,
    val from: Instant,
    val until: Instant,
    val read: CalendarEventsRead,
)

private suspend fun PDashDatabase.protectedLocalIds(accountId: String): Set<String> =
    outboxOperationDao().observeAll(accountId).first()
        .filter { it.entityType == SyncEntityType.CALENDAR_EVENT }
        .map { it.entityLocalId }
        .toSet()

private fun CalendarEvent.outboxTarget(): OutboxTarget = OutboxTarget(
    accountId = accountId,
    entityType = SyncEntityType.CALENDAR_EVENT,
    entityLocalId = id,
)
