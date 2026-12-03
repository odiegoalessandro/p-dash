package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.model.CalendarEvent
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The slice of days the section renders, anchored at [from]. */
data class CalendarWindow(
    val from: LocalDate,
    val dayCount: Int,
    val zone: ZoneId,
    val locale: Locale,
)

/**
 * Pure projection of persisted events onto the visible day window. Kept out of the
 * view model so grouping, ordering, labels and sync badges are unit-testable.
 */
object CalendarWindowMapper {
    fun build(
        events: List<CalendarEvent>,
        calendarLabels: Map<String, String>,
        statuses: Map<String, CalendarSyncStatus>,
        window: CalendarWindow,
    ): List<CalendarDay> {
        val until = window.from.plusDays(window.dayCount.toLong())
        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", window.locale)
        val byDate = events
            .groupBy { it.startAt.atZone(window.zone).toLocalDate() }
            .filterKeys { !it.isBefore(window.from) && it.isBefore(until) }

        return (0 until window.dayCount).map { offset ->
            val date = window.from.plusDays(offset.toLong())
            val items = byDate[date].orEmpty()
                .sortedBy { it.startAt }
                .map { event -> item(event, calendarLabels, statuses, window.zone, timeFormatter) }
            CalendarDay(date = date, events = items)
        }
    }

    private fun item(
        event: CalendarEvent,
        calendarLabels: Map<String, String>,
        statuses: Map<String, CalendarSyncStatus>,
        zone: ZoneId,
        formatter: DateTimeFormatter,
    ): CalendarEventItem {
        val start = event.startAt.atZone(zone).format(formatter)
        val end = event.endAt.atZone(zone).format(formatter)
        return CalendarEventItem(
            event = event,
            timeLabel = "$start – $end",
            calendarLabel = calendarLabels[event.calendarId] ?: event.calendarId,
            syncStatus = statuses[event.id],
        )
    }
}
