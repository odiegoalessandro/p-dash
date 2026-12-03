package dev.personaldashboard.core.model

/**
 * A Google Tasks list the user opted into syncing. Selection is per account so
 * switching accounts never leaks one user's chosen lists into another's view.
 */
data class SelectedTaskList(
    val accountId: String,
    val taskListId: String,
    val title: String,
)

/** A Google Calendar the user opted into syncing, scoped to one account. */
data class SelectedCalendar(
    val accountId: String,
    val calendarId: String,
    val summary: String,
)
