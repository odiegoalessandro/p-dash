package dev.personaldashboard.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.designsystem.components.SectionHostActions

/**
 * Stateful dashboard entry point: collects persisted preferences from the view model
 * and renders the stateless [DashboardScreen] with feature-provided section content.
 */
@Composable
fun DashboardRoute(
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    sectionContent: @Composable (DashboardSection, SectionHostActions) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(),
) {
    val preferences by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        preferences = preferences,
        actions = DashboardActions(
            onClose = onClose,
            onOpenSettings = onOpenSettings,
            onToggleSection = viewModel::toggleSection,
            onMoveSectionUp = viewModel::moveSectionUp,
            onMoveSectionDown = viewModel::moveSectionDown,
        ),
        sectionContent = sectionContent,
        modifier = modifier,
    )
}
