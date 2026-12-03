package dev.personaldashboard.core.calendar

import java.time.Instant
import java.time.ZoneId

/**
 * What the user typed in the create/edit form before validation. Kept as strings
 * so invalid input can be reported back to the UI instead of throwing.
 */
data class CalendarEventDraft(
    val summary: String,
    val description: String?,
    val start: String,
    val end: String,
    val timeZone: String,
    val reminderMinutes: Int?,
)

/** A validated draft, ready to become a local event. */
data class ValidatedEventDraft(
    val summary: String,
    val description: String?,
    val startAt: Instant,
    val endAt: Instant,
    val timeZone: ZoneId,
    val reminderMinutes: Int?,
)

sealed interface CalendarEventDraftResult {
    data class Valid(val draft: ValidatedEventDraft) : CalendarEventDraftResult
    data class Invalid(val error: CalendarEventValidationError) : CalendarEventDraftResult
}

enum class CalendarEventValidationError {
    SUMMARY_REQUIRED,
    INVALID_DATE,
    INVALID_RANGE,
    INVALID_REMINDER,
    INVALID_TIME_ZONE,
}

/** Pure validation so the ViewModel and the repository agree on the same rules. */
internal object CalendarEventDraftValidator {
    fun validate(draft: CalendarEventDraft): CalendarEventDraftResult = run {
        val summary = draft.summary.trim()
        if (summary.isEmpty()) {
            return@run invalid(CalendarEventValidationError.SUMMARY_REQUIRED)
        }
        val zone = runCatching { ZoneId.of(draft.timeZone.trim()) }.getOrNull()
            ?: return@run invalid(CalendarEventValidationError.INVALID_TIME_ZONE)
        val startAt = parse(draft.start)
            ?: return@run invalid(CalendarEventValidationError.INVALID_DATE)
        val endAt = parse(draft.end)
            ?: return@run invalid(CalendarEventValidationError.INVALID_DATE)
        if (!endAt.isAfter(startAt)) {
            return@run invalid(CalendarEventValidationError.INVALID_RANGE)
        }
        val reminder = draft.reminderMinutes
        if (reminder != null && reminder < 0) {
            return@run invalid(CalendarEventValidationError.INVALID_REMINDER)
        }

        CalendarEventDraftResult.Valid(
            ValidatedEventDraft(
                summary = summary,
                description = draft.description?.trim()?.takeIf { it.isNotEmpty() },
                startAt = startAt,
                endAt = endAt,
                timeZone = zone,
                reminderMinutes = reminder,
            ),
        )
    }

    private fun invalid(error: CalendarEventValidationError): CalendarEventDraftResult =
        CalendarEventDraftResult.Invalid(error)

    private fun parse(raw: String): Instant? {
        val value = raw.trim()
        return if (value.isEmpty()) {
            null
        } else {
            runCatching { Instant.parse(value) }.getOrNull()
        }
    }
}
