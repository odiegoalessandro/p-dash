package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.model.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class CalendarWindowMapperTest {
    @Test
    fun buildReturnsEveryDayEvenWhenEmpty() {
        val days = CalendarWindowMapper.build(
            events = listOf(event(id = "day-1", startAt = "2026-01-02T10:00:00Z")),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(dayCount = 3),
        )

        assertEquals(3, days.size)
        assertEquals(LocalDate.of(2026, 1, 2), days[0].date)
        assertEquals(listOf("day-1"), days[0].events.map { it.event.id })
        assertTrue(days[1].events.isEmpty())
        assertTrue(days[2].events.isEmpty())
    }

    @Test
    fun eventsAreSortedByStartWithinTheirDay() {
        val days = CalendarWindowMapper.build(
            events = listOf(
                event(id = "later", startAt = "2026-01-02T15:00:00Z"),
                event(id = "sooner", startAt = "2026-01-02T09:00:00Z"),
            ),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(),
        )

        assertEquals(listOf("sooner", "later"), days.single().events.map { it.event.id })
    }

    @Test
    fun eventsOutsideTheWindowAreDropped() {
        val days = CalendarWindowMapper.build(
            events = listOf(
                event(id = "before", startAt = "2026-01-01T09:00:00Z"),
                event(id = "after", startAt = "2026-01-05T09:00:00Z"),
            ),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(dayCount = 2),
        )

        assertTrue(days.all { it.events.isEmpty() })
    }

    @Test
    fun timeLabelsAndCalendarLabelsAreProjected() {
        val days = CalendarWindowMapper.build(
            events = listOf(event(id = "evt-1", calendarId = "work")),
            calendarLabels = mapOf("work" to "Trabalho"),
            statuses = emptyMap(),
            window = window(),
        )

        val item = days.single().events.single()
        assertEquals("10:00 – 11:00", item.timeLabel)
        assertEquals("Trabalho", item.calendarLabel)
    }

    @Test
    fun unknownCalendarsFallBackToTheirId() {
        val days = CalendarWindowMapper.build(
            events = listOf(event(id = "evt-1", calendarId = "primary")),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(),
        )

        assertEquals("primary", days.single().events.single().calendarLabel)
    }

    @Test
    fun syncStatusesAreAttachedPerLocalEventId() {
        val days = CalendarWindowMapper.build(
            events = listOf(event(id = "evt-1"), event(id = "evt-2", startAt = "2026-01-02T12:00:00Z")),
            calendarLabels = emptyMap(),
            statuses = mapOf("evt-1" to CalendarSyncStatus.CONFLICT),
            window = window(),
        )

        val items = days.single().events
        assertEquals(CalendarSyncStatus.CONFLICT, items[0].syncStatus)
        assertNull(items[1].syncStatus)
    }

    @Test
    fun theZoneDecidesWhichLocalDayAnEventBelongsTo() {
        val days = CalendarWindowMapper.build(
            events = listOf(event(id = "evt-1", startAt = "2026-01-02T02:00:00Z", endAt = "2026-01-02T03:00:00Z")),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(zone = ZoneId.of("America/Sao_Paulo")),
        )

        assertTrue(days.single().events.isEmpty())

        val shifted = CalendarWindowMapper.build(
            events = listOf(event(id = "evt-1", startAt = "2026-01-02T02:00:00Z", endAt = "2026-01-02T03:00:00Z")),
            calendarLabels = emptyMap(),
            statuses = emptyMap(),
            window = window(from = LocalDate.of(2026, 1, 1), zone = ZoneId.of("America/Sao_Paulo")),
        )

        assertEquals(listOf("evt-1"), shifted.single().events.map { it.event.id })
        assertEquals("23:00 – 00:00", shifted.single().events.single().timeLabel)
    }

    private fun window(
        from: LocalDate = FROM,
        dayCount: Int = 1,
        zone: ZoneId = ZoneOffset.UTC,
    ): CalendarWindow = CalendarWindow(from = from, dayCount = dayCount, zone = zone, locale = Locale.US)

    private fun event(
        id: String = "evt-1",
        calendarId: String = "primary",
        startAt: String = "2026-01-02T10:00:00Z",
        endAt: String = "2026-01-02T11:00:00Z",
    ): CalendarEvent = CalendarEvent(
        id = id,
        accountId = "account-1",
        calendarId = calendarId,
        summary = "Standup",
        startAt = Instant.parse(startAt),
        endAt = Instant.parse(endAt),
        timeZone = "UTC",
        updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    private companion object {
        val FROM: LocalDate = LocalDate.of(2026, 1, 2)
    }
}
