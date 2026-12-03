package dev.personaldashboard.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.theme.LocalPDashDarkTheme
import dev.personaldashboard.core.designsystem.theme.PDashGradients
import dev.personaldashboard.core.designsystem.theme.PDashTheme

/**
 * Floating dashboard panel. Sections follow the persisted order and expansion
 * state (R3.03), while their content is supplied by [sectionContent] so this
 * module never depends on another feature module. The dashboard owns ordering,
 * expansion and the chrome; each section owns its own data and actions.
 *
 * The panel chrome is a subtle background gradient with an icon-only header
 * (D4): a gear for Settings and a close button, both with PT-BR content
 * descriptions for TalkBack.
 */
@Composable
fun DashboardScreen(
    preferences: UiPreferences,
    actions: DashboardActions,
    sectionContent: @Composable (DashboardSection, SectionHostActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().heightIn(max = 640.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .background(brush = PDashGradients.backgroundBrush(dark = LocalPDashDarkTheme.current))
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
            style = MaterialTheme.typography.headlineSmall.copy(
                brush = PDashGradients.accentBrush(),
            ),
        )
        IconButton(onClick = actions.onOpenSettings) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.dashboard_settings),
            )
        }
        IconButton(onClick = actions.onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.dashboard_close),
            )
        }
    }
}

private fun DashboardSection.hostActions(
    preferences: UiPreferences,
    actions: DashboardActions,
): SectionHostActions = SectionHostActions(
    expanded = this in preferences.expandedSections,
    onToggleExpanded = { actions.onToggleSection(this) },
)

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
