package dev.personaldashboard.feature.tasks

import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListOption
import java.time.LocalDate

/** The resolved list selection plus the catalogue it came from. */
internal data class ListSelection(
    val lists: List<TasksListOption>,
    val defaultListId: String?,
    val listId: String?,
)

internal data class RefreshState(
    val refreshing: Boolean = false,
    val failure: TasksFailure? = null,
)

internal data class PickerState(
    val open: Boolean = false,
    val loading: Boolean = false,
    val available: List<TasksListOption> = emptyList(),
    val failure: TasksFailure? = null,
)

/** The four mutable slices that are not derived from Room. */
internal data class TransientState(
    val refresh: RefreshState,
    val picker: PickerState,
    val editor: TaskEditorUi?,
    val saving: Boolean,
)

/** Outbox rows still waiting to reach Google Tasks for the current account. */
internal data class PendingState(
    val ids: Set<String>,
    val count: Int,
)

/** Pure mappings shared by the view-model and its tests. */
internal object TasksUiMapper {
    /** Chosen list wins, then the stored default, then the first list. */
    fun resolveListId(lists: List<TasksListOption>, defaultListId: String?, chosen: String?): String? {
        if (lists.isEmpty()) return null
        val ids = lists.mapTo(HashSet()) { it.taskListId }
        return chosen?.takeIf { it in ids }
            ?: defaultListId?.takeIf { it in ids }
            ?: lists.first().taskListId
    }

    fun parseDate(text: String): LocalDate? = runCatching { LocalDate.parse(text) }.getOrNull()

    fun toUiState(
        accountId: String,
        selection: ListSelection,
        tasks: List<Task>,
        pending: PendingState,
        transient: TransientState,
    ): TasksUiState = TasksUiState(
        loading = false,
        accountId = accountId,
        lists = selection.lists.map { list ->
            TasksListUi(
                id = list.taskListId,
                title = list.title,
                isDefault = list.taskListId == selection.defaultListId,
            )
        },
        selectedListId = selection.listId,
        tasks = tasks.map { it.toTaskUi(pending = it.id in pending.ids) },
        pendingCount = pending.count,
        refreshing = transient.refresh.refreshing,
        failure = transient.refresh.failure,
        listPickerOpen = transient.picker.open,
        availableLists = transient.picker.available,
        loadingAvailableLists = transient.picker.loading,
        availableListsFailure = transient.picker.failure,
        editor = transient.editor,
        saving = transient.saving,
    )

    private fun Task.toTaskUi(pending: Boolean): TaskUi = TaskUi(
        id = id,
        title = title,
        notes = notes,
        dueLabel = dueDate?.toString(),
        completed = status == TaskStatus.COMPLETED,
        pending = pending,
    )
}
