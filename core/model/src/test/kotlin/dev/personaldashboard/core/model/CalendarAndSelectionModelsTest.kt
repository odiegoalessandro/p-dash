package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CalendarAndSelectionModelsTest {
    private val startAt: Instant = Instant.parse("2026-03-02T13:00:00Z")
    private val endAt: Instant = Instant.parse("2026-03-02T14:00:00Z")
    private val updatedAt: Instant = Instant.parse("2026-03-01T11:45:00Z")

    @Test
    fun eventDefaultsToLocalAndUnsynced() {
        val event = CalendarEvent(
            id = "event-1",
            accountId = "account-1",
            calendarId = "primary",
            summary = "Consulta",
            startAt = startAt,
            endAt = endAt,
            timeZone = "America/Sao_Paulo",
            updatedAt = updatedAt,
        )

        assertNull(event.description)
        assertNull(event.reminderMinutes)
        assertNull(event.remoteId)
        assertNull(event.remoteVersion)
        assertFalse(event.isDeleted)
        assertEquals(event, event.copy())
        assertEquals(event.hashCode(), event.copy().hashCode())
        assertNotEquals(event, event.copy(summary = "Consulta médica"))
    }

    @Test
    fun eventTracksRemoteIdentityAfterPush() {
        val event = CalendarEvent(
            id = "event-1",
            accountId = "account-1",
            calendarId = "primary",
            summary = "Consulta",
            startAt = startAt,
            endAt = endAt,
            timeZone = "America/Sao_Paulo",
            description = "Levar exames",
            reminderMinutes = 30,
            updatedAt = updatedAt,
            remoteId = "evt01",
            remoteVersion = "etag-2",
        )

        assertEquals("Levar exames", event.description)
        assertEquals(30, event.reminderMinutes)
        assertEquals("evt01", event.remoteId)
        assertEquals("etag-2", event.remoteVersion)
        assertTrue(event.toString().contains("event-1"))
    }

    @Test
    fun selectedTaskListIsScopedToTheAccount() {
        val selection = SelectedTaskList(accountId = "account-1", taskListId = "list-1", title = "Pessoal")

        assertEquals("account-1", selection.accountId)
        assertEquals("list-1", selection.taskListId)
        assertEquals("Pessoal", selection.title)
        assertEquals(selection, selection.copy())
        assertEquals(selection.hashCode(), selection.copy().hashCode())
        assertNotEquals(selection, selection.copy(accountId = "account-2"))
    }

    @Test
    fun selectedCalendarIsScopedToTheAccount() {
        val selection = SelectedCalendar(accountId = "account-1", calendarId = "primary", summary = "Agenda")

        assertEquals("account-1", selection.accountId)
        assertEquals("primary", selection.calendarId)
        assertEquals("Agenda", selection.summary)
        assertEquals(selection, selection.copy())
        assertNotEquals(selection, selection.copy(summary = "Trabalho"))
        assertTrue(selection.toString().contains("primary"))
    }
}
