package dev.personaldashboard.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class CalendarEventDraftTest {
    @Test
    fun validDraftsAreTrimmedAndReadyForStorage() {
        val result = CalendarEventDraftValidator.validate(
            BASE.copy(summary = "  Planning  ", description = "  Agenda  "),
        )

        val valid = result as CalendarEventDraftResult.Valid
        assertEquals("Planning", valid.draft.summary)
        assertEquals("Agenda", valid.draft.description)
        assertEquals(Instant.parse(START), valid.draft.startAt)
        assertEquals(Instant.parse(END), valid.draft.endAt)
        assertEquals(ZoneId.of("UTC"), valid.draft.timeZone)
        assertEquals(10, valid.draft.reminderMinutes)
    }

    @Test
    fun blankSummaryIsRejected() {
        assertEquals(
            CalendarEventValidationError.SUMMARY_REQUIRED,
            error(BASE.copy(summary = "   ")),
        )
    }

    @Test
    fun unknownTimeZonesAreRejected() {
        assertEquals(
            CalendarEventValidationError.INVALID_TIME_ZONE,
            error(BASE.copy(timeZone = "Not/AZone")),
        )
    }

    @Test
    fun unparseableDatesAreRejected() {
        assertEquals(CalendarEventValidationError.INVALID_DATE, error(BASE.copy(start = "tomorrow")))
        assertEquals(CalendarEventValidationError.INVALID_DATE, error(BASE.copy(end = " ")))
    }

    @Test
    fun theEndMustComeAfterTheStart() {
        assertEquals(
            CalendarEventValidationError.INVALID_RANGE,
            error(BASE.copy(end = START)),
        )
    }

    @Test
    fun negativeRemindersAreRejected() {
        assertEquals(
            CalendarEventValidationError.INVALID_REMINDER,
            error(BASE.copy(reminderMinutes = -1)),
        )
    }

    @Test
    fun blankDescriptionsBecomeNull() {
        val valid = CalendarEventDraftValidator.validate(
            BASE.copy(description = "   ", reminderMinutes = null),
        ) as CalendarEventDraftResult.Valid

        assertNull(valid.draft.description)
        assertNull(valid.draft.reminderMinutes)
        assertTrue(valid.draft.summary.isNotBlank())
    }

    private fun error(draft: CalendarEventDraft): CalendarEventValidationError =
        (CalendarEventDraftValidator.validate(draft) as CalendarEventDraftResult.Invalid).error

    private companion object {
        const val START = "2026-01-03T10:00:00Z"
        const val END = "2026-01-03T11:00:00Z"

        val BASE = CalendarEventDraft(
            summary = "Planning",
            description = "Agenda",
            start = START,
            end = END,
            timeZone = "UTC",
            reminderMinutes = 10,
        )
    }
}
