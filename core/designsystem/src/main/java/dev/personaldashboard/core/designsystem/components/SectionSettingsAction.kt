package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/** Test tag for the header gear that opens Settings from a dashboard card. */
const val SECTION_SETTINGS_ACTION_TAG = "section_settings_action"

/**
 * Header control a section renders when its configuration lives in Settings.
 * Keeping one shared composable keeps the gear in the same place and with the
 * same announcement on every card.
 */
@Composable
fun RowScope.SectionSettingsAction(onOpenSettings: () -> Unit) {
    IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.testTag(SECTION_SETTINGS_ACTION_TAG),
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.section_settings_open),
        )
    }
}
