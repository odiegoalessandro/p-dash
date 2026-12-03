package dev.personaldashboard.feature.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionHostActions

/** Stateful weather entry point: collects the view-model state and renders [WeatherScreen]. */
@Composable
fun WeatherRoute(
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    viewModel: WeatherViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherScreen(
        state = state,
        actions = WeatherActions(onRefresh = viewModel::refresh),
        modifier = modifier,
        hostActions = hostActions,
    )
}
