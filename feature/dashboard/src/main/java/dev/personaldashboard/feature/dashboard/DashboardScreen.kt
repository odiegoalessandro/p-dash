package dev.personaldashboard.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.theme.PDashTheme

/**
 * Floating dashboard panel. Sections follow the persisted order and expansion
 * state (R3.03), while their content is supplied by [sectionContent] so this
 * module never depends on another feature module. The dashboard owns ordering,
 * expansion and the chrome; each section owns its own data and actions.
 */
@Composable
fun DashboardScreen(
    preferences: UiPreferences,
    actions: DashboardActions,
    sectionContent: @Composable (DashboardSection, SectionHostActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth().heightIn(max = 640.dp)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            DashboardHeader(actions = actions)
            preferences.sectionOrder.forEach { section ->
                sectionContent(section, section.hostActions(preferences, actions))
            }
        }
    }
}

@Composable
private fun DashboardHeader(actions: DashboardActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.dashboard_title),
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.headlineSmall,
        )
        TextButton(onClick = actions.onOpenSettings) {
            Text(text = stringResource(R.string.dashboard_settings))
        }
        TextButton(onClick = actions.onClose) {
            Text(text = stringResource(R.string.dashboard_close))
        }
    }
}

private fun DashboardSection.hostActions(
    preferences: UiPreferences,
    actions: DashboardActions,
): SectionHostActions {
    val index = preferences.sectionOrder.indexOf(this)
    return SectionHostActions(
        expanded = this in preferences.expandedSections,
        canMoveUp = index > 0,
        canMoveDown = index in 0 until preferences.sectionOrder.lastIndex,
        onToggleExpanded = { actions.onToggleSection(this) },
        onMoveUp = { actions.onMoveSectionUp(this) },
        onMoveDown = { actions.onMoveSectionDown(this) },
    )
}

private fun DashboardSection.titleRes(): Int = when (this) {
    DashboardSection.WEATHER -> R.string.section_weather
    DashboardSection.NEWS -> R.string.section_news
    DashboardSection.YOUTUBE -> R.string.section_youtube
    DashboardSection.TASKS -> R.string.section_tasks
    DashboardSection.CALENDAR -> R.string.section_calendar
}

@Preview(name = "Dashboard")
@Composable
internal fun DashboardScreenPreview() {
    PDashTheme {
        DashboardScreen(
            preferences = UiPreferences(),
            actions = DashboardActions(
                onClose = {},
                onOpenSettings = {},
                onToggleSection = {},
                onMoveSectionUp = {},
                onMoveSectionDown = {},
            ),
            sectionContent = { section, hostActions ->
                DashboardSectionCard(
                    title = stringResource(section.titleRes()),
                    hostActions = hostActions,
                ) {
                    Text(
                        text = stringResource(R.string.section_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
        )
    }
}
