package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import dev.personaldashboard.core.designsystem.R

/**
 * Header control a section renders in its own card: a single disclosure chevron
 * that toggles the body. The content description names the action and the state
 * description reports the current state, so TalkBack announces both. Reordering
 * controls were removed from the dashboard (ADR 0001, D5) and now live only in
 * Settings.
 */
@Composable
fun RowScope.SectionHostControls(actions: SectionHostActions) {
    val stateLabel = stringResource(
        if (actions.expanded) {
            R.string.section_host_state_expanded
        } else {
            R.string.section_host_state_collapsed
        },
    )
    IconButton(
        onClick = actions.onToggleExpanded,
        modifier = Modifier.semantics {
            stateDescription = stateLabel
        },
    ) {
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
