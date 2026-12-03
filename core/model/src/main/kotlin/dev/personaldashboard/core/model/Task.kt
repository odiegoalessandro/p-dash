package dev.personaldashboard.core.model

import java.time.Instant
import java.time.LocalDate

/**
 * A task mirror. Google Tasks has no time-of-day due dates, so [dueDate] is a
 * local date. [isDeleted] is a tombstone: an unsynced delete must outlive the
 * row's data until the remote delete is acknowledged.
 */
data class Task(
    val id: String,
    val accountId: String,
    val taskListId: String,
    val title: String,
    val updatedAt: Instant,
    val notes: String? = null,
    val dueDate: LocalDate? = null,
    val status: TaskStatus = TaskStatus.NEEDS_ACTION,
    val position: Long = 0,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
) {
    val isCompleted: Boolean get() = status == TaskStatus.COMPLETED

    val isNew: Boolean get() = remoteId == null
}
