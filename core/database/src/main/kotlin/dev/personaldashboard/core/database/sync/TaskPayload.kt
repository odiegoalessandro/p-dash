package dev.personaldashboard.core.database.sync

import dev.personaldashboard.core.model.Task
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The JSON persisted in an outbox operation's payload. Timestamps and dates are
 * ISO-8601 strings so the stored payload stays stable across processes.
 */
@Serializable
data class TaskPayload(
    val id: String,
    val accountId: String,
    val taskListId: String,
    val title: String,
    val status: String,
    val position: Long,
    val updatedAt: String,
    val notes: String? = null,
    val dueDate: String? = null,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
) {
    companion object {
        fun from(task: Task): TaskPayload = TaskPayload(
            id = task.id,
            accountId = task.accountId,
            taskListId = task.taskListId,
            title = task.title,
            status = task.status.name,
            position = task.position,
            updatedAt = task.updatedAt.toString(),
            notes = task.notes,
            dueDate = task.dueDate?.toString(),
            remoteId = task.remoteId,
            remoteVersion = task.remoteVersion,
            isDeleted = task.isDeleted,
        )
    }
}

object TaskPayloadCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(task: Task): String = json.encodeToString(TaskPayload.from(task))

    fun decode(payload: String): TaskPayload = json.decodeFromString(payload)
}
