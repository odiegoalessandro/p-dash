package dev.personaldashboard.core.tasks.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The JSON shape of a task-list outbox payload. It mirrors
 * [dev.personaldashboard.core.database.sync.TaskPayload] so the field-level
 * merger can compare the local and remote copies by name; the remote adapter
 * builds the same shape for `fetch`.
 */
@Serializable
internal data class TaskListPayload(
    val id: String,
    val accountId: String,
    val title: String,
    val updatedAt: String,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
)

internal object TaskListPayloadCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(payload: TaskListPayload): String = json.encodeToString(payload)

    fun decode(payload: String): TaskListPayload = json.decodeFromString(payload)
}
