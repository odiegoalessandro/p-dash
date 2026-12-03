package dev.personaldashboard.feature.settings

import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode

/** Settings interactions owned by [SettingsViewModel]. */
class SettingsActions(
    val onSetTheme: (ThemeMode) -> Unit,
    val onToggleSection: (DashboardSection) -> Unit,
    val onMoveSectionUp: (DashboardSection) -> Unit,
    val onMoveSectionDown: (DashboardSection) -> Unit,
)

/** Notification permission interactions owned by [SettingsViewModel]. */
class NotificationActions(
    val onPermissionResult: (Boolean, Boolean) -> Unit,
    val onRefreshPermission: () -> Unit,
    val onOpenNotificationSettings: () -> Unit,
)
