package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.designsystem.components.SectionCard
import dev.personaldashboard.core.designsystem.theme.PDashTheme

/**
 * Settings panel: appearance and dashboard layout are owned here; the remaining
 * integration sections are supplied by [sections] so each keeps its own state
 * and view model.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    sections: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_title),
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onClick = onClose) {
                Text(text = stringResource(R.string.settings_close))
            }
        }
        AppearanceSection(state = state, actions = actions)
        SectionsOrderSection(state = state, actions = actions)
        sections()
    }
}

@Composable
private fun AppearanceSection(state: SettingsUiState, actions: SettingsActions) {
    SectionCard(title = stringResource(R.string.settings_appearance_title)) {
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
            sections = {},
        )
    }
}
