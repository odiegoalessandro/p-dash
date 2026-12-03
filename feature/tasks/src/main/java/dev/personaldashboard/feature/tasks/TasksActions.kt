package dev.personaldashboard.feature.tasks

/**
 * Tasks interactions, grouped so the screen composable stays readable. List
 * subscription and the default list moved to Settings, so this card only edits
 * the tasks themselves and links to Settings.
 */
data class TasksActions(
    val onRefresh: () -> Unit = {},
    val onToggleCompleted: (TaskUi) -> Unit = {},
    val onDeleteTask: (TaskUi) -> Unit = {},
    val onCreateTask: () -> Unit = {},
    val onEditTask: (TaskUi) -> Unit = {},
    val onEditorChange: (TaskEditorUi) -> Unit = {},
    val onDismissEditor: () -> Unit = {},
    val onSubmitEditor: (TaskEditorUi) -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)
