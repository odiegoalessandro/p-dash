package dev.personaldashboard.core.tasks.api

import dev.personaldashboard.core.database.sync.TaskPayload
import dev.personaldashboard.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TasksDtoMappersTest {
    @Test
    fun taskListDtoMapsIdentityTitleAndVersion() {
        val mapped = TaskListDto(
            id = "list-1",
            title = "Trabalho",
            updated = "2026-12-02T12:00:00Z",
            etag = "etag-1",
        ).toRemoteTaskList(FALLBACK)

        requireNotNull(mapped)
        assertEquals("list-1", mapped.remoteId)
        assertEquals("Trabalho", mapped.title)
        assertEquals(Instant.parse("2026-12-02T12:00:00Z"), mapped.updatedAt)
        assertEquals("etag-1", mapped.remoteVersion)
    }

    @Test
    fun taskListDtoFallsBackToTheIdAsTheTitleAndToTheGivenClock() {
        val mapped = TaskListDto(id = "list-1", title = " ", updated = null, etag = null)
            .toRemoteTaskList(FALLBACK)

        requireNotNull(mapped)
        assertEquals("list-1", mapped.title)
        assertEquals(FALLBACK, mapped.updatedAt)
        assertNull(mapped.remoteVersion)
    }

    @Test
    fun taskListWithoutAnIdIsDropped() {
        assertNull(TaskListDto(id = null).toRemoteTaskList(FALLBACK))
        assertNull(TaskListDto(id = "").toRemoteTaskList(FALLBACK))
    }

    @Test
    fun taskDtoMapsEveryReadableField() {
        val mapped = TaskDto(
            id = "task-1",
            etag = "etag-1",
            title = "Comprar pão",
            notes = "Padaria",
            status = "completed",
            due = "2026-12-03T00:00:00.000Z",
            updated = "2026-12-02T12:00:00Z",
            deleted = true,
            hidden = true,
        ).toRemoteTask(FALLBACK)

        requireNotNull(mapped)
        assertEquals("task-1", mapped.remoteId)
        assertEquals("Comprar pão", mapped.title)
        assertEquals("Padaria", mapped.notes)
        assertEquals(LocalDate.parse("2026-12-03"), mapped.dueDate)
        assertEquals(TaskStatus.COMPLETED, mapped.status)
        assertTrue(mapped.deleted)
        assertTrue(mapped.hidden)
        assertEquals(Instant.parse("2026-12-02T12:00:00Z"), mapped.updatedAt)
        assertEquals("etag-1", mapped.remoteVersion)
    }

    @Test
    fun taskDtoDefaultsToNeedsActionAndDropsBlankNotes() {
        val mapped = TaskDto(id = "task-1", notes = "", status = "whatever", updated = null)
            .toRemoteTask(FALLBACK)

        requireNotNull(mapped)
        assertNull(mapped.notes)
        assertEquals(TaskStatus.NEEDS_ACTION, mapped.status)
        assertFalse(mapped.deleted)
        assertFalse(mapped.hidden)
        assertEquals(FALLBACK, mapped.updatedAt)
        assertNull(mapped.remoteVersion)
    }

    @Test
    fun taskWithoutAnIdIsDropped() {
        assertNull(TaskDto(id = null).toRemoteTask(FALLBACK))
    }

    @Test
    fun dueParsingKeepsOnlyTheDatePart() {
        assertEquals(LocalDate.parse("2026-12-03"), "2026-12-03T00:00:00.000Z".toLocalDateOrNull())
        assertEquals(LocalDate.parse("2026-12-03"), "2026-12-03".toLocalDateOrNull())
        assertNull("".toLocalDateOrNull())
        assertNull(null.toLocalDateOrNull())
        assertNull("not-a-date".toLocalDateOrNull())
    }

    @Test
    fun aDateIsWrittenAtMidnightUtc() {
        assertEquals("2026-12-03T00:00:00.000Z", LocalDate.parse("2026-12-03").toGoogleDue())
    }

    @Test
    fun statusRoundTripsThroughTheGoogleVocabulary() {
        assertEquals(TaskStatus.COMPLETED, parseTaskStatus("completed"))
        assertEquals(TaskStatus.NEEDS_ACTION, parseTaskStatus("needsAction"))
        assertEquals(TaskStatus.NEEDS_ACTION, parseTaskStatus(null))
        assertEquals("completed", TaskStatus.COMPLETED.toGoogleStatus())
        assertEquals("needsAction", TaskStatus.NEEDS_ACTION.toGoogleStatus())
    }

    @Test
    fun writeBodyUsesTheStoredPayloadWithoutInventingATimeOfDay() {
        val payload = payload(title = "Pagar contas", notes = "Boleto", dueDate = "2026-12-10")

        val body = payload.toWriteBody()

        assertEquals("Pagar contas", body.title)
        assertEquals("needsAction", body.status)
        assertEquals("Boleto", body.notes)
        assertEquals("2026-12-10T00:00:00.000Z", body.due)
    }

    @Test
    fun writeBodyOmitsAbsentOptionalFields() {
        val body = payload(title = "Só título").toWriteBody()

        assertNull(body.notes)
        assertNull(body.due)
    }

    @Test
    fun matchesComparesTitleNotesAndDateLoosely() {
        val payload = payload(title = "Comprar pão", notes = "Padaria", dueDate = "2026-12-03")
        val remote = RemoteTask(
            remoteId = "task-1",
            title = "Comprar pão",
            notes = "Padaria",
            dueDate = LocalDate.parse("2026-12-03"),
            status = TaskStatus.NEEDS_ACTION,
            deleted = false,
            hidden = false,
            updatedAt = FALLBACK,
            remoteVersion = null,
        )

        assertTrue(remote.matches(payload))
        assertFalse(remote.copy(title = "Outro").matches(payload))
        assertFalse(remote.copy(dueDate = LocalDate.parse("2026-12-04")).matches(payload))
    }

    @Test
    fun matchesTreatsEmptyAndMissingNotesAsEqual() {
        val payload = payload(title = "Sem notas", notes = null)
        val remote = RemoteTask(
            remoteId = "task-1",
            title = "Sem notas",
            notes = "",
            dueDate = null,
            status = TaskStatus.NEEDS_ACTION,
            deleted = false,
            hidden = false,
            updatedAt = FALLBACK,
            remoteVersion = null,
        )

        assertTrue(remote.matches(payload))
    }

    private fun payload(
        title: String,
        notes: String? = null,
        dueDate: String? = null,
    ): TaskPayload = TaskPayload(
        id = "task-1",
        accountId = "account-1",
        taskListId = "list-1",
        title = title,
        status = "needsAction",
        position = 0,
        updatedAt = FALLBACK.toString(),
        notes = notes,
        dueDate = dueDate,
    )

    private companion object {
        val FALLBACK: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}
