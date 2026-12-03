package dev.personaldashboard.core.synchronization.remote

import dev.personaldashboard.core.model.SyncEntityType

/** Remote identity of an entity after a successful mutation. */
data class RemoteEntity(val remoteId: String, val remoteVersion: String? = null)

/**
 * The remote's current copy of an entity. [payloadJson] uses the same shape the
 * processor sends, so the engine can compare it field by field with the base
 * snapshot and the local payload.
 */
data class RemoteSnapshot(
    val remoteId: String,
    val remoteVersion: String? = null,
    val payloadJson: String? = null,
)

/**
 * A failure reported by a [SyncRemotePort]. Adapters translate transport and
 * HTTP failures into this type; the retry/permanent policy lives in the engine
 * so it is defined once and is testable without a network.
 */
class RemoteSyncException(
    val statusCode: Int? = null,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * The boundary between the outbox processor and a concrete backend.
 *
 * Implementations must throw [RemoteSyncException] for HTTP failures and
 * [java.io.IOException] for transport failures; anything else is a programming
 * error and propagates out of the engine.
 */
interface SyncRemotePort {
    /** True when the backend accepts a client-supplied ID for [entityType] creates. */
    fun supportsClientGeneratedId(entityType: SyncEntityType): Boolean

    /** The remote entity, or null when it no longer exists (a remote deletion). */
    suspend fun fetch(accountId: String, entityType: SyncEntityType, remoteId: String): RemoteSnapshot?

    suspend fun create(
        accountId: String,
        entityType: SyncEntityType,
        clientId: String?,
        payloadJson: String,
    ): RemoteEntity

    suspend fun update(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        payloadJson: String,
        expectedVersion: String?,
    ): RemoteEntity

    suspend fun delete(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        expectedVersion: String?,
    )

    /** Entities that might be the result of a create whose outcome was uncertain. */
    suspend fun findCreateCandidates(
        accountId: String,
        entityType: SyncEntityType,
        payloadJson: String,
    ): List<RemoteEntity>
}
