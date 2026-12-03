package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable

/**
 * Optional slots of a [DashboardSectionCard] that sit beside the body:
 * [headerActions] renders on its own line below the title, and [summary]
 * replaces the body while the section is collapsed.
 */
class SectionExtras(
    val headerActions: @Composable RowScope.() -> Unit = {},
    val summary: (@Composable ColumnScope.() -> Unit)? = null,
)
