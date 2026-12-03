package dev.personaldashboard.core.calendar.api

import dev.personaldashboard.core.calendar.CalendarEndpoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CalendarDtoMappersTest {
    @Test
    fun mapsATimedEventWithItsReminderAndEtag() {
        val dto = CalendarEventDto(
            id = "event-1",
            etag = "\"etag-1\"",
            summary = "Standup",
            description = "Daily sync",
            start = EventDateTimeDto(dateTime = "2026-01-02T10:00:00Z", timeZone = ZONE),
            end = EventDateTimeDto(dateTime = "2026-01-02T11:00:00Z", timeZone = ZONE),
            organizer = EventOrganizerDto(self = true),
            reminders = EventRemindersDto(
                useDefault = false,
                overrides = listOf(EventReminderOverrideDto(method = "popup", minutes = 10)),
            ),
            updated = "2026-01-01T00:00:00Z",
        )

        val remote = requireNotNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", fallbackTimeZone = null))

        assertEquals("event-1", remote.event.id)
        assertEquals("event-1", remote.event.remoteId)
        assertEquals("\"etag-1\"", remote.event.remoteVersion)
        assertEquals(Instant.parse("2026-01-02T10:00:00Z"), remote.event.startAt)
        assertEquals(Instant.parse("2026-01-02T11:00:00Z"), remote.event.endAt)
        assertEquals(ZONE, remote.event.timeZone)
        assertEquals(10, remote.event.reminderMinutes)
        assertFalse(remote.cancelled)
    }

    @Test
    fun allDayEventsAnchorAtMidnightInTheFallbackZone() {
        val dto = CalendarEventDto(
            id = "event-2",
            summary = "Holiday",
            start = EventDateTimeDto(date = "2026-01-03"),
            end = EventDateTimeDto(date = "2026-01-04"),
        )

        val remote = requireNotNull(
            dto.toRemoteCalendarEvent(ACCOUNT, "primary", fallbackTimeZone = "America/Sao_Paulo"),
        )

        assertEquals(Instant.parse("2026-01-03T03:00:00Z"), remote.event.startAt)
        assertEquals("America/Sao_Paulo", remote.event.timeZone)
    }

    @Test
    fun cancelledEventsBecomeTombstones() {
        val dto = CalendarEventDto(
            id = "event-3",
            status = CalendarEndpoints.STATUS_CANCELLED,
            summary = "Removed",
            start = EventDateTimeDto(dateTime = "2026-01-02T10:00:00Z"),
            end = EventDateTimeDto(dateTime = "2026-01-02T11:00:00Z"),
        )

        val remote = requireNotNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", null))

        assertTrue(remote.cancelled)
        assertTrue(remote.event.isDeleted)
    }

    @Test
    fun missingBoundsMapToNull() {
        val dto = CalendarEventDto(id = "event-4", summary = "Broken")

        assertNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", null))
    }

    @Test
    fun missingIdMapsToNull() {
        val dto = CalendarEventDto(
            start = EventDateTimeDto(dateTime = "2026-01-02T10:00:00Z"),
            end = EventDateTimeDto(dateTime = "2026-01-02T11:00:00Z"),
        )

        assertNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", null))
    }

    @Test
    fun blankSummaryFallsBackToTheEventId() {
        val dto = CalendarEventDto(
            id = "event-5",
            summary = "  ",
            start = EventDateTimeDto(dateTime = "2026-01-02T10:00:00Z"),
            end = EventDateTimeDto(dateTime = "2026-01-02T11:00:00Z"),
        )

        val remote = requireNotNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", null))

        assertEquals("event-5", remote.event.summary)
    }

    @Test
    fun defaultRemindersAreNotPersisted() {
        val dto = CalendarEventDto(
            id = "event-6",
            summary = "Default reminder",
            start = EventDateTimeDto(dateTime = "2026-01-02T10:00:00Z"),
            end = EventDateTimeDto(dateTime = "2026-01-02T11:00:00Z"),
            reminders = EventRemindersDto(useDefault = true),
        )

        val remote = requireNotNull(dto.toRemoteCalendarEvent(ACCOUNT, "primary", null))

        assertNull(remote.event.reminderMinutes)
    }

    @Test
    fun unknownTimeZoneFallsBackToUtc() {
        val zone = resolveZone("Not/AZone")

        assertEquals(CalendarEndpoints.DEFAULT_TIME_ZONE, zone.id)
    }

    @Test
    fun blankCalendarIdOrDeletedIndicatorIsNotSelectable() {
        assertNull(CalendarListEntryDto(id = " ").toSelectedCalendar(ACCOUNT))
        assertNull(CalendarListEntryDto(id = "cal-1", deleted = true).toSelectedCalendar(ACCOUNT))
    }

    @Test
    fun calendarEntryFallsBackToItsIdAsSummary() {
        val selected = requireNotNull(CalendarListEntryDto(id = "cal-1").toSelectedCalendar(ACCOUNT))

        assertEquals("cal-1", selected.calendarId)
        assertEquals("cal-1", selected.summary)
    }

    private companion object {
        const val ACCOUNT = "account-1"
        const val ZONE = "America/Sao_Paulo"
    }
}
