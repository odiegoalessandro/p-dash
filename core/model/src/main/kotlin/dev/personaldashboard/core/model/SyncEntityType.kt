package dev.personaldashboard.core.model

/** The local entity an outbox operation targets. */
enum class SyncEntityType {
    TASK_LIST,
    TASK,
    CALENDAR_EVENT,
}
