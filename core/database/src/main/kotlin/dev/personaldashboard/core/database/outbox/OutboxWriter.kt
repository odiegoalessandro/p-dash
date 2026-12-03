package dev.personaldashboard.core.database.outbox

import dev.personaldashboard.core.database.dao.OutboxOperationDao
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import java.time.Instant
import java.util.UUID

/**
 * Enqueues pending operations with a client-generated, stable identifier.
 *
 * This class deliberately does not open its own transaction: callers must run it
 * inside [dev.personaldashboard.core.database.transaction.LocalMutationTransaction]
 * so the entity write and the enqueue commit or roll back together.
 */
class OutboxWriter(
    private val outboxOperationDao: OutboxOperationDao,
    private val generateOperationId: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun enqueue(
        target: OutboxTarget,
        operationType: OutboxOperationType,
        payloadJson: String,
        baseline: RemoteBaseline? = null,
        now: Instant,
    ): OutboxOperationEntity {
        val operation = OutboxOperationEntity(
            operationId = generateOperationId(),
            sequence = outboxOperationDao.nextSequence(target.accountId),
            accountId = target.accountId,
            entityType = target.entityType,
            entityLocalId = target.entityLocalId,
            operationType = operationType,
            payloadJson = payloadJson,
            basePayloadJson = baseline?.payloadJson,
            remoteVersion = baseline?.remoteVersion,
            state = OutboxOperationState.PENDING,
            attemptCount = 0,
            nextAttemptAt = now,
            lastError = null,
            createdAt = now,
            updatedAt = now,
        )
        outboxOperationDao.upsert(operation)
        return operation
    }
}
