package dev.personaldashboard.core.database.repository

import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.database.outbox.OutboxTarget
import dev.personaldashboard.core.database.outbox.RemoteBaseline
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.database.transaction.MutationScope
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskList
import dev.personaldashboard.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Offline-first implementation: Room is the only observable source, and each
 * mutation commits the entity change with its outbox operation in one
 * transaction. Deleting writes a tombstone so an unsynced task is never lost.
 */
class RoomTasksRepository @Inject constructor(
    private val database: PDashDatabase,
    private val transaction: LocalMutationTransaction,
    private val clock: Clock,
) : TasksRepository {
    override fun observeTaskLists(accountId: String): Flow<List<TaskList>> =
        database.taskListDao().observeActive(accountId).map { lists ->
            lists.map(TaskListEntity::toDomain)
        }

    override fun observeTasks(accountId: String, taskListId: String): Flow<List<Task>> =
        database.taskDao().observeByTaskList(accountId, taskListId).map { tasks ->
            tasks.map(TaskEntity::toDomain)
        }

    override fun observeActiveTaskCount(accountId: String): Flow<Int> =
        database.taskDao().observeActiveCount(accountId)

    override fun observePendingOperationCount(accountId: String): Flow<Int> =
        database.outboxOperationDao().observeUnsyncedCount(accountId)

    override suspend fun createTask(
        accountId: String,
        taskListId: String,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
    ): Task {
        require(title.isNotBlank()) { "Task title must not be blank" }
        val now = Instant.now(clock)
        return transaction.commit {
            val task = Task(
                id = UUID.randomUUID().toString(),
                accountId = accountId,
                taskListId = taskListId,
                title = title.trim(),
                updatedAt = now,
                notes = notes,
                dueDate = dueDate,
                status = TaskStatus.NEEDS_ACTION,
                position = tasks.nextPosition(accountId, taskListId),
            )
            tasks.upsert(task.toEntity())
            outbox.enqueue(
                target = target(task),
                operationType = OutboxOperationType.CREATE,
                payloadJson = TaskPayloadCodec.encode(task),
                now = now,
            )
            task
        }
    }

    override suspend fun updateTask(accountId: String, taskId: String, update: TaskUpdate): Task? {
        require(update.title.isNotBlank()) { "Task title must not be blank" }
        val now = Instant.now(clock)
        return transaction.commit {
            val existing = tasks.getById(accountId, taskId)?.toDomain()
            if (existing == null || existing.isDeleted) return@commit null
            val updated = existing.copy(
                title = update.title.trim(),
                notes = update.notes,
                dueDate = update.dueDate,
                updatedAt = now,
            )
            tasks.upsert(updated.toEntity())
            enqueueUpdate(existing, updated, now)
            updated
        }
    }

    override suspend fun setTaskCompleted(accountId: String, taskId: String, completed: Boolean): Task? {
        val now = Instant.now(clock)
        return transaction.commit {
            val existing = tasks.getById(accountId, taskId)?.toDomain()
            if (existing == null || existing.isDeleted) return@commit null
            val updated = existing.copy(
                status = if (completed) TaskStatus.COMPLETED else TaskStatus.NEEDS_ACTION,
                updatedAt = now,
            )
            tasks.upsert(updated.toEntity())
            enqueueUpdate(existing, updated, now)
            updated
        }
    }

    override suspend fun deleteTask(accountId: String, taskId: String) {
        val now = Instant.now(clock)
        transaction.commit {
            val existing = tasks.getById(accountId, taskId)?.toDomain()
            if (existing == null || existing.isDeleted) return@commit
            val tombstone = existing.copy(isDeleted = true, updatedAt = now)
            tasks.upsert(tombstone.toEntity())
            enqueueUpdate(existing, tombstone, now, OutboxOperationType.DELETE)
        }
    }

    /**
     * Enqueues a mutation with the snapshot it started from, so the engine can
     * tell a local change apart from a concurrent remote one.
     */
    private suspend fun MutationScope.enqueueUpdate(
        base: Task,
        updated: Task,
        now: Instant,
        operationType: OutboxOperationType = OutboxOperationType.UPDATE,
    ) {
        outbox.enqueue(
            target = target(updated),
            operationType = operationType,
            payloadJson = TaskPayloadCodec.encode(updated),
            baseline = RemoteBaseline(
                payloadJson = TaskPayloadCodec.encode(base),
                remoteVersion = base.remoteVersion,
            ),
            now = now,
        )
    }

    private fun target(task: Task): OutboxTarget =
        OutboxTarget(accountId = task.accountId, entityType = SyncEntityType.TASK, entityLocalId = task.id)
}
