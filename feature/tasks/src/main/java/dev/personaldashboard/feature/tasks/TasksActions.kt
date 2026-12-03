package dev.personaldashboard.feature.tasks

import dev.personaldashboard.core.tasks.TasksListOption

/** Tasks interactions, grouped so the screen composable stays readable. */
data class TasksActions(
    val onSelectList: (String) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onToggleCompleted: (TaskUi) -> Unit = {},
    val onDeleteTask: (TaskUi) -> Unit = {},
    val onCreateTask: () -> Unit = {},
    val onEditTask: (TaskUi) -> Unit = {},
    val onEditorChange: (TaskEditorUi) -> Unit = {},
    val onDismissEditor: () -> Unit = {},
    val onSubmitEditor: (TaskEditorUi) -> Unit = {},
    val onSetListPickerOpen: (Boolean) -> Unit = {},
    val onRefreshAvailableLists: () -> Unit = {},
    val onToggleListSelection: (TasksListOption) -> Unit = {},
    val onSetDefaultList: (String) -> Unit = {},
)
