package dev.personaldashboard.core.calendar

/** How far a locally-changed event has progressed towards Google Calendar. */
enum class CalendarSyncStatus {
    /** An outbox operation is queued but has not run yet. */
    PENDING,

    /** The previous attempt failed transiently and will be retried. */
    RETRYING,

    /** The remote event changed underneath us and needs a decision. */
    CONFLICT,

    /** The operation failed permanently and will not retry on its own. */
    FAILED,
}
