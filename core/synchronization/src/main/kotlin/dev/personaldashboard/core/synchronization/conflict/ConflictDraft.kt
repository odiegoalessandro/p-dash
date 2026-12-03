package dev.personaldashboard.core.synchronization.conflict

import dev.personaldashboard.core.model.SyncConflictKind

/** Both sides of a conflict, ready to be persisted verbatim. */
internal data class ConflictDraft(
    val kind: SyncConflictKind,
    val localPayloadJson: String,
    val remotePayloadJson: String?,
    val basePayloadJson: String?,
    val remoteVersion: String?,
    val conflictingFields: List<String> = emptyList(),
)
