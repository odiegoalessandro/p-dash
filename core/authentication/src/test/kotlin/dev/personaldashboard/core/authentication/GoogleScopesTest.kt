package dev.personaldashboard.core.authentication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleScopesTest {

    @Test
    fun identityCombinesOpenIdAndEmail() {
        assertEquals(setOf(GoogleScopes.OPEN_ID, GoogleScopes.EMAIL), GoogleScopes.IDENTITY)
    }

    @Test
    fun tasksUsesTheSingleReadWriteScope() {
        assertEquals(setOf("https://www.googleapis.com/auth/tasks"), GoogleScopes.TASKS)
    }

    @Test
    fun calendarRequiresCalendarListAndEvents() {
        assertTrue(GoogleScopes.CALENDAR.contains("https://www.googleapis.com/auth/calendar.calendarlist.readonly"))
        assertTrue(GoogleScopes.CALENDAR.contains("https://www.googleapis.com/auth/calendar.events"))
        assertEquals(2, GoogleScopes.CALENDAR.size)
    }
}
