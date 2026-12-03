package dev.personaldashboard.core.tasks.sync

import dev.personaldashboard.core.database.sync.TaskPayload
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSnapshot
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.api.RemoteTask
import dev.personaldashboard.core.tasks.api.TaskDto
import dev.personaldashboard.core.tasks.api.TaskListDto
import dev.personaldashboard.core.tasks.api.TaskListWriteBody
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.api.toRemoteTask
import dev.personaldashboard.core.tasks.api.toRemoteTaskList
import dev.personaldashboard.core.tasks.api.toWriteBody
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.time.Clock
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Translates the outbox contract onto Google Tasks v1.
 *
 * Task IDs are server-assigned, so [supportsClientGeneratedId] is false and a
 * create whose outcome is unknown is reconciled by looking for a matching row
 * created in the last hour instead of being retried blindly. A task is addressed
 * remotely by `"<listId>|<taskId>"` (see [TaskRemoteId]); callers must treat the
 * remote ID as opaque.
 */
internal class GoogleTasksRemotePort @Inject constructor(
    private val api: TasksApi,
    private val clock: Clock,
    private val json: Json,
) : TasksSyncRemotePort {

    override fun supportsClientGeneratedId(entityType: SyncEntityType): Boolean = false

    override suspend fun fetch(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
    ): RemoteSnapshot? = try {
        when (entityType) {
            SyncEntityType.TASK -> {
                val (taskListId, taskId) = TaskRemoteId.decode(remoteId) ?: return null
                fetchTask(accountId, taskListId, taskId)
            }
            SyncEntityType.TASK_LIST -> fetchTaskList(accountId, remoteId)
            SyncEntityType.CALENDAR_EVENT ->
                throw IllegalArgumentException("Google Tasks does not handle $entityType")
        }
    } catch (error: RemoteSyncException) {
        if (error.statusCode == TasksEndpoints.STATUS_NOT_FOUND) null else throw error
    }

    override suspend fun create(
        accountId: String,
        entityType: SyncEntityType,
        clientId: String?,
        payloadJson: String,
    ): RemoteEntity = transport {
        when (entityType) {
            SyncEntityType.TASK -> {
                val payload = TaskPayloadCodec.decode(payloadJson)
                val dto = api.insertTask(payload.taskListId, payload.toWriteBody())
                dto.toRemoteEntity(payload.taskListId)
            }
            SyncEntityType.TASK_LIST -> {
                val payload = TaskListPayloadCodec.decode(payloadJson)
                val dto = api.insertTaskList(TaskListWriteBody(title = payload.title))
                dto.toRemoteEntityOrThrow()
            }
            SyncEntityType.CALENDAR_EVENT ->
                throw IllegalArgumentException("Google Tasks does not handle $entityType")
        }
    }

    override suspend fun update(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        payloadJson: String,
        expectedVersion: String?,
    ): RemoteEntity = transport {
        when (entityType) {
            SyncEntityType.TASK -> {
                val (taskListId, taskId) = TaskRemoteId.decode(remoteId)
                    ?: throw RemoteSyncException(null, "malformed task remote id")
                val payload = TaskPayloadCodec.decode(payloadJson)
                val dto = api.updateTask(taskListId, taskId, payload.toWriteBody())
                RemoteEntity(remoteId, versionOf(dto.etag, dto.updated))
            }
            SyncEntityType.TASK_LIST -> {
                val payload = TaskListPayloadCodec.decode(payloadJson)
                val dto = api.patchTaskList(remoteId, TaskListWriteBody(title = payload.title))
                dto.toRemoteEntityOrThrow()
            }
            SyncEntityType.CALENDAR_EVENT ->
                throw IllegalArgumentException("Google Tasks does not handle $entityType")
        }
    }

    override suspend fun delete(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        expectedVersion: String?,
    ) {
        transport {
            when (entityType) {
                SyncEntityType.TASK -> {
                    val (taskListId, taskId) = TaskRemoteId.decode(remoteId)
                        ?: throw RemoteSyncException(null, "malformed task remote id")
                    api.deleteTask(taskListId, taskId)
                }
                SyncEntityType.TASK_LIST -> api.deleteTaskList(remoteId)
                SyncEntityType.CALENDAR_EVENT ->
                    throw IllegalArgumentException("Google Tasks does not handle $entityType")
            }
        }
    }

    override suspend fun findCreateCandidates(
        accountId: String,
        entityType: SyncEntityType,
        payloadJson: String,
    ): List<RemoteEntity> = transport {
        when (entityType) {
            SyncEntityType.TASK -> taskCreateCandidates(payloadJson)
            SyncEntityType.TASK_LIST -> taskListCreateCandidates(payloadJson)
            SyncEntityType.CALENDAR_EVENT ->
                throw IllegalArgumentException("Google Tasks does not handle $entityType")
        }
    }

    private suspend fun fetchTask(accountId: String, taskListId: String, taskId: String): RemoteSnapshot? {
        val dto = transport { api.task(taskListId, taskId) }
        val remote = dto.toRemoteTask(clock.instant()) ?: return null
        return RemoteSnapshot(
            remoteId = TaskRemoteId.encode(taskListId, remote.remoteId),
            remoteVersion = remote.remoteVersion,
            payloadJson = remote.toPayloadJson(accountId, taskListId),
        )
    }

    private suspend fun fetchTaskList(accountId: String, taskListId: String): RemoteSnapshot? {
        val dto = transport { api.taskList(taskListId) }
        val remote = dto.toRemoteTaskList(clock.instant()) ?: return null
        val payload = TaskListPayload(
            id = remote.remoteId,
            accountId = accountId,
            title = remote.title,
            updatedAt = remote.updatedAt.toString(),
            remoteId = remote.remoteId,
            remoteVersion = remote.remoteVersion,
        )
        return RemoteSnapshot(
            remoteId = remote.remoteId,
            remoteVersion = remote.remoteVersion,
            payloadJson = TaskListPayloadCodec.encode(payload),
        )
    }

    private suspend fun taskCreateCandidates(payloadJson: String): List<RemoteEntity> {
        val payload = TaskPayloadCodec.decode(payloadJson)
        val updatedMin = clock.instant()
            .minus(TasksEndpoints.CANDIDATE_LOOKBACK_HOURS, ChronoUnit.HOURS)
            .toString()
        val candidates = mutableListOf<RemoteEntity>()
        var pageToken: String? = null
        var pages = 0
        do {
            val page = api.tasks(
                taskListId = payload.taskListId,
                query = buildMap {
                    put(TasksEndpoints.QUERY_MAX_RESULTS, TasksEndpoints.TASKS_PAGE_SIZE.toString())
                    put(TasksEndpoints.QUERY_SHOW_COMPLETED, "true")
                    put(TasksEndpoints.QUERY_SHOW_HIDDEN, "true")
                    put(TasksEndpoints.QUERY_SHOW_DELETED, "false")
                    put(TasksEndpoints.QUERY_UPDATED_MIN, updatedMin)
                    pageToken?.let { put(TasksEndpoints.QUERY_PAGE_TOKEN, it) }
                },
            )
            page.items.forEach { dto ->
                val remote = dto.toRemoteTask(clock.instant()) ?: return@forEach
                if (!remote.deleted && remote.matches(payload)) {
                    candidates += RemoteEntity(
                        remoteId = TaskRemoteId.encode(payload.taskListId, remote.remoteId),
                        remoteVersion = remote.remoteVersion,
                    )
                }
            }
            pageToken = page.nextPageToken
            pages++
        } while (pageToken != null && pages < TasksEndpoints.CANDIDATE_MAX_PAGES)
        return candidates.distinctBy(RemoteEntity::remoteId)
    }

    private suspend fun taskListCreateCandidates(payloadJson: String): List<RemoteEntity> {
        val payload = TaskListPayloadCodec.decode(payloadJson)
        val candidates = mutableListOf<RemoteEntity>()
        var pageToken: String? = null
        var pages = 0
        do {
            val page = api.taskLists(TasksEndpoints.LISTS_PAGE_SIZE, pageToken)
            page.items.forEach { dto ->
                val remote = dto.toRemoteTaskList(clock.instant()) ?: return@forEach
                if (remote.title == payload.title) {
                    candidates += RemoteEntity(remote.remoteId, remote.remoteVersion)
                }
            }
            pageToken = page.nextPageToken
            pages++
        } while (pageToken != null && pages < TasksEndpoints.CANDIDATE_MAX_PAGES)
        return candidates.distinctBy(RemoteEntity::remoteId)
    }

    /**
     * The remote payload uses the local [TaskPayload] field names so the engine's
     * field-level merge can compare it with the queued payload. Position is not a
     * remote concept; it is reported as zero and the merge keeps the local value
     * because both the base and local payloads carry the same position.
     */
    private fun RemoteTask.toPayloadJson(
        accountId: String,
        taskListId: String,
    ): String = json.encodeToString(
        TaskPayload(
            id = remoteId,
            accountId = accountId,
            taskListId = taskListId,
            title = title,
            status = status.name,
            position = 0,
            updatedAt = updatedAt.toString(),
            notes = notes,
            dueDate = dueDate?.toString(),
            remoteId = remoteId,
            remoteVersion = remoteVersion,
            isDeleted = deleted,
        ),
    )

    /** HTTP and decode failures become [RemoteSyncException]; transport failures stay [java.io.IOException]. */
    private suspend fun <T> transport(block: suspend () -> T): T = try {
        block()
    } catch (error: HttpException) {
        throw RemoteSyncException(
            statusCode = error.code(),
            message = "Google Tasks request failed with status ${error.code()}",
            cause = error,
        )
    } catch (error: SerializationException) {
        throw RemoteSyncException(
            statusCode = null,
            message = "Google Tasks response could not be parsed",
            cause = error,
        )
    }
}

/** Google exposes an etag; fall back to `updated` for the few endpoints that omit it. */
private fun versionOf(etag: String?, updated: String?): String? =
    etag?.takeIf { it.isNotBlank() } ?: updated?.takeIf { it.isNotBlank() }

private fun TaskDto.toRemoteEntity(taskListId: String): RemoteEntity {
    val id = id?.takeIf { it.isNotBlank() }
        ?: throw RemoteSyncException(null, "Google Tasks create returned no task id")
    return RemoteEntity(TaskRemoteId.encode(taskListId, id), versionOf(etag, updated))
}

private fun TaskListDto.toRemoteEntityOrThrow(): RemoteEntity {
    val id = id?.takeIf { it.isNotBlank() }
        ?: throw RemoteSyncException(null, "Google Tasks create returned no list id")
    return RemoteEntity(id, versionOf(etag, updated))
}
