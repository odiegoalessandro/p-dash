package dev.personaldashboard.core.synchronization.local

import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.database.sync.CalendarEventPayloadCodec
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import java.time.Instant
import java.time.LocalDate

/** The remote side of a local entity, as currently stored in Room. */
data class RemoteReference(val remoteId: String?, val remoteVersion: String?)

/**
 * Applies the remote side of a successful operation to the local mirror. Every
 * synchronised entity type has a local row, so identity, tombstones and merged
 * payloads are written back instead of only acknowledging the outbox row.
 */
class RoomSyncEntityGateway(private val database: PDashDatabase) {
    suspend fun remoteReference(
        accountId: String,
        entityType: SyncEntityType,
        localId: String,
    ): RemoteReference? = when (entityType) {
        SyncEntityType.TASK -> database.taskDao().getById(accountId, localId)?.let {
            RemoteReference(it.remoteId, it.remoteVersion)
        }
        SyncEntityType.TASK_LIST -> database.taskListDao().getById(accountId, localId)?.let {
            RemoteReference(it.remoteId, it.remoteVersion)
        }
        SyncEntityType.CALENDAR_EVENT -> database.calendarEventDao().getById(accountId, localId)?.let {
            RemoteReference(it.remoteId, it.remoteVersion)
        }
    }

    suspend fun applyRemoteIdentity(
        accountId: String,
        entityType: SyncEntityType,
        localId: String,
        remote: RemoteEntity,
    ) {
        when (entityType) {
            SyncEntityType.TASK -> database.taskDao()
                .applyRemoteIdentity(accountId, localId, remote.remoteId, remote.remoteVersion)
            SyncEntityType.TASK_LIST -> database.taskListDao()
                .applyRemoteIdentity(accountId, localId, remote.remoteId, remote.remoteVersion)
            SyncEntityType.CALENDAR_EVENT -> database.calendarEventDao()
                .applyRemoteIdentity(accountId, localId, remote.remoteId, remote.remoteVersion)
        }
    }

    suspend fun deleteLocal(accountId: String, entityType: SyncEntityType, localId: String) {
        when (entityType) {
            SyncEntityType.TASK -> database.taskDao().deleteById(accountId, localId)
            SyncEntityType.TASK_LIST -> database.taskListDao().deleteById(accountId, localId)
            SyncEntityType.CALENDAR_EVENT -> database.calendarEventDao().deleteById(accountId, localId)
        }
    }

    /**
     * Writes a payload returned by the remote (either a clean three-way merge or
     * the version the user picked) onto the local mirror, keeping [remote] as the
     * new synchronization identity.
     */
    suspend fun applyPayload(
        accountId: String,
        entityType: SyncEntityType,
        localId: String,
        payloadJson: String,
        remote: RemoteEntity,
    ) {
        when (entityType) {
            SyncEntityType.TASK -> {
                val task = payloadToTask(accountId, localId, payloadJson, remote)
                database.taskDao().upsert(task.toEntity())
            }
            SyncEntityType.TASK_LIST -> applyRemoteIdentity(accountId, entityType, localId, remote)
            SyncEntityType.CALENDAR_EVENT -> {
                val event = payloadToCalendarEvent(accountId, localId, payloadJson, remote)
                database.calendarEventDao().upsert(event.toEntity())
            }
        }
    }

    private fun payloadToTask(
        accountId: String,
        localId: String,
        payloadJson: String,
        remote: RemoteEntity,
    ): Task {
        val payload = TaskPayloadCodec.decode(payloadJson)
        return Task(
            id = localId,
            accountId = accountId,
            taskListId = payload.taskListId,
            title = payload.title,
            updatedAt = Instant.parse(payload.updatedAt),
            notes = payload.notes,
            dueDate = payload.dueDate?.let(LocalDate::parse),
            status = TaskStatus.valueOf(payload.status),
            position = payload.position,
            remoteId = remote.remoteId,
            remoteVersion = remote.remoteVersion,
            isDeleted = payload.isDeleted,
        )
    }

    private fun payloadToCalendarEvent(
        accountId: String,
        localId: String,
        payloadJson: String,
        remote: RemoteEntity,
    ): CalendarEvent {
        val payload = CalendarEventPayloadCodec.decode(payloadJson)
        return CalendarEvent(
            id = localId,
            accountId = accountId,
            calendarId = payload.calendarId,
            summary = payload.summary,
            startAt = Instant.parse(payload.startAt),
            endAt = Instant.parse(payload.endAt),
            timeZone = payload.timeZone,
            description = payload.description,
            reminderMinutes = payload.reminderMinutes,
            updatedAt = Instant.parse(payload.updatedAt),
            remoteId = remote.remoteId,
            remoteVersion = remote.remoteVersion,
            isDeleted = payload.isDeleted,
        )
    }
}
