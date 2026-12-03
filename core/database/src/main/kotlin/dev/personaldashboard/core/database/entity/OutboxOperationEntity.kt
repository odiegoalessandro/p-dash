package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import java.time.Instant

/**
 * A durable, account-scoped remote mutation. The index mirrors the processor's
 * claim query: it filters by account, state and due time.
 */
@Entity(
    tableName = "outbox_operations",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["accountId", "state", "nextAttemptAt"])],
)
data class OutboxOperationEntity(
    @PrimaryKey val operationId: String,
    /** Monotonic per account; defines processing order where timestamps can tie. */
    val sequence: Long,
    val accountId: String,
    val entityType: SyncEntityType,
    val entityLocalId: String,
    val operationType: OutboxOperationType,
    val payloadJson: String,
    val basePayloadJson: String?,
    val remoteVersion: String?,
    val state: OutboxOperationState,
    val attemptCount: Int,
    val nextAttemptAt: Instant,
    val lastError: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
