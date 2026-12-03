package dev.personaldashboard.core.tasks.repository

import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.TasksRefreshResult
import kotlinx.coroutines.flow.Flow

/**
 * The app-facing surface of the Google Tasks integration: which lists the user
 * opted into, the per-account default list, and the pull refresh. Task CRUD
 * stays on `:core:database`'s `TasksRepository`; this type only owns selection
 * and remote refresh.
 */
interface TasksIntegrationRepository {
    fun observeSelectedLists(accountId: String): Flow<List<TasksListOption>>

    fun observeDefaultListId(accountId: String): Flow<String?>

    /** Local task ids with an outbox operation that has not been acknowledged yet. */
    fun observePendingTaskIds(accountId: String): Flow<Set<String>>

    /** Reads the user's remote lists; used by the selection picker. */
    suspend fun availableLists(accountId: String): TasksListsResult

    suspend fun selectList(accountId: String, list: TasksListOption)

    /** Removes the list and purges its cached tasks and unsynced operations. */
    suspend fun unselectList(accountId: String, taskListId: String)

    suspend fun setDefaultList(accountId: String, taskListId: String)

    suspend fun refresh(accountId: String): TasksRefreshResult
}
