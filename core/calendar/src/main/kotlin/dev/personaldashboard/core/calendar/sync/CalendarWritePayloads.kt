package dev.personaldashboard.core.calendar.sync

import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.calendar.api.CalendarEventDto
import dev.personaldashboard.core.calendar.api.EventDateTimeBody
import dev.personaldashboard.core.calendar.api.EventInsertBody
import dev.personaldashboard.core.calendar.api.EventPatchBody
import dev.personaldashboard.core.calendar.api.EventReminderOverrideBody
import dev.personaldashboard.core.calendar.api.EventRemindersBody
import dev.personaldashboard.core.calendar.api.parseInstant
import dev.personaldashboard.core.database.sync.CalendarEventPayload
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import java.time.Instant

/** Write bodies never carry output-only fields, and reminders are always explicit. */
internal fun CalendarEventPayload.toInsertBody(id: String): EventInsertBody = EventInsertBody(
    id = id,
    summary = summary,
    description = description,
    start = EventDateTimeBody(dateTime = startAt, timeZone = timeZone),
    end = EventDateTimeBody(dateTime = endAt, timeZone = timeZone),
    reminders = remindersBody(reminderMinutes),
)

internal fun CalendarEventPayload.toPatchBody(): EventPatchBody = EventPatchBody(
    summary = summary,
    // Empty string clears the description; omitting it would leave the remote value.
    description = description.orEmpty(),
    start = EventDateTimeBody(dateTime = startAt, timeZone = timeZone),
    end = EventDateTimeBody(dateTime = endAt, timeZone = timeZone),
    reminders = remindersBody(reminderMinutes),
)

internal fun CalendarEventDto.toRemoteEntity(): RemoteEntity? {
    val eventId = id?.takeIf { it.isNotBlank() } ?: return null
    return RemoteEntity(remoteId = eventId, remoteVersion = etag)
}

internal fun notWritable(): RemoteSyncException = RemoteSyncException(
    CalendarEndpoints.STATUS_FORBIDDEN,
    "This calendar event cannot be modified.",
)

internal fun invalidPayload(): RemoteSyncException = RemoteSyncException(
    CalendarEndpoints.STATUS_UNPROCESSABLE_ENTITY,
    "The calendar payload is invalid.",
)

internal fun CalendarEventDto.matchesEvent(summary: String, start: Instant, end: Instant): Boolean =
    this.summary == summary &&
        parseInstant(this.start?.dateTime) == start &&
        parseInstant(this.end?.dateTime) == end

private fun remindersBody(minutes: Int?): EventRemindersBody = EventRemindersBody(
    useDefault = false,
    overrides = if (minutes == null) {
        emptyList()
    } else {
        listOf(EventReminderOverrideBody(method = CalendarEndpoints.REMINDER_METHOD_POPUP, minutes = minutes))
    },
)
