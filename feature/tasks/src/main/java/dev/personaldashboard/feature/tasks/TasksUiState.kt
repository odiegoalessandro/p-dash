package dev.personaldashboard.feature.tasks

import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListOption

/**
 * Render-ready Tasks state. Room is the only task source, so [tasks] is always
 * the cached mirror; [refreshing] and [failure] only describe the last pull.
 */
data class TasksUiState(
    val loading: Boolean = true,
    val accountId: String? = null,
    val lists: List<TasksListUi> = emptyList(),
    val selectedListId: String? = null,
    val tasks: List<TaskUi> = emptyList(),
    val pendingCount: Int = 0,
    val refreshing: Boolean = false,
    val failure: TasksFailure? = null,
    val listPickerOpen: Boolean = false,
    val availableLists: List<TasksListOption> = emptyList(),
    val loadingAvailableLists: Boolean = false,
    val availableListsFailure: TasksFailure? = null,
    val editor: TaskEditorUi? = null,
    val saving: Boolean = false,
)

/** One selected list, with the default hinted so the chip can mark it. */
data class TasksListUi(
    val id: String,
    val title: String,
    val isDefault: Boolean,
)

/** One task row; [pending] means its change is still queued in the outbox. */
data class TaskUi(
    val id: String,
    val title: String,
    val notes: String?,
    val dueLabel: String?,
    val completed: Boolean,
    val pending: Boolean,
)

/** The create/edit dialog contents. [taskId] null means a new task. */
data class TaskEditorUi(
    val taskId: String? = null,
    val title: String = "",
    val notes: String = "",
    val dueDateText: String = "",
    val invalidDueDate: Boolean = false,
) {
    val isNew: Boolean get() = taskId == null
}
