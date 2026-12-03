package dev.personaldashboard.sync

import dev.personaldashboard.core.calendar.sync.CalendarSyncRemoteAdapter
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSnapshot
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import dev.personaldashboard.core.tasks.sync.TasksSyncRemotePort
import javax.inject.Inject

/**
 * Dispatches the outbox's remote boundary to the owning integration: Tasks and
 * task lists go to the Google Tasks port, calendar events to the Calendar port.
 *
 * The core module leaves [SyncRemotePort] unbound so each integration exposes its
 * own type; this composite is the single binding the app provides, deciding by
 * [SyncEntityType] instead of silently picking one backend.
 */
class CompositeSyncRemotePort @Inject constructor(
    private val tasksPort: TasksSyncRemotePort,
    private val calendarPort: CalendarSyncRemoteAdapter,
) : SyncRemotePort {

    override fun supportsClientGeneratedId(entityType: SyncEntityType): Boolean =
        portFor(entityType).supportsClientGeneratedId(entityType)

    override suspend fun fetch(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
    ): RemoteSnapshot? = portFor(entityType).fetch(accountId, entityType, remoteId)

    override suspend fun create(
        accountId: String,
        entityType: SyncEntityType,
        clientId: String?,
        payloadJson: String,
    ): RemoteEntity = portFor(entityType).create(accountId, entityType, clientId, payloadJson)

    override suspend fun update(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        payloadJson: String,
        expectedVersion: String?,
    ): RemoteEntity =
        portFor(entityType).update(accountId, entityType, remoteId, payloadJson, expectedVersion)

    override suspend fun delete(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        expectedVersion: String?,
    ) = portFor(entityType).delete(accountId, entityType, remoteId, expectedVersion)

    override suspend fun findCreateCandidates(
        accountId: String,
        entityType: SyncEntityType,
        payloadJson: String,
    ): List<RemoteEntity> =
        portFor(entityType).findCreateCandidates(accountId, entityType, payloadJson)

    private fun portFor(entityType: SyncEntityType): SyncRemotePort = when (entityType) {
        SyncEntityType.TASK,
        SyncEntityType.TASK_LIST,
        -> tasksPort
        SyncEntityType.CALENDAR_EVENT -> calendarPort
    }
}
