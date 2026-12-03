package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.synchronization.conflict.ConflictDraft
import dev.personaldashboard.core.synchronization.failure.SyncFailure
import dev.personaldashboard.core.synchronization.remote.RemoteEntity

/** The result of executing one outbox operation against the remote. */
internal sealed interface Outcome {
    /**
     * [mergedPayloadJson] is set when the remote call sent a three-way merge of
     * the local and remote payloads; the engine then writes that merged content
     * to the local mirror instead of only recording the remote identity.
     */
    data class Success(
        val remote: RemoteEntity?,
        val mergedPayloadJson: String? = null,
    ) : Outcome

    data class Retry(val failure: SyncFailure) : Outcome

    data class Permanent(val failure: SyncFailure) : Outcome

    /**
     * The operation stopped on a data conflict. [draft] is set when both versions
     * must be preserved and [SyncConflictService][dev.personaldashboard.core.synchronization.conflict.SyncConflictService]
     * should record them; it is null for conflicts that only need the outbox row
     * marked (for example an unreconcilable ambiguous create).
     */
    data class Conflict(val failure: SyncFailure, val draft: ConflictDraft? = null) : Outcome
}
