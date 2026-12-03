package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/**
 * Header control a section renders in its own card: a single disclosure chevron
 * that toggles the body. Reordering controls were removed from the dashboard
 * (ADR 0001, D5) and now live only in Settings.
 */
@Composable
fun RowScope.SectionHostControls(actions: SectionHostActions) {
    IconButton(onClick = actions.onToggleExpanded) {
        Icon(
            imageVector = if (actions.expanded) {
                Icons.Filled.KeyboardArrowDown
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = stringResource(
                if (actions.expanded) R.string.section_host_collapse else R.string.section_host_expand,
            ),
        )
    }
}
