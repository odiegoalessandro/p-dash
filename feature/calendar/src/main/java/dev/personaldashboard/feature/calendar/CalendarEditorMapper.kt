package dev.personaldashboard.feature.calendar

import dev.personaldashboard.core.calendar.CalendarEventDraft
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Outcome of turning the typed form into a draft the repository accepts. */
sealed interface CalendarEditorResult {
    data class Valid(val draft: CalendarEventDraft) : CalendarEditorResult
    data class Invalid(val error: CalendarEditorError) : CalendarEditorResult
}

/**
 * Form ⇄ draft conversion for the create/edit dialog. Pure so the view model can
 * stay a thin state boundary and the validation rules remain unit-testable.
 */
object CalendarEditorMapper {
    private val EDITOR_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    /** Default one-hour slot starting at the next full hour. */
    fun defaultWindow(clock: Clock, zone: ZoneId): Pair<String, String> {
        val start = LocalDateTime.now(clock.withZone(zone))
            .plusHours(1)
            .withMinute(0)
            .withSecond(0)
            .withNano(0)
        val end = start.plusHours(1)
        return EDITOR_FORMATTER.format(start) to EDITOR_FORMATTER.format(end)
    }

    fun format(instant: Instant, zone: ZoneId): String =
        instant.atZone(zone).format(EDITOR_FORMATTER)

    /** Wall-clock text as edited by the date and time pickers. */
    fun parseDateTime(text: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(text.trim(), EDITOR_FORMATTER) }.getOrNull()

    fun formatDateTime(dateTime: LocalDateTime): String = EDITOR_FORMATTER.format(dateTime)

    fun draftOf(current: CalendarEditorState): CalendarEditorResult {
        val editorZone = runCatching { ZoneId.of(current.timeZone.trim()) }.getOrNull()
        val start = editorZone?.let { parseLocal(current.start, it) }
        val end = editorZone?.let { parseLocal(current.end, it) }
        val reminderText = current.reminderMinutes.trim()
        val reminder = reminderText.toIntOrNull()
        val reminderInvalid = reminderText.isNotEmpty() && (reminder == null || reminder < 0)

        return when {
            current.summary.isBlank() -> invalid(CalendarEditorError.SUMMARY_REQUIRED)
            editorZone == null -> invalid(CalendarEditorError.INVALID_TIME_ZONE)
            start == null || end == null -> invalid(CalendarEditorError.INVALID_DATE)
            !end.isAfter(start) -> invalid(CalendarEditorError.INVALID_RANGE)
            reminderInvalid -> invalid(CalendarEditorError.INVALID_REMINDER)
            else -> CalendarEditorResult.Valid(
                CalendarEventDraft(
                    summary = current.summary.trim(),
                    description = current.description.trim().takeIf { it.isNotEmpty() },
                    start = start.toString(),
                    end = end.toString(),
                    timeZone = editorZone.id,
                    reminderMinutes = reminder,
                ),
            )
        }
    }

    private fun invalid(error: CalendarEditorError): CalendarEditorResult =
        CalendarEditorResult.Invalid(error)

    private fun parseLocal(text: String, zone: ZoneId): Instant? =
        parseDateTime(text)?.atZone(zone)?.toInstant()
}
