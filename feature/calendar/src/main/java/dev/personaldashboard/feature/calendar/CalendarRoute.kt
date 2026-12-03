package dev.personaldashboard.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionHostActions

/**
 * Stateful calendar entry point: collects the view model state and renders the
 * stateless [CalendarScreen].
 */
@Composable
fun CalendarRoute(
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    viewModel: CalendarViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        actions = CalendarActions(
            onRefresh = viewModel::refresh,
            onNewEvent = viewModel::openCreate,
            onEditEvent = viewModel::openEdit,
            onOpenSettings = onOpenSettings,
        ),
        editorActions = CalendarEditorActions(
            onDeleteEvent = viewModel::deleteEvent,
            onDismiss = viewModel::dismissEditor,
            onChange = viewModel::updateEditor,
            onSave = viewModel::saveEditor,
        ),
        modifier = modifier,
        hostActions = hostActions,
    )
}
