package dev.personaldashboard.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.EmptyState
import dev.personaldashboard.core.designsystem.components.ErrorBanner
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionSettingsAction
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.components.SectionTitle
import java.time.LocalDate

/**
 * Stateless calendar section. Day grouping, labels and sync badges come from the
 * view model; this composable only renders them and forwards user intents.
 */
@Composable
fun CalendarScreen(
    state: CalendarUiState,
    actions: CalendarActions,
    editorActions: CalendarEditorActions,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
) {
    DashboardSectionCard(
        title = SectionTitle(
            text = stringResource(id = R.string.calendar_title),
            icon = Icons.Filled.DateRange,
        ),
        modifier = modifier.fillMaxWidth(),
        hostActions = hostActions,
        extras = SectionExtras(
            summary = { SectionSummary(text = calendarSummary(state = state)) },
            headerActions = {
                TextButton(onClick = actions.onRefresh, enabled = !state.isRefreshing) {
                    Text(
                        text = stringResource(
                            id = if (state.isRefreshing) {
                                R.string.calendar_refreshing
                            } else {
                                R.string.calendar_refresh
                            },
                        ),
                    )
                }
                SectionSettingsAction(onOpenSettings = actions.onOpenSettings)
            },
        ),
    ) {
        CalendarBody(state = state, actions = actions)
    }
    state.editor?.let { editor ->
        CalendarEditorDialog(editor = editor, actions = editorActions)
    }
}

@Composable
private fun calendarSummary(state: CalendarUiState): String {
    val eventCount = state.days.sumOf { day -> day.events.size }
    return when {
        !state.hasAccount -> stringResource(id = R.string.calendar_no_account)
        eventCount == 0 -> stringResource(id = R.string.calendar_empty)
        else -> pluralStringResource(
            id = R.plurals.calendar_summary_events,
            count = eventCount,
            eventCount,
        )
    }
}

@Composable
private fun CalendarBody(state: CalendarUiState, actions: CalendarActions) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        if (!state.hasAccount) {
            EmptyState(
                icon = Icons.Filled.AccountCircle,
                message = stringResource(id = R.string.calendar_no_account),
            )
            return@Column
        }
        state.error?.let { error ->
            ErrorBanner(
                message = stringResource(id = error.messageRes()),
                onRetry = actions.onRefresh,
            )
        }
        TextButton(onClick = actions.onNewEvent, enabled = state.selectedCalendars.isNotEmpty()) {
            Text(text = stringResource(id = R.string.calendar_new_event))
        }
        val visibleDays = state.days.filter { it.events.isNotEmpty() }
        if (visibleDays.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.DateRange,
                message = stringResource(id = R.string.calendar_empty),
            )
        } else {
            val today = LocalDate.now()
            visibleDays.forEach { day ->
                CalendarDaySection(day = day, today = today, onEdit = actions.onEditEvent)
            }
        }
        if (state.selectedCalendars.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.DateRange,
                message = stringResource(id = R.string.calendar_no_calendars),
            )
        }
    }
}

private fun CalendarUiError.messageRes(): Int = when (this) {
    CalendarUiError.NETWORK -> R.string.calendar_error_network
    CalendarUiError.UNAUTHORIZED -> R.string.calendar_error_unauthorized
    CalendarUiError.FORBIDDEN -> R.string.calendar_error_forbidden
    CalendarUiError.SERVER -> R.string.calendar_error_server
    CalendarUiError.UNKNOWN -> R.string.calendar_error_unknown
}
