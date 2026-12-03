package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.model.CalendarEvent

/**
 * Calendar section interactions, grouped so the screen composables stay
 * readable. Calendar selection moved to Settings, so the card only refreshes,
 * edits events and links to Settings.
 */
class CalendarActions(
    val onRefresh: () -> Unit,
    val onNewEvent: () -> Unit,
    val onEditEvent: (CalendarEvent) -> Unit,
    val onOpenSettings: () -> Unit,
)

/** Create/edit dialog interactions, kept apart from the section-level actions. */
class CalendarEditorActions(
    val onDeleteEvent: () -> Unit,
    val onDismiss: () -> Unit,
    val onChange: ((CalendarEditorState) -> CalendarEditorState) -> Unit,
    val onSave: () -> Unit,
)
