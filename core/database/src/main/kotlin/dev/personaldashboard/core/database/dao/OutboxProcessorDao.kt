package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import java.time.Instant

/**
 * The state transitions owned by the sync processor: claiming work, deferring
 * it, and marking terminal outcomes. Kept separate from [OutboxOperationDao] so
 * the repository-facing surface stays small.
 */
@Dao
interface OutboxProcessorDao {
    @Query(
        "SELECT * FROM outbox_operations WHERE accountId = :accountId AND state = 'IN_FLIGHT' " +
            "ORDER BY sequence",
    )
    suspend fun getInFlight(accountId: String): List<OutboxOperationEntity>

    /**
     * Atomically claims one operation for this processor. The conditional update
     * means a second processor that races on the same row claims nothing.
     */
    @Query(
        "UPDATE outbox_operations SET state = 'IN_FLIGHT', updatedAt = :now " +
            "WHERE accountId = :accountId AND operationId = :operationId " +
            "AND (state = 'PENDING' OR state = 'RETRY_WAIT')",
    )
    suspend fun claimForProcessing(accountId: String, operationId: String, now: Instant): Int

    /** Persists a deferral; the caller builds the entity with its retry schedule. */
    @Update
    suspend fun update(operation: OutboxOperationEntity)

    @Query(
        "UPDATE outbox_operations SET state = 'PERMANENT_FAILURE', lastError = :lastError, " +
            "updatedAt = :now WHERE accountId = :accountId AND operationId = :operationId",
    )
    suspend fun markPermanentFailure(accountId: String, operationId: String, lastError: String, now: Instant)

    @Query(
        "UPDATE outbox_operations SET state = 'CONFLICT', lastError = :lastError, " +
            "updatedAt = :now WHERE accountId = :accountId AND operationId = :operationId",
    )
    suspend fun markConflict(accountId: String, operationId: String, lastError: String, now: Instant)
}
