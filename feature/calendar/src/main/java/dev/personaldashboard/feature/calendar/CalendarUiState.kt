package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.calendar.CalendarSummary
import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import java.time.LocalDate

/** Everything the calendar section renders, derived from Room and the account. */
data class CalendarUiState(
    val hasAccount: Boolean = false,
    val selectedCalendars: List<SelectedCalendar> = emptyList(),
    val availableCalendars: List<CalendarSummary> = emptyList(),
    val days: List<CalendarDay> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingCalendars: Boolean = false,
    val hasLoadedCalendars: Boolean = false,
    val error: CalendarUiError? = null,
    val editor: CalendarEditorState? = null,
) {
    val isEmpty: Boolean get() = days.isEmpty()
}

data class CalendarDay(
    val date: LocalDate,
    val events: List<CalendarEventItem>,
)

data class CalendarEventItem(
    val event: CalendarEvent,
    val timeLabel: String,
    val calendarLabel: String,
    val syncStatus: CalendarSyncStatus?,
)

enum class CalendarUiError {
    NETWORK,
    UNAUTHORIZED,
    FORBIDDEN,
    SERVER,
    UNKNOWN,
}

/** Create/edit dialog state. `eventId == null` means creating a new event. */
data class CalendarEditorState(
    val eventId: String? = null,
    val calendarId: String = "",
    val calendarOptions: List<SelectedCalendar> = emptyList(),
    val summary: String = "",
    val description: String = "",
    val start: String = "",
    val end: String = "",
    val timeZone: String = "",
    val reminderMinutes: String = "",
    val isSaving: Boolean = false,
    val error: CalendarEditorError? = null,
) {
    val isEditing: Boolean get() = eventId != null
}

enum class CalendarEditorError {
    SUMMARY_REQUIRED,
    INVALID_DATE,
    INVALID_RANGE,
    INVALID_REMINDER,
    INVALID_TIME_ZONE,
    SAVE_FAILED,
}
