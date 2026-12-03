package dev.personaldashboard.feature.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.DatePickerField
import dev.personaldashboard.core.designsystem.components.EmptyState
import dev.personaldashboard.core.designsystem.components.ErrorBanner
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionRefreshAction
import dev.personaldashboard.core.designsystem.components.SectionSettingsAction
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.components.SectionTitle
import dev.personaldashboard.core.designsystem.components.SyncStateBadge
import dev.personaldashboard.core.designsystem.components.SyncStateKind
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.tasks.TasksFailure

internal const val TASKS_DUE_FIELD_TAG = "tasks_editor_due"

/**
 * Tasks dashboard section. Room is the only task source, so the list renders
 * even offline; refresh failures and queued outbox mutations only add notices.
 * List subscription and the default list live in Settings; this card links there.
 */
@Composable
fun TasksScreen(
    state: TasksUiState,
    actions: TasksActions,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
) {
    DashboardSectionCard(
        title = SectionTitle(
            text = stringResource(R.string.tasks_title),
            icon = Icons.Filled.CheckCircle,
        ),
        modifier = modifier,
        hostActions = hostActions,
        extras = SectionExtras(
            summary = { SectionSummary(text = TasksSummary.text(state = state)) },
            headerActions = {
                SectionRefreshAction(refreshing = state.refreshing, onRefresh = actions.onRefresh)
                TextButton(onClick = actions.onCreateTask) {
                    Text(text = stringResource(R.string.tasks_new))
                }
                SectionSettingsAction(onOpenSettings = actions.onOpenSettings)
            },
        ),
    ) {
        TasksContent(state = state, actions = actions)
    }
}

@Composable
private fun TasksContent(state: TasksUiState, actions: TasksActions) {
    if (state.loading) {
        Column {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(height = 8.dp))
            Text(text = stringResource(R.string.tasks_loading), style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        state.failure?.let { failure ->
            ErrorBanner(message = stringResource(failure.messageRes()), onRetry = actions.onRefresh)
        }
        if (state.accountId == null) {
            EmptyState(
                icon = Icons.Filled.AccountCircle,
                message = stringResource(R.string.tasks_no_account),
            )
        } else if (state.lists.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.List,
                message = stringResource(R.string.tasks_no_lists),
            )
        } else {
            TaskList(state = state, actions = actions)
        }
    }
}

@Composable
private fun TaskList(state: TasksUiState, actions: TasksActions) {
    if (state.pendingCount > 0) {
        SyncStateBadge(
            kind = SyncStateKind.PENDING,
            label = stringResource(R.string.tasks_pending, state.pendingCount),
        )
    }
    if (state.tasks.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.CheckCircle,
            message = stringResource(R.string.tasks_empty),
            actionLabel = stringResource(R.string.tasks_empty_action),
            onAction = actions.onCreateTask,
        )
    } else {
        state.tasks.forEach { task -> TaskRow(task = task, actions = actions) }
    }
    state.editor?.let { editor ->
        TaskEditorDialog(editor = editor, saving = state.saving, actions = actions)
    }
}

@Composable
private fun TaskRow(task: TaskUi, actions: TasksActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { actions.onEditTask(task) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { actions.onToggleCompleted(task) },
        )
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
            )
            task.notes?.let { notes ->
                Text(text = notes, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            task.dueLabel?.let { due ->
                Text(
                    text = stringResource(R.string.tasks_due, due),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (task.pending) {
                SyncStateBadge(
                    kind = SyncStateKind.PENDING,
                    label = stringResource(R.string.tasks_pending_item),
                )
            }
        }
        IconButton(onClick = { actions.onDeleteTask(task) }) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.tasks_delete),
            )
        }
    }
}

@Composable
private fun TaskEditorDialog(editor: TaskEditorUi, saving: Boolean, actions: TasksActions) {
    AlertDialog(
        onDismissRequest = actions.onDismissEditor,
        title = {
            Text(stringResource(if (editor.isNew) R.string.tasks_new else R.string.tasks_edit))
        },
        text = {
            Column {
                OutlinedTextField(
                    value = editor.title,
                    onValueChange = { actions.onEditorChange(editor.copy(title = it)) },
                    label = { Text(stringResource(R.string.tasks_field_title)) },
                    singleLine = true,
                )
                Spacer(modifier = Modifier.height(height = 8.dp))
                OutlinedTextField(
                    value = editor.notes,
                    onValueChange = { actions.onEditorChange(editor.copy(notes = it)) },
                    label = { Text(stringResource(R.string.tasks_field_notes)) },
                    minLines = 2,
                )
                Spacer(modifier = Modifier.height(height = 8.dp))
                TaskDueField(editor = editor, actions = actions)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { actions.onSubmitEditor(editor) },
                enabled = !saving && editor.title.isNotBlank(),
            ) {
                Text(stringResource(if (saving) R.string.tasks_saving else R.string.tasks_save))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismissEditor, enabled = !saving) {
                Text(stringResource(R.string.tasks_cancel))
            }
        },
    )
}

@Composable
private fun TaskDueField(editor: TaskEditorUi, actions: TasksActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DatePickerField(
            label = stringResource(R.string.tasks_field_due),
            value = TasksUiMapper.parseDate(editor.dueDateText),
            onValueChange = { date ->
                actions.onEditorChange(
                    editor.copy(dueDateText = date.toString(), invalidDueDate = false),
                )
            },
            tag = TASKS_DUE_FIELD_TAG,
            modifier = Modifier.weight(weight = 1f),
        )
        if (editor.dueDateText.isNotEmpty()) {
            TextButton(
                onClick = {
                    actions.onEditorChange(
                        editor.copy(dueDateText = "", invalidDueDate = false),
                    )
                },
            ) {
                Text(stringResource(R.string.tasks_clear_due))
            }
        }
    }
}

private fun TasksFailure.messageRes(): Int = when (this) {
    TasksFailure.Unauthorized -> R.string.tasks_failure_unauthorized
    TasksFailure.QuotaExceeded -> R.string.tasks_failure_quota
    is TasksFailure.RateLimited -> R.string.tasks_failure_rate_limited
    TasksFailure.Forbidden -> R.string.tasks_failure_forbidden
    TasksFailure.NotFound -> R.string.tasks_failure_not_found
    is TasksFailure.ServerError -> R.string.tasks_failure_server
    TasksFailure.NetworkUnavailable -> R.string.tasks_failure_offline
    TasksFailure.MalformedResponse -> R.string.tasks_failure_malformed
    is TasksFailure.Unexpected -> R.string.tasks_failure_unexpected
}

@Preview(name = "Tasks")
@Composable
internal fun TasksScreenPreview() {
    PDashTheme {
        TasksScreen(
            state = TasksUiState(
                loading = false,
                accountId = "account",
                lists = listOf(
                    TasksListUi(id = "list-1", title = "Pessoal", isDefault = true),
                    TasksListUi(id = "list-2", title = "Trabalho", isDefault = false),
                ),
                selectedListId = "list-1",
                tasks = listOf(
                    TaskUi(
                        id = "task-1",
                        title = "Comprar pão",
                        notes = "Padaria da esquina",
                        dueLabel = "2026-12-03",
                        completed = false,
                        pending = true,
                    ),
                    TaskUi(
                        id = "task-2",
                        title = "Pagar contas",
                        notes = null,
                        dueLabel = null,
                        completed = true,
                        pending = false,
                    ),
                ),
                pendingCount = 1,
            ),
            actions = TasksActions(),
        )
    }
}
