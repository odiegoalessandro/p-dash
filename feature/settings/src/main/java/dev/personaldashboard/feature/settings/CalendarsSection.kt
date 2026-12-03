package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.calendar.CalendarSummary
import dev.personaldashboard.core.designsystem.components.SectionCard

/** Selection of the Google Calendars whose events appear on the dashboard. */
@Composable
fun CalendarsSection(viewModel: CalendarsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SectionCard(title = stringResource(R.string.settings_calendars_title)) {
        if (!state.hasAccount) {
            Text(
                text = stringResource(R.string.settings_calendars_no_account),
                style = MaterialTheme.typography.bodyMedium,
            )
            return@SectionCard
        }
        if (state.loaded && state.selected.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_calendars_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        state.selected.forEach { calendar ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = calendar.summary,
                    modifier = Modifier.weight(weight = 1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(
                    onClick = {
                        viewModel.toggleCalendar(
                            CalendarSummary(calendar.calendarId, calendar.summary),
                            selected = true,
                        )
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.settings_remove),
                    )
                }
            }
        }
        TextButton(
            onClick = viewModel::loadCalendars,
            enabled = !state.loading,
        ) {
            Text(text = stringResource(R.string.settings_calendars_load))
        }
        CalendarAdditions(
            selectedIds = state.selected.map { it.calendarId }.toSet(),
            available = state.available,
            onAdd = { calendar -> viewModel.toggleCalendar(calendar, selected = false) },
        )
    }
}

@Composable
private fun CalendarAdditions(
    selectedIds: Set<String>,
    available: List<CalendarSummary>,
    onAdd: (CalendarSummary) -> Unit,
) {
    val additions = available.filter { it.calendarId !in selectedIds }
    if (additions.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        additions.forEach { calendar ->
            FilterChip(
                selected = false,
                onClick = { onAdd(calendar) },
                label = { Text(text = calendar.summary) },
            )
        }
    }
}
