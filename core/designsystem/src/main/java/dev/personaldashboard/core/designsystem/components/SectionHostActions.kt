package dev.personaldashboard.core.designsystem.components

import androidx.compose.runtime.Immutable

/**
 * Host-owned state a dashboard section needs to render its own header controls
 * and to know whether its body is expanded. Feature screens accept this from the
 * dashboard so ordering and expansion stay owned by `:feature:dashboard` while
 * the section content stays owned by its own feature module.
 */
@Immutable
data class SectionHostActions(
    val expanded: Boolean,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val onToggleExpanded: () -> Unit,
    val onMoveUp: () -> Unit,
    val onMoveDown: () -> Unit,
)
