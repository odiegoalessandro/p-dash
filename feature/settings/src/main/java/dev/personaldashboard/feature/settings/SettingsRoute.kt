package dev.personaldashboard.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Composes the settings chrome with every integration panel. Each panel owns its
 * own view model, so the screen stays independent of the integration details.
 */
@Composable
fun SettingsRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val actions = SettingsActions(
        onSetTheme = viewModel::setThemeMode,
        onToggleSection = viewModel::toggleSection,
        onMoveSectionUp = viewModel::moveSectionUp,
        onMoveSectionDown = viewModel::moveSectionDown,
    )
    val notifications = NotificationActions(
        onPermissionResult = viewModel::recordPermissionResult,
        onRefreshPermission = viewModel::refreshPermissionState,
        onOpenNotificationSettings = { context.startActivity(viewModel.notificationSettingsIntent()) },
    )

    SettingsScreen(
        state = state,
        actions = actions,
        onClose = onClose,
        sections = SettingsSections(
            account = { GoogleAccountSection() },
            integrations = {
                NewsSourcesSection()
                TaskListsSection()
                CalendarsSection()
                ManualRefreshSection()
            },
            notifications = {
                NotificationsSection(state = state, actions = notifications)
                WeatherSettingsSection()
            },
        ),
        modifier = modifier,
    )
}
