package dev.personaldashboard.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.designsystem.components.CollapsibleSectionBody
import dev.personaldashboard.core.designsystem.components.SectionCard
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.theme.LocalPDashDarkTheme
import dev.personaldashboard.core.designsystem.theme.PDashGradients
import dev.personaldashboard.core.designsystem.theme.PDashTheme

/**
 * Settings panel grouped into four collapsible categories (D9): Account,
 * Integrations, Appearance and Notifications. Every group starts collapsed so
 * the panel opens as four clear rows instead of a long scroll; the integration
 * bodies arrive through [sections] so each keeps its own state and view model.
 * Appearance is owned here: theme choice and dashboard section ordering.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    onClose: () -> Unit,
    sections: SettingsSections,
    modifier: Modifier = Modifier,
) {
    var expandedGroups by rememberSaveable { mutableStateOf(emptySet<String>()) }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .background(brush = PDashGradients.backgroundBrush(dark = LocalPDashDarkTheme.current))
                .verticalScroll(rememberScrollState())
                .padding(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            SettingsHeader(onClose = onClose)
            SettingsGroups(
                state = state,
                actions = actions,
                sections = sections,
                expandedGroups = expandedGroups,
                onToggleGroup = { id ->
                    expandedGroups = if (id in expandedGroups) expandedGroups - id else expandedGroups + id
                },
            )
        }
    }
}

@Composable
private fun SettingsGroups(
    state: SettingsUiState,
    actions: SettingsActions,
    sections: SettingsSections,
    expandedGroups: Set<String>,
    onToggleGroup: (String) -> Unit,
) {
    SettingsGroup(
        spec = SettingsGroupSpec(
            title = stringResource(R.string.settings_group_account),
            summary = stringResource(R.string.settings_account_summary),
            icon = Icons.Default.AccountCircle,
            expanded = ACCOUNT_GROUP in expandedGroups,
        ),
        onToggle = { onToggleGroup(ACCOUNT_GROUP) },
        content = sections.account,
    )
    SettingsGroup(
        spec = SettingsGroupSpec(
            title = stringResource(R.string.settings_group_integrations),
            summary = stringResource(R.string.settings_integrations_summary),
            icon = Icons.Default.Build,
            expanded = INTEGRATIONS_GROUP in expandedGroups,
        ),
        onToggle = { onToggleGroup(INTEGRATIONS_GROUP) },
        content = sections.integrations,
    )
    SettingsGroup(
        spec = SettingsGroupSpec(
            title = stringResource(R.string.settings_appearance_title),
            summary = stringResource(
                R.string.settings_appearance_summary,
                stringResource(state.themeMode.labelRes()),
            ),
            icon = Icons.Default.Create,
            expanded = APPEARANCE_GROUP in expandedGroups,
        ),
        onToggle = { onToggleGroup(APPEARANCE_GROUP) },
    ) {
        AppearanceSection(state = state, actions = actions)
        SectionsOrderSection(state = state, actions = actions)
    }
    SettingsGroup(
        spec = SettingsGroupSpec(
            title = stringResource(R.string.settings_notifications_title),
            summary = stringResource(
                when {
                    state.notificationsPermanentlyDenied -> R.string.settings_notifications_summary_blocked
                    state.notificationsEnabled -> R.string.settings_notifications_summary_enabled
                    state.notificationRequired -> R.string.settings_notifications_summary_required
                    else -> R.string.settings_notifications_summary_off
                },
            ),
            icon = Icons.Default.Notifications,
            expanded = NOTIFICATIONS_GROUP in expandedGroups,
        ),
        onToggle = { onToggleGroup(NOTIFICATIONS_GROUP) },
        content = sections.notifications,
    )
}

private data class SettingsGroupSpec(
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val expanded: Boolean,
)

@Composable
private fun SettingsHeader(onClose: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.settings_title),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.headlineSmall.copy(
                brush = PDashGradients.accentBrush(),
            ),
        )
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.settings_close),
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    spec: SettingsGroupSpec,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val stateLabel = stringResource(
        if (spec.expanded) R.string.settings_group_state_expanded else R.string.settings_group_state_collapsed,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .semantics { stateDescription = stateLabel }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = spec.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(width = 12.dp))
        Text(
            text = spec.title,
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(
            imageVector = if (spec.expanded) {
                Icons.Filled.KeyboardArrowDown
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = stringResource(
                if (spec.expanded) R.string.settings_group_collapse else R.string.settings_group_expand,
            ),
        )
    }
    CollapsibleSectionBody(
        expanded = spec.expanded,
        summary = {
            SectionSummary(
                text = spec.summary,
                modifier = Modifier.padding(start = 36.dp),
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                content()
            }
        },
    )
}

@Composable
private fun AppearanceSection(state: SettingsUiState, actions: SettingsActions) {
    SectionCard {
        Text(
            text = stringResource(R.string.settings_theme_label),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.themeMode == mode,
                    onClick = { actions.onSetTheme(mode) },
                    label = { Text(text = stringResource(mode.labelRes())) },
                )
            }
        }
    }
}

@Composable
private fun SectionsOrderSection(state: SettingsUiState, actions: SettingsActions) {
    SectionCard(title = stringResource(R.string.settings_sections_title)) {
        state.sectionOrder.forEachIndexed { index, section ->
            SectionOrderRow(
                section = section,
                expanded = section in state.expandedSections,
                canMoveUp = index > 0,
                canMoveDown = index < state.sectionOrder.lastIndex,
                actions = actions,
            )
        }
    }
}

@Composable
private fun SectionOrderRow(
    section: DashboardSection,
    expanded: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    actions: SettingsActions,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(section.titleRes()),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Switch(
            checked = expanded,
            onCheckedChange = { actions.onToggleSection(section) },
        )
        IconButton(onClick = { actions.onMoveSectionUp(section) }, enabled = canMoveUp) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.settings_move_up),
            )
        }
        IconButton(onClick = { actions.onMoveSectionDown(section) }, enabled = canMoveDown) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.settings_move_down),
            )
        }
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.SYSTEM -> R.string.settings_theme_system
}

internal fun DashboardSection.titleRes(): Int = when (this) {
    DashboardSection.WEATHER -> R.string.settings_section_weather
    DashboardSection.NEWS -> R.string.settings_section_news
    DashboardSection.YOUTUBE -> R.string.settings_section_youtube
    DashboardSection.TASKS -> R.string.settings_section_tasks
    DashboardSection.CALENDAR -> R.string.settings_section_calendar
}

private const val ACCOUNT_GROUP = "account"
private const val INTEGRATIONS_GROUP = "integrations"
private const val APPEARANCE_GROUP = "appearance"
private const val NOTIFICATIONS_GROUP = "notifications"

@Preview(name = "Settings")
@Composable
internal fun SettingsScreenPreview() {
    PDashTheme {
        SettingsScreen(
            state = SettingsUiState(),
            actions = SettingsActions(
                onSetTheme = {},
                onToggleSection = {},
                onMoveSectionUp = {},
                onMoveSectionDown = {},
            ),
            onClose = {},
            sections = SettingsSections(),
        )
    }
}
