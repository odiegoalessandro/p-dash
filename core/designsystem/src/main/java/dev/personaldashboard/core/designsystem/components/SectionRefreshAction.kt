package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/** Test tag for the header refresh icon on a dashboard card. */
const val SECTION_REFRESH_ACTION_TAG = "section_refresh_action"

/**
 * Icon-only header control that pulls a section on demand. The icon keeps every
 * card header light; the PT-BR content description still announces the action
 * to accessibility services and keeps it discoverable by tests.
 */
@Composable
fun RowScope.SectionRefreshAction(refreshing: Boolean, onRefresh: () -> Unit) {
    IconButton(
        onClick = onRefresh,
        enabled = !refreshing,
        modifier = Modifier.testTag(SECTION_REFRESH_ACTION_TAG),
    ) {
        Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = stringResource(R.string.section_refresh),
        )
    }
}
