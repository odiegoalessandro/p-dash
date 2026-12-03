package dev.personaldashboard.core.database

import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.TaskStatus
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")

internal fun accountEntity(
    id: String = "account-1",
    email: String = "person@example.com",
): AccountEntity = AccountEntity(
    id = id,
    email = email,
    displayName = "Diego",
    updatedAt = NOW,
)

internal fun taskListEntity(
    id: String = "list-1",
    accountId: String = "account-1",
    title: String = "Inbox",
    isDeleted: Boolean = false,
): TaskListEntity = TaskListEntity(
    id = id,
    accountId = accountId,
    title = title,
    updatedAt = NOW,
    remoteId = null,
    remoteVersion = null,
    isDeleted = isDeleted,
)

internal fun taskEntity(
    id: String = "task-1",
    accountId: String = "account-1",
    taskListId: String = "list-1",
    position: Long = 0,
    isDeleted: Boolean = false,
): TaskEntity = TaskEntity(
    id = id,
    accountId = accountId,
    taskListId = taskListId,
    title = "Buy milk",
    updatedAt = NOW,
    notes = null,
    dueDate = null,
    status = TaskStatus.NEEDS_ACTION,
    position = position,
    remoteId = null,
    remoteVersion = null,
    isDeleted = isDeleted,
)

internal fun outboxEntity(
    operationId: String = "op-1",
    accountId: String = "account-1",
    state: OutboxOperationState = OutboxOperationState.PENDING,
    nextAttemptAt: Instant = NOW,
    createdAt: Instant = NOW,
): OutboxOperationEntity = OutboxOperationEntity(
    operationId = operationId,
    // Derived from the clock so fixture-built operations keep a stable order.
    sequence = createdAt.toEpochMilli(),
    accountId = accountId,
    entityType = SyncEntityType.TASK,
    entityLocalId = "task-1",
    operationType = OutboxOperationType.CREATE,
    payloadJson = "{}",
    basePayloadJson = null,
    remoteVersion = null,
    state = state,
    attemptCount = 0,
    nextAttemptAt = nextAttemptAt,
    lastError = null,
    createdAt = createdAt,
    updatedAt = createdAt,
)
