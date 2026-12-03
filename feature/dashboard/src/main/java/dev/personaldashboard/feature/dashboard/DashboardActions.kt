package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.common.preferences.DashboardSection

/**
 * Dashboard interactions, grouped so the screen composable stays readable.
 * Reordering is intentionally absent: it lives only in Settings (ADR 0001, D5).
 */
class DashboardActions(
    val onClose: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onToggleSection: (DashboardSection) -> Unit,
)
