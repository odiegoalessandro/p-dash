package dev.personaldashboard.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.designsystem.components.SectionCard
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
    var accountExpanded by rememberSaveable { mutableStateOf(false) }
    var integrationsExpanded by rememberSaveable { mutableStateOf(false) }
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var notificationsExpanded by rememberSaveable { mutableStateOf(false) }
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
            SettingsGroup(
                title = stringResource(R.string.settings_group_account),
                expanded = accountExpanded,
                onToggle = { accountExpanded = !accountExpanded },
                content = sections.account,
            )
            SettingsGroup(
                title = stringResource(R.string.settings_group_integrations),
                expanded = integrationsExpanded,
                onToggle = { integrationsExpanded = !integrationsExpanded },
                content = sections.integrations,
            )
            SettingsGroup(
                title = stringResource(R.string.settings_appearance_title),
                expanded = appearanceExpanded,
                onToggle = { appearanceExpanded = !appearanceExpanded },
            ) {
                AppearanceSection(state = state, actions = actions)
                SectionsOrderSection(state = state, actions = actions)
            }
            SettingsGroup(
                title = stringResource(R.string.settings_notifications_title),
                expanded = notificationsExpanded,
                onToggle = { notificationsExpanded = !notificationsExpanded },
                content = sections.notifications,
            )
        }
    }
}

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
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(
                if (expanded) R.string.settings_group_collapse else R.string.settings_group_expand,
            ),
        )
    }
    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp), content = content)
    }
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
