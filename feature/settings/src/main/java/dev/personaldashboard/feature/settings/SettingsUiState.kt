package dev.personaldashboard.feature.settings

import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode

/** Everything the settings chrome needs: appearance, section layout and notification state. */
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sectionOrder: List<DashboardSection> = DashboardSection.entries,
    val expandedSections: Set<DashboardSection> = DashboardSection.entries.toSet(),
    val notificationRequired: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val notificationsPermanentlyDenied: Boolean = false,
)
