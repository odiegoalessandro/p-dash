package dev.personaldashboard.core.model

/**
 * Why a local mutation could not be applied automatically. A field conflict
 * means both sides edited the same field; a concurrent deletion means one side
 * removed the entity while the other changed it.
 */
enum class SyncConflictKind {
    FIELD_CONFLICT,
    CONCURRENT_DELETION,
}
