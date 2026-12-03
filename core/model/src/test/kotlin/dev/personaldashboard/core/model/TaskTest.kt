package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TaskTest {
    private val updatedAt: Instant = Instant.parse("2026-01-02T03:04:05Z")

    @Test
    fun defaultsAreOfflineFirst() {
        val task = Task("task-1", "account-1", "list-1", "Buy milk", updatedAt)

        assertNull(task.notes)
        assertNull(task.dueDate)
        assertNull(task.remoteId)
        assertNull(task.remoteVersion)
        assertEquals(TaskStatus.NEEDS_ACTION, task.status)
        assertEquals(0L, task.position)
        assertFalse(task.isDeleted)
        assertTrue(task.isNew)
        assertFalse(task.isCompleted)
    }

    @Test
    fun completedStatusIsReflected() {
        val task = Task(
            id = "task-1",
            accountId = "account-1",
            taskListId = "list-1",
            title = "Buy milk",
            updatedAt = updatedAt,
            status = TaskStatus.COMPLETED,
        )

        assertTrue(task.isCompleted)
    }

    @Test
    fun dueDateIsADateWithoutTime() {
        val dueDate = LocalDate.of(2026, 2, 10)
        val task = Task(
            id = "task-1",
            accountId = "account-1",
            taskListId = "list-1",
            title = "Buy milk",
            updatedAt = updatedAt,
            dueDate = dueDate,
        )

        assertEquals(dueDate, task.dueDate)
    }

    @Test
    fun syncedTaskIsNotNew() {
        val task = Task(
            id = "task-1",
            accountId = "account-1",
            taskListId = "list-1",
            title = "Buy milk",
            updatedAt = updatedAt,
            remoteId = "remote-task-1",
            remoteVersion = "etag-3",
        )

        assertFalse(task.isNew)
        assertEquals("remote-task-1", task.remoteId)
        assertEquals("etag-3", task.remoteVersion)
    }

    @Test
    fun copyKeepsIdentityAndChangesFields() {
        val task = Task("task-1", "account-1", "list-1", "Buy milk", updatedAt)

        val edited = task.copy(title = "Buy oat milk", notes = "Unsweetened", position = 3)

        assertEquals(task.id, edited.id)
        assertEquals("Buy oat milk", edited.title)
        assertEquals("Unsweetened", edited.notes)
        assertEquals(3L, edited.position)
    }
}
