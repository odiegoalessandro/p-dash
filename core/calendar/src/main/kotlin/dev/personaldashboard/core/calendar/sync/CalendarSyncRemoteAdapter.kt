package dev.personaldashboard.core.calendar.sync

import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.CalendarEventIds
import dev.personaldashboard.core.calendar.api.CalendarApi
import dev.personaldashboard.core.calendar.api.CalendarEventDto
import dev.personaldashboard.core.calendar.api.parseInstant
import dev.personaldashboard.core.calendar.api.toRemoteCalendarEvent
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.sync.CalendarEventPayload
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSnapshot
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import javax.inject.Inject

/**
 * [SyncRemotePort] over Google Calendar v3 for [SyncEntityType.CALENDAR_EVENT].
 *
 * The local event id is a valid base32hex client id, so it doubles as the remote
 * id. That lets a fetch resolve the owning calendar from the local row even when
 * the engine only passes the remote id.
 *
 * The adapter is deliberately not bound to [SyncRemotePort] here: ticket 10
 * composes the task and calendar ports behind one dispatcher.
 */
class CalendarSyncRemoteAdapter @Inject constructor(
    private val api: CalendarApi,
    private val errorMapper: CalendarErrorMapper,
    private val database: PDashDatabase,
) : SyncRemotePort {

    override fun supportsClientGeneratedId(entityType: SyncEntityType): Boolean =
        entityType == SyncEntityType.CALENDAR_EVENT

    override suspend fun fetch(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
    ): RemoteSnapshot? = run {
        requireCalendar(entityType)
        val local = resolveLocal(accountId, remoteId) ?: return@run null
        val dto = getEventDto(local.calendarId, remoteId)
            ?: return@run null
        if (dto.status == CalendarEndpoints.STATUS_CANCELLED) return@run null

        val mapped = dto.toRemoteCalendarEvent(accountId, local.calendarId, local.timeZone)
            ?: return@run null
        val event = mapped.event.copy(id = remoteId, remoteId = remoteId)
        RemoteSnapshot(
            remoteId = remoteId,
            remoteVersion = dto.etag,
            payloadJson = CalendarEventPayloadCodec.encode(event),
        )
    }

    override suspend fun create(
        accountId: String,
        entityType: SyncEntityType,
        clientId: String?,
        payloadJson: String,
    ): RemoteEntity = run {
        requireCalendar(entityType)
        val payload = decodePayload(payloadJson)
        val calendarId = payload.calendarId
        if (calendarId.isBlank()) throw invalidPayload()

        val candidateId = CalendarEventIds.normalize(payload.remoteId)
            ?: CalendarEventIds.normalize(clientId)
            ?: CalendarEventIds.normalize(payload.id)
            ?: CalendarEventIds.newEventId()

        // A create that timed out may still have landed; GET before writing.
        getEventDto(calendarId, candidateId)?.toRemoteEntity()?.let { return@run it }

        val response = translating {
            api.insertEvent(
                calendarId = calendarId,
                sendUpdates = CalendarEndpoints.SEND_UPDATES,
                body = payload.toInsertBody(candidateId),
            )
        }
        if (response.isSuccessful) {
            return@run response.body()?.toRemoteEntity() ?: RemoteEntity(candidateId)
        }
        if (response.code() == CalendarEndpoints.STATUS_CONFLICT) {
            getEventDto(calendarId, candidateId)?.toRemoteEntity()?.let { return@run it }
            throw RemoteSyncException(
                CalendarEndpoints.STATUS_CONFLICT,
                "The calendar event was created concurrently.",
            )
        }
        throw httpError(response)
    }

    override suspend fun update(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        payloadJson: String,
        expectedVersion: String?,
    ): RemoteEntity {
        requireCalendar(entityType)
        val payload = decodePayload(payloadJson)
        val calendarId = resolveCalendarId(accountId, remoteId, payload)

        val current = getEventDto(calendarId, remoteId)
            ?: throw RemoteSyncException(
                CalendarEndpoints.STATUS_NOT_FOUND,
                "The calendar event no longer exists.",
            )
        if (!current.isWritableSimpleEvent()) throw notWritable()

        val response = translating {
            api.patchEvent(
                calendarId = calendarId,
                eventId = remoteId,
                sendUpdates = CalendarEndpoints.SEND_UPDATES,
                ifMatch = expectedVersion ?: current.etag ?: "*",
                body = payload.toPatchBody(),
            )
        }
        if (response.isSuccessful) {
            return response.body()?.toRemoteEntity()
                ?: RemoteEntity(remoteId, current.etag)
        }
        throw httpError(response)
    }

    override suspend fun delete(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        expectedVersion: String?,
    ) {
        requireCalendar(entityType)
        val local = resolveLocal(accountId, remoteId)
            ?: return // No calendar to address: nothing remote to delete.
        val current = getEventDto(local.calendarId, remoteId)
            ?: return // Already gone.
        if (!current.isWritableSimpleEvent()) throw notWritable()

        val response = translating {
            api.deleteEvent(
                calendarId = local.calendarId,
                eventId = remoteId,
                sendUpdates = CalendarEndpoints.SEND_UPDATES,
                ifMatch = expectedVersion ?: current.etag ?: "*",
            )
        }
        if (!response.isSuccessful &&
            response.code() != CalendarEndpoints.STATUS_NOT_FOUND &&
            response.code() != CalendarEndpoints.STATUS_GONE
        ) {
            throw httpError(response)
        }
    }

    override suspend fun findCreateCandidates(
        accountId: String,
        entityType: SyncEntityType,
        payloadJson: String,
    ): List<RemoteEntity> {
        requireCalendar(entityType)
        val payload = decodePayload(payloadJson)
        val calendarId = payload.calendarId
        if (calendarId.isBlank()) return emptyList()

        val candidates = mutableListOf<RemoteEntity>()
        val directId = CalendarEventIds.normalize(payload.remoteId)
            ?: CalendarEventIds.normalize(payload.id)
        if (directId != null) {
            getEventDto(calendarId, directId)?.toRemoteEntity()?.let(candidates::add)
        }

        val start = parseInstant(payload.startAt)
        val end = parseInstant(payload.endAt)
        if (start != null && end != null) {
            val lookback = java.time.Duration.ofMinutes(CalendarEndpoints.CANDIDATE_LOOKBACK_MINUTES)
            val response = translating {
                api.listEvents(
                    calendarId = calendarId,
                    timeMin = start.minus(lookback).toString(),
                    timeMax = end.plus(lookback).toString(),
                    options = CalendarEndpoints.eventListQuery(showDeleted = false, pageToken = null),
                )
            }
            if (!response.isSuccessful) throw httpError(response)
            response.body()?.items
                ?.filter { it.matchesEvent(payload.summary, start, end) }
                ?.mapNotNull { it.toRemoteEntity() }
                ?.let(candidates::addAll)
        }
        return candidates.distinctBy { it.remoteId }
    }

    private suspend fun resolveLocal(accountId: String, remoteId: String): CalendarEvent? = run {
        val dao = database.calendarEventDao()
        dao.getById(accountId, remoteId)?.let { return@run it.toDomain() }
        val from = Instant.parse(CalendarEndpoints.LOCAL_RANGE_START)
        val until = Instant.parse(CalendarEndpoints.LOCAL_RANGE_END)
        database.integrationSelectionDao().getCalendars(accountId).forEach { calendar ->
            dao.observeRange(accountId, calendar.calendarId, from, until).first()
                .firstOrNull { it.remoteId == remoteId }
                ?.let { return@run it.toDomain() }
        }
        null
    }

    private suspend fun resolveCalendarId(
        accountId: String,
        remoteId: String,
        payload: CalendarEventPayload,
    ): String {
        val calendarId = resolveLocal(accountId, remoteId)?.calendarId ?: payload.calendarId
        if (calendarId.isBlank()) throw invalidPayload()
        return calendarId
    }

    private suspend fun getEventDto(calendarId: String, eventId: String): CalendarEventDto? {
        val response = translating { api.getEvent(calendarId, eventId, timeZone = null) }
        if (response.isSuccessful) return response.body()
        return when (response.code()) {
            CalendarEndpoints.STATUS_NOT_FOUND,
            CalendarEndpoints.STATUS_GONE,
            -> null
            else -> throw httpError(response)
        }
    }

    private suspend fun <T> translating(block: suspend () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: SerializationException) {
        throw errorMapper.toRemoteSyncException(e) ?: e
    }

    private fun httpError(response: Response<*>): RemoteSyncException =
        errorMapper.toRemoteSyncException(HttpException(response))
            ?: RemoteSyncException(response.code(), "Calendar request failed.")

    private fun decodePayload(payloadJson: String): CalendarEventPayload = try {
        CalendarEventPayloadCodec.decode(payloadJson)
    } catch (_: SerializationException) {
        throw invalidPayload()
    }

    private fun requireCalendar(entityType: SyncEntityType) {
        require(entityType == SyncEntityType.CALENDAR_EVENT) {
            "CalendarSyncRemoteAdapter only handles calendar events"
        }
    }
}
