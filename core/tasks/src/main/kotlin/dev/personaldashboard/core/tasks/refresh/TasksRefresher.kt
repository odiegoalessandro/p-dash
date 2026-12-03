package dev.personaldashboard.core.tasks.refresh

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListFailure
import dev.personaldashboard.core.tasks.TasksRefreshResult
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.api.RemoteTask
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.api.toRemoteTask
import dev.personaldashboard.core.tasks.error.TasksErrorMapper
import dev.personaldashboard.core.tasks.sync.TaskRemoteId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/**
 * Pulls every selected list from Google Tasks into the local mirror.
 *
 * The pull is authoritative for rows the outbox is not working on: remote edits
 * overwrite the cache and remote tombstones remove the local row. Any row that a
 * queued outbox operation refers to is skipped, so an unsynced edit or delete is
 * never clobbered. Because the outbox addresses a task by the composite
 * `"<listId>|<taskId>"` identity, the protection set is built from the stored
 * payload rather than from the local row (a tombstone no longer appears in the
 * active-task query).
 */
internal class TasksRefresher @Inject constructor(
    private val api: TasksApi,
    private val database: PDashDatabase,
    private val clock: Clock,
    private val errorMapper: TasksErrorMapper,
) {
    suspend fun refresh(accountId: String): TasksRefreshResult {
        val now = Instant.now(clock)
        val selections = database.integrationSelectionDao().getTaskLists(accountId)
        if (selections.isEmpty()) {
            return TasksRefreshResult(status = TasksRefreshStatus.NO_SELECTION, refreshedAt = now)
        }
        val protection = protection(accountId)
        var listsRefreshed = 0
        var tasksWritten = 0
        val failures = mutableListOf<TasksListFailure>()
        for (selection in selections) {
            when (val outcome = fetchAndApply(accountId, selection, protection, now)) {
                is FetchOutcome.Success -> {
                    tasksWritten += outcome.written
                    listsRefreshed++
                }
                is FetchOutcome.Failure -> {
                    failures += TasksListFailure(selection.taskListId, outcome.failure)
                    if (outcome.failure.stopsRefresh()) break
                }
            }
        }
        val status = when {
            listsRefreshed == 0 -> TasksRefreshStatus.FAILED
            failures.isEmpty() -> TasksRefreshStatus.SUCCESS
            else -> TasksRefreshStatus.PARTIAL
        }
        return TasksRefreshResult(status, now, listsRefreshed, tasksWritten, failures)
    }

    private suspend fun fetchAndApply(
        accountId: String,
        selection: SelectedTaskListEntity,
        protection: Protection,
        now: Instant,
    ): FetchOutcome = try {
        FetchOutcome.Success(apply(accountId, selection, fetchAll(selection.taskListId), protection, now))
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (http: HttpException) {
        FetchOutcome.Failure(errorMapper.map(http))
    } catch (io: IOException) {
        FetchOutcome.Failure(errorMapper.map(io))
    } catch (serialization: SerializationException) {
        FetchOutcome.Failure(errorMapper.map(serialization))
    }

    private suspend fun fetchAll(taskListId: String): List<RemoteTask> {
        val now = Instant.now(clock)
        val collected = mutableListOf<RemoteTask>()
        var pageToken: String? = null
        var pages = 0
        do {
            val page = api.tasks(
                taskListId = taskListId,
                query = buildMap {
                    put(TasksEndpoints.QUERY_MAX_RESULTS, TasksEndpoints.TASKS_PAGE_SIZE.toString())
                    put(TasksEndpoints.QUERY_SHOW_COMPLETED, "true")
                    put(TasksEndpoints.QUERY_SHOW_HIDDEN, "true")
                    put(TasksEndpoints.QUERY_SHOW_DELETED, "true")
                    pageToken?.let { put(TasksEndpoints.QUERY_PAGE_TOKEN, it) }
                },
            )
            page.items.forEach { dto -> dto.toRemoteTask(now)?.let(collected::add) }
            pageToken = page.nextPageToken
            pages++
        } while (pageToken != null && pages < TasksEndpoints.MAX_TASK_PAGES)
        return collected
    }

    private suspend fun apply(
        accountId: String,
        selection: SelectedTaskListEntity,
        remoteTasks: List<RemoteTask>,
        protection: Protection,
        now: Instant,
    ): Int {
        val existing = database.taskDao()
            .observeByTaskList(accountId, selection.taskListId)
            .first()
        val byRemoteId = existing.mapNotNull { task -> task.remoteId?.let { it to task } }.toMap()
        var written = 0
        database.withTransaction {
            ensureTaskList(accountId, selection, now)
            for (remote in remoteTasks) {
                if (applyRemote(accountId, selection.taskListId, remote, byRemoteId, protection)) {
                    written++
                }
            }
        }
        return written
    }

    /** Applies one remote row; returns true when it changed the local mirror. */
    private suspend fun applyRemote(
        accountId: String,
        taskListId: String,
        remote: RemoteTask,
        byRemoteId: Map<String, TaskEntity>,
        protection: Protection,
    ): Boolean {
        val remoteId = TaskRemoteId.encode(taskListId, remote.remoteId)
        val local = byRemoteId[remoteId]
        val protectedByOutbox = remoteId in protection.remoteIds ||
            (local != null && local.id in protection.localIds)
        if (protectedByOutbox) return false
        return when {
            remote.deleted -> {
                if (local != null) database.taskDao().deleteById(accountId, local.id)
                local != null
            }
            local == null -> {
                database.taskDao().upsert(newTask(accountId, taskListId, remote, remoteId))
                true
            }
            else -> {
                database.taskDao().upsert(merge(local, remote))
                true
            }
        }
    }

    private suspend fun newTask(
        accountId: String,
        taskListId: String,
        remote: RemoteTask,
        remoteId: String,
    ): TaskEntity = TaskEntity(
        id = UUID.randomUUID().toString(),
        accountId = accountId,
        taskListId = taskListId,
        title = remote.title,
        updatedAt = remote.updatedAt,
        notes = remote.notes,
        dueDate = remote.dueDate,
        status = remote.status,
        position = database.taskDao().nextPosition(accountId, taskListId),
        remoteId = remoteId,
        remoteVersion = remote.remoteVersion,
        isDeleted = false,
    )

    private fun merge(local: TaskEntity, remote: RemoteTask): TaskEntity = local.copy(
        title = remote.title,
        updatedAt = remote.updatedAt,
        notes = remote.notes,
        dueDate = remote.dueDate,
        status = remote.status,
        remoteVersion = remote.remoteVersion,
    )

    /** The tasks table has a foreign key to the list, so a remote task needs its list row. */
    private suspend fun ensureTaskList(
        accountId: String,
        selection: SelectedTaskListEntity,
        now: Instant,
    ) {
        val existing = database.taskListDao().getById(accountId, selection.taskListId)
        if (existing != null) return
        database.taskListDao().upsert(
            TaskListEntity(
                id = selection.taskListId,
                accountId = accountId,
                title = selection.title,
                updatedAt = now,
                remoteId = selection.taskListId,
                remoteVersion = null,
                isDeleted = false,
            ),
        )
    }

    private suspend fun protection(accountId: String): Protection {
        val operations = database.outboxOperationDao()
            .observeAll(accountId)
            .first()
            .filter { it.entityType == SyncEntityType.TASK }
        val localIds = operations.map { it.entityLocalId }.toSet()
        val remoteIds = operations.mapNotNull { operation ->
            runCatching { TaskPayloadCodec.decode(operation.payloadJson).remoteId }.getOrNull()
        }.toSet()
        return Protection(localIds, remoteIds)
    }

    private fun TasksFailure.stopsRefresh(): Boolean =
        this is TasksFailure.Unauthorized ||
            this is TasksFailure.QuotaExceeded ||
            this is TasksFailure.Forbidden

    private data class Protection(val localIds: Set<String>, val remoteIds: Set<String>)
}

private sealed interface FetchOutcome {
    data class Success(val written: Int) : FetchOutcome

    data class Failure(val failure: TasksFailure) : FetchOutcome
}
