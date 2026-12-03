package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

/** Every read and mutation is scoped to one account by construction. */
@Dao
interface TaskDao {
    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE accountId = :accountId AND id = :id")
    suspend fun getById(accountId: String, id: String): TaskEntity?

    @Query(
        "SELECT * FROM tasks WHERE accountId = :accountId AND taskListId = :taskListId " +
            "AND isDeleted = 0 ORDER BY position, id",
    )
    fun observeByTaskList(accountId: String, taskListId: String): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE accountId = :accountId AND isDeleted = 0")
    fun observeActiveCount(accountId: String): Flow<Int>

    @Query(
        "SELECT COALESCE(MAX(position) + 1, 0) FROM tasks " +
            "WHERE accountId = :accountId AND taskListId = :taskListId",
    )
    suspend fun nextPosition(accountId: String, taskListId: String): Long

    @Query("DELETE FROM tasks WHERE accountId = :accountId AND id = :id")
    suspend fun deleteById(accountId: String, id: String)

    /** Records the remote identity returned by a successful create or update. */
    @Query(
        "UPDATE tasks SET remoteId = :remoteId, remoteVersion = :remoteVersion " +
            "WHERE accountId = :accountId AND id = :id",
    )
    suspend fun applyRemoteIdentity(accountId: String, id: String, remoteId: String, remoteVersion: String?)

    /**
     * Records the remote version that the local row was reconciled against after
     * a conflict was resolved in favor of the local version, so the next run
     * sends the local payload as an ordinary update instead of conflicting again.
     */
    @Query("UPDATE tasks SET remoteVersion = :remoteVersion WHERE accountId = :accountId AND id = :id")
    suspend fun updateRemoteVersion(accountId: String, id: String, remoteVersion: String)

    /**
     * Drops the remote identity after the remote copy disappeared, so the next
     * synchronization recreates the entity instead of updating a missing row.
     */
    @Query("UPDATE tasks SET remoteId = NULL, remoteVersion = NULL WHERE accountId = :accountId AND id = :id")
    suspend fun clearRemoteIdentity(accountId: String, id: String)
}
