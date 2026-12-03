package dev.personaldashboard.core.database.sync

import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.taskEntity
import dev.personaldashboard.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TaskPayloadCodecTest {
    @Test
    fun encodeAndDecodeRoundTrip() {
        val task = taskEntity().toDomain().copy(
            notes = "Unsweetened",
            dueDate = LocalDate.of(2026, 2, 10),
            position = 4,
            remoteId = "remote-task-1",
            remoteVersion = "v7",
        )

        val decoded = TaskPayloadCodec.decode(TaskPayloadCodec.encode(task))

        assertEquals(task.id, decoded.id)
        assertEquals(task.accountId, decoded.accountId)
        assertEquals(task.taskListId, decoded.taskListId)
        assertEquals(task.title, decoded.title)
        assertEquals(TaskStatus.NEEDS_ACTION.name, decoded.status)
        assertEquals(4L, decoded.position)
        assertEquals(task.updatedAt.toString(), decoded.updatedAt)
        assertEquals("Unsweetened", decoded.notes)
        assertEquals("2026-02-10", decoded.dueDate)
        assertEquals("remote-task-1", decoded.remoteId)
        assertEquals("v7", decoded.remoteVersion)
        assertEquals(false, decoded.isDeleted)
    }

    @Test
    fun decodeIgnoresUnknownFields() {
        val payload = TaskPayloadCodec.decode(
            """
            {"id":"task-9","accountId":"account-1","taskListId":"list-1","title":"Renew",
            "status":"COMPLETED","position":2,"updatedAt":"2026-01-02T03:04:05Z",
            "addedByAFutureVersion":true}
            """.trimIndent(),
        )

        assertEquals("task-9", payload.id)
        assertEquals(TaskStatus.COMPLETED.name, payload.status)
    }
}
