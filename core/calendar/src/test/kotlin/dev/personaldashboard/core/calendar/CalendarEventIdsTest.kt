package dev.personaldashboard.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventIdsTest {
    @Test
    fun newIdsAreValidBase32Hex() {
        val id = CalendarEventIds.newEventId()

        assertEquals(32, id.length)
        assertTrue(id.all { it in '0'..'9' || it in 'a'..'v' })
    }

    @Test
    fun normalizeStripsHyphensAndLowercases() {
        assertEquals("abc12345", CalendarEventIds.normalize("ABC-12345"))
    }

    @Test
    fun normalizeRejectsTooShortValues() {
        assertNull(CalendarEventIds.normalize("abc"))
    }

    @Test
    fun normalizeRejectsCharactersOutsideTheAlphabet() {
        assertNull(CalendarEventIds.normalize("abcwxyz12"))
    }

    @Test
    fun normalizeHandlesBlankAndNull() {
        assertNull(CalendarEventIds.normalize(null))
        assertNull(CalendarEventIds.normalize("   "))
    }
}
