package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.calendar.CalendarSummary
import dev.personaldashboard.core.model.CalendarEvent

/** Calendar section interactions, grouped so the screen composables stay readable. */
class CalendarActions(
    val onRefresh: () -> Unit,
    val onLoadCalendars: () -> Unit,
    val onToggleCalendar: (CalendarSummary, Boolean) -> Unit,
    val onNewEvent: () -> Unit,
    val onEditEvent: (CalendarEvent) -> Unit,
)

/** Create/edit dialog interactions, kept apart from the section-level actions. */
class CalendarEditorActions(
    val onDeleteEvent: () -> Unit,
    val onDismiss: () -> Unit,
    val onChange: ((CalendarEditorState) -> CalendarEditorState) -> Unit,
    val onSave: () -> Unit,
)
