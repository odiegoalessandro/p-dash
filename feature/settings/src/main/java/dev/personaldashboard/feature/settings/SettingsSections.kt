package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable

/**
 * Bodies of the collapsible settings groups owned by other modules. Keeping them
 * as separate slots lets this screen place each one under the right group
 * (Account, Integrations, Notifications) without knowing how it loads data.
 */
class SettingsSections(
    val account: @Composable ColumnScope.() -> Unit = {},
    val integrations: @Composable ColumnScope.() -> Unit = {},
    val notifications: @Composable ColumnScope.() -> Unit = {},
)
