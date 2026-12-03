package dev.personaldashboard.core.synchronization.conflict

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.SyncConflictEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.ConflictResolution
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncConflictKind
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.failure.SyncFailure
import dev.personaldashboard.core.synchronization.local.RoomSyncEntityGateway
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.Instant
import java.util.UUID

/**
 * Durable conflict storage and manual resolution.
 *
 * Recording a conflict keeps both payloads and the base snapshot, so resolving
 * it never loses data. Resolving in favor of the local version re-queues the
 * operation (recreating the entity when the remote copy was deleted); resolving
 * in favor of the remote applies its payload and drops the conflicting operation.
 */
class SyncConflictService(
    private val database: PDashDatabase,
    private val gateway: RoomSyncEntityGateway = RoomSyncEntityGateway(database),
    private val clock: Clock = Clock.systemUTC(),
) {
    fun observeUnresolved(accountId: String): Flow<List<SyncConflictEntity>> =
        database.syncConflictDao().observeUnresolved(accountId)

    /** Persists the conflict and marks its operation as stopped in one transaction. */
    internal suspend fun record(
        operation: OutboxOperationEntity,
        draft: ConflictDraft,
        failure: SyncFailure,
        now: Instant,
    ) {
        val conflict = SyncConflictEntity(
            conflictId = UUID.randomUUID().toString(),
            accountId = operation.accountId,
            entityType = operation.entityType,
            entityLocalId = operation.entityLocalId,
            operationId = operation.operationId,
            kind = draft.kind,
            localPayloadJson = draft.localPayloadJson,
            remotePayloadJson = draft.remotePayloadJson,
            basePayloadJson = draft.basePayloadJson,
            remoteVersion = draft.remoteVersion,
            conflictingFields = draft.conflictingFields.takeIf { it.isNotEmpty() }?.joinToString(SEPARATOR),
            createdAt = now,
            resolvedAt = null,
            resolution = null,
        )
        database.withTransaction {
            database.syncConflictDao().insert(conflict)
            database.outboxProcessorDao().markConflict(
                accountId = operation.accountId,
                operationId = operation.operationId,
                lastError = failure.toLastError(),
                now = now,
            )
        }
    }

    /** Applies the user's choice and lets the next run send the surviving version. */
    suspend fun resolve(accountId: String, conflictId: String, resolution: ConflictResolution) {
        val now = Instant.now(clock)
        database.withTransaction {
            val conflict = database.syncConflictDao().getById(accountId, conflictId) ?: return@withTransaction
            if (conflict.resolvedAt != null) return@withTransaction
            val operation = database.outboxOperationDao().getById(accountId, conflict.operationId)
            when (resolution) {
                ConflictResolution.LOCAL -> applyLocal(conflict, operation, now)
                ConflictResolution.REMOTE -> applyRemote(conflict, operation)
            }
            database.syncConflictDao().markResolved(accountId, conflictId, resolution, now)
        }
    }

    private suspend fun applyLocal(
        conflict: SyncConflictEntity,
        operation: OutboxOperationEntity?,
        now: Instant,
    ) {
        if (operation == null) return
        val requeued = when (conflict.kind) {
            SyncConflictKind.FIELD_CONFLICT -> adoptRemoteVersion(conflict, operation)
            SyncConflictKind.CONCURRENT_DELETION -> resolveDeletionLocally(conflict, operation)
        }
        database.outboxOperationDao().upsert(
            requeued.copy(
                state = OutboxOperationState.PENDING,
                attemptCount = 0,
                nextAttemptAt = now,
                lastError = null,
                updatedAt = now,
            ),
        )
    }

    /** Re-bases the local edit on the remote version so the next send is clean. */
    private suspend fun adoptRemoteVersion(
        conflict: SyncConflictEntity,
        operation: OutboxOperationEntity,
    ): OutboxOperationEntity {
        val version = conflict.remoteVersion
        if (version != null && conflict.entityType == SyncEntityType.TASK) {
            database.taskDao().updateRemoteVersion(conflict.accountId, conflict.entityLocalId, version)
        }
        return operation.copy(remoteVersion = version ?: operation.remoteVersion)
    }

    private suspend fun resolveDeletionLocally(
        conflict: SyncConflictEntity,
        operation: OutboxOperationEntity,
    ): OutboxOperationEntity {
        if (isLocalTombstone(conflict)) {
            // The user wanted a delete; refresh the version so it wins over the edit.
            val version = conflict.remoteVersion
            if (version != null && conflict.entityType == SyncEntityType.TASK) {
                database.taskDao().updateRemoteVersion(conflict.accountId, conflict.entityLocalId, version)
            }
            return operation.copy(remoteVersion = version ?: operation.remoteVersion)
        }
        // The remote was deleted but local data survives; recreate it remotely.
        if (conflict.entityType == SyncEntityType.TASK) {
            database.taskDao().clearRemoteIdentity(conflict.accountId, conflict.entityLocalId)
        }
        return operation.copy(
            operationType = OutboxOperationType.CREATE,
            payloadJson = conflict.localPayloadJson,
            basePayloadJson = null,
            remoteVersion = null,
        )
    }

    private suspend fun applyRemote(
        conflict: SyncConflictEntity,
        operation: OutboxOperationEntity?,
    ) {
        val remotePayload = conflict.remotePayloadJson
        if (remotePayload == null || isRemoteTombstone(conflict, remotePayload)) {
            gateway.deleteLocal(conflict.accountId, conflict.entityType, conflict.entityLocalId)
        } else {
            val reference = gateway.remoteReference(conflict.accountId, conflict.entityType, conflict.entityLocalId)
            if (reference?.remoteId != null) {
                gateway.applyPayload(
                    accountId = conflict.accountId,
                    entityType = conflict.entityType,
                    localId = conflict.entityLocalId,
                    payloadJson = remotePayload,
                    remote = RemoteEntity(
                        remoteId = reference.remoteId,
                        remoteVersion = conflict.remoteVersion ?: reference.remoteVersion,
                    ),
                )
            }
        }
        operation?.let { database.outboxOperationDao().deleteById(conflict.accountId, it.operationId) }
    }

    private fun isLocalTombstone(conflict: SyncConflictEntity): Boolean =
        conflict.entityType == SyncEntityType.TASK && TaskPayloadCodec.decode(conflict.localPayloadJson).isDeleted

    private fun isRemoteTombstone(conflict: SyncConflictEntity, payloadJson: String): Boolean =
        conflict.entityType == SyncEntityType.TASK && TaskPayloadCodec.decode(payloadJson).isDeleted

    private companion object {
        const val SEPARATOR = ","
    }
}
