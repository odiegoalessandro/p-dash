package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import kotlinx.coroutines.flow.Flow

/** Calendars the account can read, plus a failure when the list could not be fetched. */
data class CalendarListResult(
    val calendars: List<CalendarSummary>,
    val failure: CalendarFailure? = null,
)

/** A calendar from `calendarList.list`, before the user selects it. */
data class CalendarSummary(
    val calendarId: String,
    val summary: String,
)

/** Aggregate outcome of refreshing every selected calendar. */
data class CalendarRefreshResult(
    val outcome: CalendarRefreshOutcome,
    val failures: List<CalendarFailure> = emptyList(),
)

enum class CalendarRefreshOutcome {
    SUCCESS,
    PARTIAL,
    FAILED,
}

/**
 * The calendar surface the feature and settings screens depend on. Room is the
 * only observable source; [refresh] and [availableCalendars] hit the network.
 */
interface CalendarRepository {
    fun observeSelectedCalendars(accountId: String): Flow<List<SelectedCalendar>>

    /** The events in the −7/+30 day window across every selected calendar. */
    fun observeWindow(accountId: String, from: java.time.Instant, until: java.time.Instant): Flow<List<CalendarEvent>>

    /** Most severe sync state per locally-changed event id. */
    fun observeSyncStatuses(accountId: String): Flow<Map<String, CalendarSyncStatus>>

    suspend fun availableCalendars(accountId: String): CalendarListResult

    suspend fun selectCalendar(accountId: String, calendarId: String, summary: String)

    suspend fun deselectCalendar(accountId: String, calendarId: String)

    suspend fun refresh(accountId: String): CalendarRefreshResult

    suspend fun createEvent(
        accountId: String,
        calendarId: String,
        draft: CalendarEventDraft,
    ): CalendarEvent?

    suspend fun updateEvent(accountId: String, eventId: String, draft: CalendarEventDraft): CalendarEvent?

    suspend fun deleteEvent(accountId: String, eventId: String)
}
