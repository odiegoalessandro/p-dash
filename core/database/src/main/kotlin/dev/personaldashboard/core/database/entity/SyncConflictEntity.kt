package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.ConflictResolution
import dev.personaldashboard.core.model.SyncConflictKind
import dev.personaldashboard.core.model.SyncEntityType
import java.time.Instant

/**
 * A durable record of a mutation that could not be merged automatically.
 *
 * Both sides are preserved verbatim so resolving a conflict never loses data:
 * [localPayloadJson] is the user's version, [remotePayloadJson] is the version
 * found on the remote (null when the remote deleted the entity) and
 * [basePayloadJson] is the common ancestor used for the three-way merge.
 */
@Entity(
    tableName = "sync_conflicts",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["accountId", "resolvedAt"])],
)
data class SyncConflictEntity(
    @PrimaryKey val conflictId: String,
    val accountId: String,
    val entityType: SyncEntityType,
    val entityLocalId: String,
    val operationId: String,
    val kind: SyncConflictKind,
    val localPayloadJson: String,
    val remotePayloadJson: String?,
    val basePayloadJson: String?,
    val remoteVersion: String?,
    /** Comma-separated field names for a field conflict; null for a deletion. */
    val conflictingFields: String?,
    val createdAt: Instant,
    val resolvedAt: Instant?,
    val resolution: ConflictResolution?,
)
