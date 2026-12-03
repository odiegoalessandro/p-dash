package dev.personaldashboard.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.calendar.CalendarSummary

/**
 * Calendar picker: selected calendars can be removed, and the calendars available
 * to the account can be added once the list has been fetched.
 */
@Composable
internal fun CalendarSelectionSection(state: CalendarUiState, actions: CalendarActions) {
    val selectedIds = state.selectedCalendars.map { it.calendarId }.toSet()
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        Text(
            text = stringResource(id = R.string.calendar_manage),
            style = MaterialTheme.typography.titleSmall,
        )
        state.selectedCalendars.forEach { calendar ->
            FilterChip(
                selected = true,
                onClick = {
                    actions.onToggleCalendar(
                        CalendarSummary(
                            calendarId = calendar.calendarId,
                            summary = calendar.summary,
                        ),
                        false,
                    )
                },
                label = { Text(text = calendar.summary) },
            )
        }
        if (!state.hasLoadedCalendars) {
            TextButton(
                onClick = actions.onLoadCalendars,
                enabled = !state.isLoadingCalendars,
            ) {
                Text(text = stringResource(id = R.string.calendar_load_calendars))
            }
        } else {
            state.availableCalendars
                .filter { it.calendarId !in selectedIds }
                .forEach { calendar ->
                    FilterChip(
                        selected = false,
                        onClick = { actions.onToggleCalendar(calendar, true) },
                        label = { Text(text = calendar.summary) },
                    )
                }
        }
    }
}
