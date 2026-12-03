package dev.personaldashboard.core.database.outbox

/**
 * The remote state a local mutation was based on.
 *
 * Persisting both values with the operation lets the engine detect a concurrent
 * remote change and perform a field-level three-way merge instead of blindly
 * overwriting the remote copy.
 */
data class RemoteBaseline(
    val payloadJson: String?,
    val remoteVersion: String?,
)
