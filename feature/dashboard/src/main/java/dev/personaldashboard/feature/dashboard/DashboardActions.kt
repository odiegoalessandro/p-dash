package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.common.preferences.DashboardSection

/** Dashboard interactions, grouped so the screen composable stays readable. */
class DashboardActions(
    val onClose: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onToggleSection: (DashboardSection) -> Unit,
    val onMoveSectionUp: (DashboardSection) -> Unit,
    val onMoveSectionDown: (DashboardSection) -> Unit,
)
