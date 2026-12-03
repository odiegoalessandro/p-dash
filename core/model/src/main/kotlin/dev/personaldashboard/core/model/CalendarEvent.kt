package dev.personaldashboard.core.model

import java.time.Instant

/**
 * A locally cached calendar event. [remoteId] and [remoteVersion] track server
 * identity and ETag so outbox operations can reconcile without duplicating
 * events; a null [remoteId] means the event has not been pushed yet.
 */
data class CalendarEvent(
    val id: String,
    val accountId: String,
    val calendarId: String,
    val summary: String,
    val startAt: Instant,
    val endAt: Instant,
    val timeZone: String,
    val description: String? = null,
    val reminderMinutes: Int? = null,
    val updatedAt: Instant,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
)
