package dev.personaldashboard.feature.news

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionHostActions

/** Stateful news entry point: collects the view-model state and renders [NewsScreen]. */
@Composable
fun NewsRoute(
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    viewModel: NewsViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NewsScreen(
        state = state,
        actions = NewsActions(
            onRefresh = viewModel::refresh,
            onOpenSettings = onOpenSettings,
        ),
        modifier = modifier,
        hostActions = hostActions,
    )
}
