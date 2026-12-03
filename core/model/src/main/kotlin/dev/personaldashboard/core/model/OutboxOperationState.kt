package dev.personaldashboard.core.model

/**
 * Lifecycle of a persisted outbox operation. A row is deleted only after its
 * remote effect is confirmed; [PERMANENT_FAILURE] and [CONFLICT] rows are kept
 * for the user to inspect or resolve.
 */
enum class OutboxOperationState {
    PENDING,
    IN_FLIGHT,
    RETRY_WAIT,
    CONFLICT,
    PERMANENT_FAILURE,
}
