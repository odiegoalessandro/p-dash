package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TaskListTest {
    private val updatedAt: Instant = Instant.parse("2026-01-02T03:04:05Z")

    @Test
    fun defaultsAreOfflineFirst() {
        val taskList = TaskList("list-1", "account-1", "Inbox", updatedAt)

        assertNull(taskList.remoteId)
        assertNull(taskList.remoteVersion)
        assertFalse(taskList.isDeleted)
        assertTrue(taskList.isNew)
    }

    @Test
    fun listWithRemoteIdIsNotNew() {
        val taskList = TaskList(
            id = "list-1",
            accountId = "account-1",
            title = "Inbox",
            updatedAt = updatedAt,
            remoteId = "remote-list-1",
            remoteVersion = "etag-7",
        )

        assertFalse(taskList.isNew)
        assertEquals("remote-list-1", taskList.remoteId)
        assertEquals("etag-7", taskList.remoteVersion)
    }

    @Test
    fun copyKeepsIdentityAndChangesTitle() {
        val taskList = TaskList("list-1", "account-1", "Inbox", updatedAt)

        val renamed = taskList.copy(title = "Errands")

        assertEquals(taskList.id, renamed.id)
        assertEquals("Errands", renamed.title)
    }
}
