package dev.personaldashboard.core.synchronization

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.synchronization.conflict.SyncConflictService
import dev.personaldashboard.core.synchronization.failure.RemoteFailureClassifier
import dev.personaldashboard.core.synchronization.failure.SyncFailure
import dev.personaldashboard.core.synchronization.local.RoomSyncEntityGateway
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import dev.personaldashboard.core.synchronization.retry.SyncRetryPolicy
import java.time.Clock
import java.time.Instant

/** What one account's processing run achieved. */
data class SyncRunSummary(
    val succeeded: Int = 0,
    val deferred: Int = 0,
    val failed: Int = 0,
    val conflicts: Int = 0,
)

/**
 * Drains one account's outbox against [remote].
 *
 * Operations are claimed one at a time, in enqueue order, and the run stops at
 * the first failure so a later operation never runs before the one it depends
 * on. Every state change is committed in a transaction; the remote call itself
 * is made outside one.
 */
class SyncEngine(
    private val database: PDashDatabase,
    private val remote: SyncRemotePort,
    private val clock: Clock,
    private val retryPolicy: SyncRetryPolicy = SyncRetryPolicy(),
    private val classifier: RemoteFailureClassifier = RemoteFailureClassifier(),
    private val conflictService: SyncConflictService = SyncConflictService(database),
) {
    private val gateway = RoomSyncEntityGateway(database)
    private val executor = OperationExecutor(remote, gateway, classifier)

    suspend fun processAccount(accountId: String): SyncRunSummary {
        recoverInterrupted(accountId)

        var succeeded = 0
        var deferred = 0
        var failed = 0
        var conflicts = 0
        var stop = false
        while (!stop) {
            val operation = claimNext(accountId) ?: break
            when (val outcome = executor.execute(operation)) {
                is Outcome.Success -> {
                    finalizeSuccess(operation, outcome)
                    succeeded++
                }
                is Outcome.Retry -> {
                    finalizeRetry(operation, outcome.failure)
                    deferred++
                    stop = true
                }
                is Outcome.Permanent -> {
                    finalizePermanent(operation, outcome.failure)
                    failed++
                    stop = true
                }
                is Outcome.Conflict -> {
                    finalizeConflict(operation, outcome)
                    conflicts++
                    stop = true
                }
            }
        }
        return SyncRunSummary(succeeded, deferred, failed, conflicts)
    }

    /**
     * When the next unsynchronized operation for [accountId] becomes processable,
     * or null when nothing is left to send. A background worker uses it to decide
     * whether to ask for another run instead of idling with work still queued.
     */
    suspend fun nextDueAt(accountId: String): Instant? =
        database.outboxOperationDao().nextDueAt(accountId)

    /**
     * Returns an operation left IN_FLIGHT by a previous process. Idempotent
     * operations (updates, deletes, creates with a stable client ID) go back to
     * the retry queue; an ambiguous Tasks create becomes a conflict so it is
     * never inserted a second time blindly.
     */
    private suspend fun recoverInterrupted(accountId: String) {
        database.withTransaction {
            val now = Instant.now(clock)
            val dao = database.outboxProcessorDao()
            for (operation in dao.getInFlight(accountId)) {
                val stableId = remote.supportsClientGeneratedId(operation.entityType)
                if (operation.operationType == OutboxOperationType.CREATE && !stableId) {
                    dao.markConflict(
                        operation.accountId,
                        operation.operationId,
                        INTERRUPTED_CREATE_ERROR,
                        now,
                    )
                } else {
                    dao.update(
                        operation.copy(
                            state = OutboxOperationState.RETRY_WAIT,
                            attemptCount = operation.attemptCount + 1,
                            nextAttemptAt = now,
                            lastError = INTERRUPTED_RETRY_ERROR,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }
    }

    private suspend fun claimNext(accountId: String): OutboxOperationEntity? =
        database.withTransaction {
            val now = Instant.now(clock)
            val dao = database.outboxProcessorDao()
            val candidate = database.outboxOperationDao().nextBatch(accountId, now, CLAIM_LIMIT).firstOrNull()
                ?: return@withTransaction null
            val claimed = dao.claimForProcessing(accountId, candidate.operationId, now)
            if (claimed == CLAIMED) candidate else null
        }

    private suspend fun finalizeSuccess(operation: OutboxOperationEntity, outcome: Outcome.Success) {
        val remoteEntity = outcome.remote
        database.withTransaction {
            when {
                operation.operationType == OutboxOperationType.DELETE -> gateway.deleteLocal(
                    operation.accountId,
                    operation.entityType,
                    operation.entityLocalId,
                )
                remoteEntity != null && outcome.mergedPayloadJson != null -> gateway.applyPayload(
                    accountId = operation.accountId,
                    entityType = operation.entityType,
                    localId = operation.entityLocalId,
                    payloadJson = outcome.mergedPayloadJson,
                    remote = remoteEntity,
                )
                remoteEntity != null -> gateway.applyRemoteIdentity(
                    operation.accountId,
                    operation.entityType,
                    operation.entityLocalId,
                    remoteEntity,
                )
            }
            database.outboxOperationDao().deleteById(operation.accountId, operation.operationId)
        }
    }

    private suspend fun finalizeRetry(operation: OutboxOperationEntity, failure: SyncFailure) {
        val now = Instant.now(clock)
        val attempt = operation.attemptCount + 1
        database.withTransaction {
            database.outboxProcessorDao().update(
                operation.copy(
                    state = OutboxOperationState.RETRY_WAIT,
                    attemptCount = attempt,
                    nextAttemptAt = now.plus(retryPolicy.delayAfter(attempt)),
                    lastError = failure.toLastError(),
                    updatedAt = now,
                ),
            )
        }
    }

    private suspend fun finalizePermanent(operation: OutboxOperationEntity, failure: SyncFailure) {
        val now = Instant.now(clock)
        database.withTransaction {
            database.outboxProcessorDao().markPermanentFailure(
                accountId = operation.accountId,
                operationId = operation.operationId,
                lastError = failure.toLastError(),
                now = now,
            )
        }
    }

    private suspend fun finalizeConflict(operation: OutboxOperationEntity, outcome: Outcome.Conflict) {
        val now = Instant.now(clock)
        val draft = outcome.draft
        if (draft == null) {
            database.withTransaction {
                database.outboxProcessorDao().markConflict(
                    accountId = operation.accountId,
                    operationId = operation.operationId,
                    lastError = outcome.failure.toLastError(),
                    now = now,
                )
            }
        } else {
            conflictService.record(operation, draft, outcome.failure, now)
        }
    }

    private companion object {
        const val CLAIM_LIMIT = 1
        const val CLAIMED = 1
        const val INTERRUPTED_CREATE_ERROR =
            "AMBIGUOUS_CREATE: interrupted in flight; confirm whether the remote entity exists"
        const val INTERRUPTED_RETRY_ERROR = "INTERRUPTED: the previous attempt did not finish; retrying"
    }
}
