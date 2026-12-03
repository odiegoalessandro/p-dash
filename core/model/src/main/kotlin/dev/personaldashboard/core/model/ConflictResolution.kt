package dev.personaldashboard.core.model

/** The user's explicit choice when a synchronization conflict is resolved. */
enum class ConflictResolution {
    /** Keep the local version and send it to the remote on the next run. */
    LOCAL,

    /** Accept the remote version and drop the pending local mutation. */
    REMOTE,
}
