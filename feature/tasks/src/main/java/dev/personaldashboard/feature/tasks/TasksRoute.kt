package dev.personaldashboard.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionHostActions

/** Stateful Tasks entry point: collects the view-model state and renders [TasksScreen]. */
@Composable
fun TasksRoute(
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    viewModel: TasksViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TasksScreen(
        state = state,
        actions = TasksActions(
            onSelectList = viewModel::selectList,
            onRefresh = viewModel::refresh,
            onToggleCompleted = viewModel::toggleCompleted,
            onDeleteTask = viewModel::deleteTask,
            onCreateTask = { viewModel.openEditor() },
            onEditTask = viewModel::openEditor,
            onEditorChange = viewModel::updateEditor,
            onDismissEditor = viewModel::dismissEditor,
            onSubmitEditor = viewModel::submitEditor,
            onSetListPickerOpen = viewModel::setListPickerOpen,
            onRefreshAvailableLists = { viewModel.setListPickerOpen(true) },
            onToggleListSelection = viewModel::toggleListSelection,
            onSetDefaultList = viewModel::setDefaultList,
        ),
        modifier = modifier,
        hostActions = hostActions,
    )
}
