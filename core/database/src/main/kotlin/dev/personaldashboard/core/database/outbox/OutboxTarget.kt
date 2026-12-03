package dev.personaldashboard.core.database.outbox

import dev.personaldashboard.core.model.SyncEntityType

/** Identifies the local entity an outbox operation is about, always within one account. */
data class OutboxTarget(
    val accountId: String,
    val entityType: SyncEntityType,
    val entityLocalId: String,
)
