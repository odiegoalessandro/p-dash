package dev.personaldashboard.feature.youtube

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Stateful YouTube entry point: collects the view-model state and renders [YouTubeScreen]. */
@Composable
fun YouTubeRoute(viewModel: YouTubeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    YouTubeScreen(
        state = state,
        actions = YouTubeActions(
            onRefresh = viewModel::refresh,
            onSelectChannel = viewModel::selectChannel,
        ),
    )
}
