package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard
import dev.personaldashboard.core.tasks.TasksListOption

/** Selection of the Google Tasks lists to sync, plus the per-account default. */
@Composable
fun TaskListsSection(viewModel: TaskListsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SectionCard(title = stringResource(R.string.settings_tasks_title)) {
        if (!state.hasAccount) {
            Text(
                text = stringResource(R.string.settings_tasks_no_account),
                style = MaterialTheme.typography.bodyMedium,
            )
            return@SectionCard
        }
        if (state.loaded && state.selected.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_tasks_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        state.selected.forEach { option ->
            SelectedListRow(
                option = option,
                isDefault = option.taskListId == state.defaultListId,
                onMakeDefault = { viewModel.setDefault(option) },
                onRemove = { viewModel.toggleSelection(option, selected = true) },
            )
        }
        TextButton(
            onClick = viewModel::loadLists,
            enabled = !state.loading,
        ) {
            Text(text = stringResource(R.string.settings_tasks_load))
        }
        AvailableLists(
            selected = state.selected,
            available = state.available,
            onAdd = { option -> viewModel.toggleSelection(option, selected = false) },
        )
    }
}

@Composable
private fun SelectedListRow(
    option: TasksListOption,
    isDefault: Boolean,
    onMakeDefault: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = option.title,
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (isDefault) {
            Text(
                text = stringResource(R.string.settings_tasks_default),
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            TextButton(onClick = onMakeDefault) {
                Text(text = stringResource(R.string.settings_tasks_make_default))
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.settings_remove),
            )
        }
    }
}

@Composable
private fun AvailableLists(
    selected: List<TasksListOption>,
    available: List<TasksListOption>,
    onAdd: (TasksListOption) -> Unit,
) {
    val selectedIds = selected.map { it.taskListId }.toSet()
    val additions = available.filter { it.taskListId !in selectedIds }
    if (additions.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        additions.forEach { option ->
            FilterChip(
                selected = false,
                onClick = { onAdd(option) },
                label = { Text(text = option.title) },
            )
        }
    }
}
