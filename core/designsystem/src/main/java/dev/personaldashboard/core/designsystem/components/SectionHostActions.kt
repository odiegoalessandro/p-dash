package dev.personaldashboard.core.designsystem.components

import androidx.compose.runtime.Immutable

/**
 * Host-driven actions a dashboard section exposes in its own header. Reordering
 * lives only in Settings (ADR 0001, D5), so the dashboard card only toggles its
 * own expansion state.
 */
@Immutable
data class SectionHostActions(
    val expanded: Boolean,
    val onToggleExpanded: () -> Unit,
)
