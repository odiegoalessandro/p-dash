package dev.personaldashboard.core.tasks.api

import dev.personaldashboard.core.database.sync.TaskPayload
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.tasks.TasksEndpoints
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** A task list as returned by the remote, before it is mirrored locally. */
internal data class RemoteTaskList(
    val remoteId: String,
    val title: String,
    val updatedAt: Instant,
    val remoteVersion: String?,
)

/** A task as returned by the remote, before it is mirrored locally. */
internal data class RemoteTask(
    val remoteId: String,
    val title: String,
    val notes: String?,
    val dueDate: LocalDate?,
    val status: TaskStatus,
    val deleted: Boolean,
    val hidden: Boolean,
    val updatedAt: Instant,
    val remoteVersion: String?,
) {
    /**
     * Loose equality used only to reconcile an ambiguous create. Google returns
     * dates without a time, so the comparison is on the date alone, and absent
     * notes match an empty string (the API normalises both).
     */
    fun matches(payload: TaskPayload): Boolean =
        title == payload.title &&
            notes.orEmpty() == payload.notes.orEmpty() &&
            dueDate == payload.dueDate?.toLocalDateOrNull()
}

internal fun TaskListDto.toRemoteTaskList(fallbackUpdatedAt: Instant): RemoteTaskList? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    return RemoteTaskList(
        remoteId = id,
        title = title?.takeIf { it.isNotBlank() } ?: id,
        updatedAt = updated?.toInstantOrNull() ?: fallbackUpdatedAt,
        remoteVersion = versionOf(etag, updated),
    )
}

internal fun TaskDto.toRemoteTask(fallbackUpdatedAt: Instant): RemoteTask? {
    val id = id?.takeIf { it.isNotBlank() } ?: return null
    return RemoteTask(
        remoteId = id,
        title = title.orEmpty(),
        notes = notes?.takeIf { it.isNotEmpty() },
        dueDate = due.toLocalDateOrNull(),
        status = parseTaskStatus(status),
        deleted = deleted == true,
        hidden = hidden == true,
        updatedAt = updated.toInstantOrNull() ?: fallbackUpdatedAt,
        remoteVersion = versionOf(etag, updated),
    )
}

/**
 * `due` is RFC3339 with a mandatory date and a discarded time. Only the date
 * part is read, so a device in another timezone never shifts the stored day.
 */
internal fun String?.toLocalDateOrNull(): LocalDate? {
    val raw = this?.takeIf { it.isNotBlank() } ?: return null
    return try {
        LocalDate.parse(raw.take(TasksEndpoints.ISO_DATE_LENGTH))
    } catch (error: DateTimeParseException) {
        null
    }
}

/** Formats a date-only value as the RFC3339 midnight UTC the API expects. */
internal fun LocalDate.toGoogleDue(): String = toString() + TasksEndpoints.DUE_TIME_SUFFIX

internal fun parseTaskStatus(raw: String?): TaskStatus =
    if (raw == TasksEndpoints.STATUS_COMPLETED) TaskStatus.COMPLETED else TaskStatus.NEEDS_ACTION

internal fun TaskStatus.toGoogleStatus(): String =
    if (this == TaskStatus.COMPLETED) TasksEndpoints.STATUS_COMPLETED else TasksEndpoints.STATUS_NEEDS_ACTION

/** Builds the write body from the outbox payload, never inventing a time of day. */
internal fun TaskPayload.toWriteBody(): TaskWriteBody = TaskWriteBody(
    title = title,
    status = parseTaskStatus(status).toGoogleStatus(),
    notes = notes,
    due = dueDate?.toLocalDateOrNull()?.toGoogleDue(),
)

private fun versionOf(etag: String?, updated: String?): String? =
    etag?.takeIf { it.isNotBlank() } ?: updated?.takeIf { it.isNotBlank() }

internal fun String?.toInstantOrNull(): Instant? =
    this?.let { runCatching { Instant.parse(it) }.getOrNull() }
