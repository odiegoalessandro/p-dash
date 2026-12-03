package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.personaldashboard.core.database.entity.SyncConflictEntity
import dev.personaldashboard.core.model.ConflictResolution
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Account-scoped access to persisted synchronization conflicts. */
@Dao
interface SyncConflictDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(conflict: SyncConflictEntity)

    @Query("SELECT * FROM sync_conflicts WHERE accountId = :accountId AND conflictId = :conflictId")
    suspend fun getById(accountId: String, conflictId: String): SyncConflictEntity?

    /** Unresolved conflicts for one account, oldest first. */
    @Query(
        "SELECT * FROM sync_conflicts WHERE accountId = :accountId AND resolvedAt IS NULL " +
            "ORDER BY createdAt",
    )
    fun observeUnresolved(accountId: String): Flow<List<SyncConflictEntity>>

    @Query(
        "UPDATE sync_conflicts SET resolvedAt = :resolvedAt, resolution = :resolution " +
            "WHERE accountId = :accountId AND conflictId = :conflictId AND resolvedAt IS NULL",
    )
    suspend fun markResolved(
        accountId: String,
        conflictId: String,
        resolution: ConflictResolution,
        resolvedAt: Instant,
    )
}
