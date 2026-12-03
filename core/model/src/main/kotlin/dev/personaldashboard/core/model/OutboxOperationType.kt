package dev.personaldashboard.core.model

/** The mutation an outbox operation applies to its remote counterpart. */
enum class OutboxOperationType {
    CREATE,
    UPDATE,
    DELETE,
}
