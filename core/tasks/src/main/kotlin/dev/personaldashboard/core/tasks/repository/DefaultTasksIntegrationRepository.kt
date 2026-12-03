package dev.personaldashboard.core.tasks.repository

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.TasksRefreshResult
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.api.toRemoteTaskList
import dev.personaldashboard.core.tasks.error.TasksErrorMapper
import dev.personaldashboard.core.tasks.refresh.TasksRefresher
import dev.personaldashboard.core.tasks.settings.TasksPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

/**
 * Owns the selection catalogue and the default-list preference. Selecting a list
 * only records the choice; the next refresh mirrors its tasks. Unselecting
 * removes the tasks (via the `task_lists` cascade), any queued operation that
 * targeted them, and the default preference when it pointed at that list.
 */
internal class DefaultTasksIntegrationRepository @Inject constructor(
    private val database: PDashDatabase,
    private val api: TasksApi,
    private val preferences: TasksPreferences,
    private val refresher: TasksRefresher,
    private val errorMapper: TasksErrorMapper,
    private val clock: Clock,
) : TasksIntegrationRepository {

    override fun observeSelectedLists(accountId: String): Flow<List<TasksListOption>> =
        database.integrationSelectionDao().observeTaskLists(accountId).map { selections ->
            selections.map { TasksListOption(taskListId = it.taskListId, title = it.title) }
        }

    override fun observeDefaultListId(accountId: String): Flow<String?> =
        preferences.defaultListId(accountId)

    override fun observePendingTaskIds(accountId: String): Flow<Set<String>> =
        database.outboxOperationDao().observeAll(accountId).map { operations ->
            operations.asSequence()
                .filter { it.entityType == SyncEntityType.TASK }
                .map { it.entityLocalId }
                .toSet()
        }

    override suspend fun availableLists(accountId: String): TasksListsResult = try {
        TasksListsResult.Success(readAvailableLists())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (http: HttpException) {
        TasksListsResult.Failure(errorMapper.map(http))
    } catch (io: IOException) {
        TasksListsResult.Failure(errorMapper.map(io))
    } catch (serialization: SerializationException) {
        TasksListsResult.Failure(errorMapper.map(serialization))
    }

    private suspend fun readAvailableLists(): List<TasksListOption> {
        val now = clock.instant()
        val lists = mutableListOf<TasksListOption>()
        var pageToken: String? = null
        var pages = 0
        do {
            val page = api.taskLists(maxResults = TasksEndpoints.LISTS_PAGE_SIZE, pageToken = pageToken)
            page.items.forEach { dto ->
                dto.toRemoteTaskList(now)?.let { lists += TasksListOption(it.remoteId, it.title) }
            }
            pageToken = page.nextPageToken
            pages++
        } while (pageToken != null && pages < TasksEndpoints.MAX_LIST_PAGES)
        return lists
            .distinctBy(TasksListOption::taskListId)
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }

    override suspend fun selectList(accountId: String, list: TasksListOption) {
        database.integrationSelectionDao().upsertTaskList(
            SelectedTaskListEntity(
                accountId = accountId,
                taskListId = list.taskListId,
                title = list.title,
            ),
        )
    }

    override suspend fun unselectList(accountId: String, taskListId: String) {
        val operations = database.outboxOperationDao().observeAll(accountId).first()
            .filter { it.entityType == SyncEntityType.TASK && it.targetsList(taskListId) }
        database.withTransaction {
            database.integrationSelectionDao().deleteTaskList(accountId, taskListId)
            operations.forEach { database.outboxOperationDao().deleteById(accountId, it.operationId) }
            database.taskListDao().deleteById(accountId, taskListId)
        }
        if (preferences.currentDefaultListId(accountId) == taskListId) {
            preferences.setDefaultListId(accountId, null)
        }
    }

    override suspend fun setDefaultList(accountId: String, taskListId: String) {
        preferences.setDefaultListId(accountId, taskListId)
    }

    override suspend fun refresh(accountId: String): TasksRefreshResult = refresher.refresh(accountId)

    private fun OutboxOperationEntity.targetsList(taskListId: String): Boolean =
        runCatching { TaskPayloadCodec.decode(payloadJson).taskListId }.getOrNull() == taskListId
}
