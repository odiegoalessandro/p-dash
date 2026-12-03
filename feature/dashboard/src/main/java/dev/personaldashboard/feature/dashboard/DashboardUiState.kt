package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.common.preferences.UiPreferences

/** Everything the dashboard chrome renders: persisted layout plus sync health. */
data class DashboardUiState(
    val preferences: UiPreferences = UiPreferences(),
    val syncStatus: SyncStatus = SyncStatus(),
)
