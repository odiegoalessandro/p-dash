package dev.personaldashboard.core.database.repository

import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskList
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The UI's only task source (Room, never the network). Every method is scoped to
 * one account, so no call can observe or mutate another account's data.
 */
interface TasksRepository {
    fun observeTaskLists(accountId: String): Flow<List<TaskList>>

    fun observeTasks(accountId: String, taskListId: String): Flow<List<Task>>

    fun observeActiveTaskCount(accountId: String): Flow<Int>

    fun observePendingOperationCount(accountId: String): Flow<Int>

    suspend fun createTask(
        accountId: String,
        taskListId: String,
        title: String,
        notes: String? = null,
        dueDate: LocalDate? = null,
    ): Task

    suspend fun updateTask(accountId: String, taskId: String, update: TaskUpdate): Task?

    suspend fun setTaskCompleted(accountId: String, taskId: String, completed: Boolean): Task?

    suspend fun deleteTask(accountId: String, taskId: String)
}
