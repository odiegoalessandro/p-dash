package dev.personaldashboard.core.model

import java.time.Instant

/**
 * A Google Tasks list mirror. [id] is generated locally; [remoteId] is only set
 * once the create operation has been acknowledged by the remote API.
 */
data class TaskList(
    val id: String,
    val accountId: String,
    val title: String,
    val updatedAt: Instant,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
) {
    val isNew: Boolean get() = remoteId == null
}
