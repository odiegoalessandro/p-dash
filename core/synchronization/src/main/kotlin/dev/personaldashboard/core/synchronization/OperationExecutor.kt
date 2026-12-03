package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncConflictKind
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.conflict.ConflictDraft
import dev.personaldashboard.core.synchronization.conflict.MergeResult
import dev.personaldashboard.core.synchronization.conflict.TaskFieldMerger
import dev.personaldashboard.core.synchronization.failure.FailureDecision
import dev.personaldashboard.core.synchronization.failure.RemoteFailureClassifier
import dev.personaldashboard.core.synchronization.failure.SyncFailure
import dev.personaldashboard.core.synchronization.failure.SyncFailureCode
import dev.personaldashboard.core.synchronization.local.RoomSyncEntityGateway
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSnapshot
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import java.io.IOException

/**
 * Executes a single outbox operation against the remote, turning any divergence
 * it finds into an outcome the engine can commit.
 *
 * Updates and deletes fetch the remote copy first so a concurrent remote change
 * is detected before the local value overwrites it. A clean three-way merge is
 * sent as an ordinary update; a field changed on both sides, or a deletion that
 * races an edit, becomes a conflict that preserves both versions.
 */
internal class OperationExecutor(
    private val remote: SyncRemotePort,
    private val gateway: RoomSyncEntityGateway,
    private val classifier: RemoteFailureClassifier,
    private val merger: TaskFieldMerger = TaskFieldMerger(),
) {
    suspend fun execute(operation: OutboxOperationEntity): Outcome {
        val stableClientId = remote.supportsClientGeneratedId(operation.entityType)
        return try {
            when (operation.operationType) {
                OutboxOperationType.CREATE -> create(operation, stableClientId)
                OutboxOperationType.UPDATE -> update(operation)
                OutboxOperationType.DELETE -> delete(operation)
            }
        } catch (error: RemoteSyncException) {
            classifyFailure(operation, error, stableClientId)
        } catch (error: IOException) {
            classifyFailure(operation, error, stableClientId)
        }
    }

    private suspend fun create(operation: OutboxOperationEntity, stableClientId: Boolean): Outcome =
        Outcome.Success(
            remote.create(
                accountId = operation.accountId,
                entityType = operation.entityType,
                clientId = operation.operationId.takeIf { stableClientId },
                payloadJson = operation.payloadJson,
            ),
        )

    private suspend fun update(operation: OutboxOperationEntity): Outcome {
        val reference = gateway.remoteReference(operation.accountId, operation.entityType, operation.entityLocalId)
        val remoteId = reference?.remoteId
        return if (remoteId == null) {
            Outcome.Permanent(missingRemoteId(operation))
        } else {
            val expectedVersion = operation.remoteVersion ?: reference?.remoteVersion
            val snapshot = remote.fetch(operation.accountId, operation.entityType, remoteId)
            when {
                snapshot == null -> deletionConflict(operation, snapshot = null)
                hasDrifted(expectedVersion, snapshot) -> mergeAndSend(operation, remoteId, snapshot)
                else -> Outcome.Success(
                    remote.update(
                        accountId = operation.accountId,
                        entityType = operation.entityType,
                        remoteId = remoteId,
                        payloadJson = operation.payloadJson,
                        expectedVersion = snapshot.remoteVersion ?: expectedVersion,
                    ),
                )
            }
        }
    }

    private suspend fun delete(operation: OutboxOperationEntity): Outcome {
        val reference = gateway.remoteReference(operation.accountId, operation.entityType, operation.entityLocalId)
        val remoteId = reference?.remoteId
        return if (remoteId == null) {
            Outcome.Permanent(missingRemoteId(operation))
        } else {
            val expectedVersion = operation.remoteVersion ?: reference?.remoteVersion
            val snapshot = remote.fetch(operation.accountId, operation.entityType, remoteId)
            when {
                snapshot == null -> Outcome.Success(null)
                hasDrifted(expectedVersion, snapshot) -> deletionConflict(operation, snapshot)
                else -> {
                    remote.delete(
                        accountId = operation.accountId,
                        entityType = operation.entityType,
                        remoteId = remoteId,
                        expectedVersion = snapshot.remoteVersion ?: expectedVersion,
                    )
                    Outcome.Success(null)
                }
            }
        }
    }

    private suspend fun mergeAndSend(
        operation: OutboxOperationEntity,
        remoteId: String,
        snapshot: RemoteSnapshot,
    ): Outcome {
        val remotePayload = snapshot.payloadJson
        return if (remotePayload == null) {
            Outcome.Success(
                remote.update(
                    accountId = operation.accountId,
                    entityType = operation.entityType,
                    remoteId = remoteId,
                    payloadJson = operation.payloadJson,
                    expectedVersion = snapshot.remoteVersion,
                ),
            )
        } else if (operation.entityType == SyncEntityType.TASK && TaskPayloadCodec.decode(remotePayload).isDeleted) {
            deletionConflict(operation, snapshot)
        } else {
            when (val result = merger.merge(operation.basePayloadJson, operation.payloadJson, remotePayload)) {
                is MergeResult.Merged -> Outcome.Success(
                    remote = remote.update(
                        accountId = operation.accountId,
                        entityType = operation.entityType,
                        remoteId = remoteId,
                        payloadJson = result.payloadJson,
                        expectedVersion = snapshot.remoteVersion,
                    ),
                    mergedPayloadJson = result.payloadJson,
                )
                is MergeResult.Conflicted -> fieldConflict(operation, snapshot, result)
            }
        }
    }

    private fun fieldConflict(
        operation: OutboxOperationEntity,
        snapshot: RemoteSnapshot,
        result: MergeResult.Conflicted,
    ): Outcome = Outcome.Conflict(
        failure = SyncFailure(
            code = SyncFailureCode.CONFLICT,
            detail = "fields changed on both sides: ${result.fields.joinToString()}",
        ),
        draft = ConflictDraft(
            kind = SyncConflictKind.FIELD_CONFLICT,
            localPayloadJson = operation.payloadJson,
            remotePayloadJson = snapshot.payloadJson,
            basePayloadJson = operation.basePayloadJson,
            remoteVersion = snapshot.remoteVersion,
            conflictingFields = result.fields,
        ),
    )

    private fun deletionConflict(operation: OutboxOperationEntity, snapshot: RemoteSnapshot?): Outcome {
        val detail = when {
            snapshot == null -> "the remote copy was deleted before this change was sent"
            operation.operationType == OutboxOperationType.DELETE ->
                "the remote copy changed after the local delete began"
            else -> "the remote copy was deleted while this device still had changes"
        }
        return Outcome.Conflict(
            failure = SyncFailure(SyncFailureCode.CONFLICT, detail),
            draft = ConflictDraft(
                kind = SyncConflictKind.CONCURRENT_DELETION,
                localPayloadJson = operation.payloadJson,
                remotePayloadJson = snapshot?.payloadJson,
                basePayloadJson = operation.basePayloadJson,
                remoteVersion = snapshot?.remoteVersion,
            ),
        )
    }

    private suspend fun classifyFailure(
        operation: OutboxOperationEntity,
        error: Throwable,
        stableClientId: Boolean,
    ): Outcome = when (val decision = classifier.classify(operation.operationType, error, stableClientId)) {
        is FailureDecision.Retry -> Outcome.Retry(decision.failure)
        is FailureDecision.Permanent -> Outcome.Permanent(decision.failure)
        is FailureDecision.AlreadyApplied -> Outcome.Success(null)
        is FailureDecision.ReconcileCreate -> reconcileCreate(operation, decision.failure)
    }

    private suspend fun reconcileCreate(
        operation: OutboxOperationEntity,
        failure: SyncFailure,
    ): Outcome {
        val lookup: Pair<List<RemoteEntity>?, Throwable?> = try {
            remote.findCreateCandidates(operation.accountId, operation.entityType, operation.payloadJson) to null
        } catch (error: RemoteSyncException) {
            null to error
        } catch (error: IOException) {
            null to error
        }
        val (candidates, cause) = lookup
        return when {
            candidates == null -> uncertainCreate(failure, candidateCount = null, cause = cause)
            candidates.size == 1 -> Outcome.Success(candidates.single())
            else -> uncertainCreate(failure, candidateCount = candidates.size, cause = null)
        }
    }

    private fun hasDrifted(expectedVersion: String?, snapshot: RemoteSnapshot): Boolean =
        expectedVersion != null && snapshot.remoteVersion != null && snapshot.remoteVersion != expectedVersion
}

internal fun missingRemoteId(operation: OutboxOperationEntity): SyncFailure = SyncFailure(
    code = SyncFailureCode.MISSING_REMOTE_ID,
    detail = "no remote id is stored for ${operation.entityType} '${operation.entityLocalId}'",
)

internal fun uncertainCreate(
    failure: SyncFailure,
    candidateCount: Int?,
    cause: Throwable?,
): Outcome {
    val reason = when {
        candidateCount == null -> "the remote lookup failed"
        candidateCount == 0 -> "no matching remote entity was found"
        else -> "$candidateCount matching remote entities were found"
    }
    val detail = buildString {
        append("creation result is uncertain; ").append(reason)
        cause?.message?.let { append(" (").append(it).append(')') }
    }
    return Outcome.Conflict(failure.copy(code = SyncFailureCode.AMBIGUOUS_CREATE, detail = detail))
}
