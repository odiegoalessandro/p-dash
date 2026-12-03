package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.model.Account
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskList

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    email = email,
    displayName = displayName,
    updatedAt = updatedAt,
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    email = email,
    displayName = displayName,
    updatedAt = updatedAt,
)

fun TaskListEntity.toDomain(): TaskList = TaskList(
    id = id,
    accountId = accountId,
    title = title,
    updatedAt = updatedAt,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)

fun TaskList.toEntity(): TaskListEntity = TaskListEntity(
    id = id,
    accountId = accountId,
    title = title,
    updatedAt = updatedAt,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    accountId = accountId,
    taskListId = taskListId,
    title = title,
    updatedAt = updatedAt,
    notes = notes,
    dueDate = dueDate,
    status = status,
    position = position,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    accountId = accountId,
    taskListId = taskListId,
    title = title,
    updatedAt = updatedAt,
    notes = notes,
    dueDate = dueDate,
    status = status,
    position = position,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)
