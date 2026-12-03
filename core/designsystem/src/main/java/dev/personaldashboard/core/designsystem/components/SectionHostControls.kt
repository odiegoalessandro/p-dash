package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/**
 * Header controls a section renders in its own card: move up/down within the
 * dashboard order and toggle the body. The icons stay distinct from the move
 * arrows by using a right/down disclosure chevron for expansion.
 */
@Composable
fun RowScope.SectionHostControls(actions: SectionHostActions) {
    IconButton(onClick = actions.onMoveUp, enabled = actions.canMoveUp) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(R.string.section_host_move_up),
        )
    }
    IconButton(onClick = actions.onMoveDown, enabled = actions.canMoveDown) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.section_host_move_down),
        )
    }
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
