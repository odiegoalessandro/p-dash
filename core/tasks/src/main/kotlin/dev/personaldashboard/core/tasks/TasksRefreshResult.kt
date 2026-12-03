package dev.personaldashboard.core.tasks

import java.time.Instant

/** A Google Tasks list that the user can choose to sync. */
data class TasksListOption(
    val taskListId: String,
    val title: String,
)

/** Outcome of reading the user's remote task lists. */
sealed interface TasksListsResult {
    data class Success(val lists: List<TasksListOption>) : TasksListsResult

    data class Failure(val failure: TasksFailure) : TasksListsResult
}

enum class TasksRefreshStatus {
    /** Every selected list refreshed. */
    SUCCESS,

    /** At least one list refreshed and at least one failed. */
    PARTIAL,

    /** Nothing could be refreshed. */
    FAILED,

    /** The account has not selected any list yet. */
    NO_SELECTION,
}

/** A failed list inside an otherwise successful refresh. */
data class TasksListFailure(
    val taskListId: String,
    val failure: TasksFailure,
)

/** What one refresh wrote, using the injected clock for [refreshedAt]. */
data class TasksRefreshResult(
    val status: TasksRefreshStatus,
    val refreshedAt: Instant,
    val listsRefreshed: Int = 0,
    val tasksWritten: Int = 0,
    val failures: List<TasksListFailure> = emptyList(),
)
