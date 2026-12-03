package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.model.OutboxOperationState
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Repository-facing access to the outbox: enqueue, observe and read work.
 * The processor's own state transitions live in [OutboxProcessorDao].
 */
@Dao
interface OutboxOperationDao {
    @Upsert
    suspend fun upsert(operation: OutboxOperationEntity)

    @Query("SELECT * FROM outbox_operations WHERE accountId = :accountId AND operationId = :operationId")
    suspend fun getById(accountId: String, operationId: String): OutboxOperationEntity?

    @Query("SELECT COALESCE(MAX(sequence) + 1, 0) FROM outbox_operations WHERE accountId = :accountId")
    suspend fun nextSequence(accountId: String): Long

    @Query(
        "SELECT * FROM outbox_operations WHERE accountId = :accountId " +
            "AND (state = 'PENDING' OR state = 'RETRY_WAIT') AND nextAttemptAt <= :now " +
            "ORDER BY sequence LIMIT :limit",
    )
    suspend fun nextBatch(accountId: String, now: Instant, limit: Int): List<OutboxOperationEntity>

    @Query("SELECT * FROM outbox_operations WHERE accountId = :accountId ORDER BY sequence")
    fun observeAll(accountId: String): Flow<List<OutboxOperationEntity>>

    /** The earliest time an unacknowledged operation will be processable, if any. */
    @Query(
        "SELECT MIN(nextAttemptAt) FROM outbox_operations WHERE accountId = :accountId " +
            "AND state IN ('PENDING', 'RETRY_WAIT')",
    )
    suspend fun nextDueAt(accountId: String): Instant?

    @Query("SELECT COUNT(*) FROM outbox_operations WHERE accountId = :accountId AND state = :state")
    fun observeCount(accountId: String, state: OutboxOperationState): Flow<Int>

    /** Operations not yet acknowledged by the remote; the UI's pending counter. */
    @Query(
        "SELECT COUNT(*) FROM outbox_operations WHERE accountId = :accountId " +
            "AND state IN ('PENDING', 'IN_FLIGHT', 'RETRY_WAIT')",
    )
    fun observeUnsyncedCount(accountId: String): Flow<Int>

    @Query("DELETE FROM outbox_operations WHERE accountId = :accountId AND operationId = :operationId")
    suspend fun deleteById(accountId: String, operationId: String)
}
