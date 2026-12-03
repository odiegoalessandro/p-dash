package dev.personaldashboard.core.calendar.api

import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** A remote event as the local cache understands it. */
internal data class RemoteCalendarEvent(
    val event: CalendarEvent,
    val etag: String?,
    val cancelled: Boolean,
)

internal fun CalendarListEntryDto.toSelectedCalendar(accountId: String): SelectedCalendar? {
    val calendarId = id?.takeIf { it.isNotBlank() }
    return if (calendarId == null || deleted == true) {
        null
    } else {
        SelectedCalendar(
            accountId = accountId,
            calendarId = calendarId,
            summary = summary?.takeIf { it.isNotBlank() } ?: calendarId,
        )
    }
}

/**
 * Maps a wire event onto [CalendarEvent]. Timed events use `start.dateTime`;
 * all-day events expose `start.date` and are anchored at midnight in the
 * calendar's time zone. Returns null when the bounds are missing or unparsable.
 */
internal fun CalendarEventDto.toRemoteCalendarEvent(
    accountId: String,
    calendarId: String,
    fallbackTimeZone: String?,
): RemoteCalendarEvent? = run {
    val eventId = id?.takeIf { it.isNotBlank() } ?: return@run null
    val zone = resolveZone(start?.timeZone ?: fallbackTimeZone)
    val startAt = parseStart(start, zone) ?: return@run null
    val endAt = parseEnd(end, zone) ?: return@run null

    val event = CalendarEvent(
        id = eventId,
        accountId = accountId,
        calendarId = calendarId,
        summary = summary?.takeIf { it.isNotBlank() } ?: eventId,
        startAt = startAt,
        endAt = endAt,
        timeZone = zone.id,
        description = description?.takeIf { it.isNotBlank() },
        reminderMinutes = reminderMinutes(),
        updatedAt = parseInstant(updated) ?: Instant.EPOCH,
        remoteId = eventId,
        remoteVersion = etag,
        isDeleted = status == CalendarEndpoints.STATUS_CANCELLED,
    )
    RemoteCalendarEvent(
        event = event,
        etag = etag,
        cancelled = status == CalendarEndpoints.STATUS_CANCELLED,
    )
}

private fun CalendarEventDto.reminderMinutes(): Int? = run {
    val remindersValue = reminders ?: return@run null
    if (remindersValue.useDefault == true) return@run null
    remindersValue.overrides
        .firstOrNull { it.method == CalendarEndpoints.REMINDER_METHOD_POPUP }
        ?.minutes
}

private fun parseStart(dto: EventDateTimeDto?, zone: ZoneId): Instant? {
    val dateTime = dto?.dateTime
    val date = dto?.date
    return when {
        dateTime != null -> parseInstant(dateTime)
        date != null -> parseAllDay(date, zone)
        else -> null
    }
}

private fun parseEnd(dto: EventDateTimeDto?, zone: ZoneId): Instant? {
    val dateTime = dto?.dateTime
    val date = dto?.date
    // All-day `end.date` is exclusive; anchoring at its midnight keeps the span right.
    return when {
        dateTime != null -> parseInstant(dateTime)
        date != null -> parseAllDay(date, zone)
        else -> null
    }
}

private fun parseAllDay(date: String, zone: ZoneId): Instant? =
    try {
        LocalDate.parse(date).atStartOfDay(zone).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }

internal fun parseInstant(raw: String?): Instant? {
    if (raw.isNullOrBlank()) return null
    return try {
        Instant.parse(raw)
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(raw).atZone(ZoneId.of(CalendarEndpoints.DEFAULT_TIME_ZONE))
                .toInstant()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

/** Accepts a wire time zone only when the JDK recognises it. */
internal fun resolveZone(raw: String?): ZoneId =
    raw?.let {
        try {
            ZoneId.of(it)
        } catch (_: DateTimeException) {
            null
        }
    } ?: ZoneId.of(CalendarEndpoints.DEFAULT_TIME_ZONE)
