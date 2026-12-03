package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.TaskListEntity
import kotlinx.coroutines.flow.Flow

/** Every read and mutation is scoped to one account by construction. */
@Dao
interface TaskListDao {
    @Upsert
    suspend fun upsert(taskList: TaskListEntity)

    @Query("SELECT * FROM task_lists WHERE accountId = :accountId AND id = :id")
    suspend fun getById(accountId: String, id: String): TaskListEntity?

    @Query(
        "SELECT * FROM task_lists WHERE accountId = :accountId AND isDeleted = 0 " +
            "ORDER BY title, id",
    )
    fun observeActive(accountId: String): Flow<List<TaskListEntity>>

    @Query("DELETE FROM task_lists WHERE accountId = :accountId AND id = :id")
    suspend fun deleteById(accountId: String, id: String)

    /** Records the remote identity returned by a successful create or update. */
    @Query(
        "UPDATE task_lists SET remoteId = :remoteId, remoteVersion = :remoteVersion " +
            "WHERE accountId = :accountId AND id = :id",
    )
    suspend fun applyRemoteIdentity(accountId: String, id: String, remoteId: String, remoteVersion: String?)
}
