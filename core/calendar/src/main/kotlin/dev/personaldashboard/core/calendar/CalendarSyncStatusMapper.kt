package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.SyncEntityType

/**
 * Collapses the outbox rows for each calendar event into the most severe state
 * the UI should show. Ordering: pending < retrying < conflict < failed.
 */
internal object CalendarSyncStatusMapper {
    fun map(operations: List<OutboxOperationEntity>): Map<String, CalendarSyncStatus> {
        val result = mutableMapOf<String, CalendarSyncStatus>()
        operations
            .filter { it.entityType == SyncEntityType.CALENDAR_EVENT }
            .forEach { operation ->
                val status = operation.state.toSyncStatus() ?: return@forEach
                val current = result[operation.entityLocalId]
                if (current == null || status.severity() > current.severity()) {
                    result[operation.entityLocalId] = status
                }
            }
        return result
    }

    private fun OutboxOperationState.toSyncStatus(): CalendarSyncStatus? = when (this) {
        OutboxOperationState.PENDING, OutboxOperationState.IN_FLIGHT -> CalendarSyncStatus.PENDING
        OutboxOperationState.RETRY_WAIT -> CalendarSyncStatus.RETRYING
        OutboxOperationState.CONFLICT -> CalendarSyncStatus.CONFLICT
        OutboxOperationState.PERMANENT_FAILURE -> CalendarSyncStatus.FAILED
    }

    private fun CalendarSyncStatus.severity(): Int = when (this) {
        CalendarSyncStatus.PENDING -> 0
        CalendarSyncStatus.RETRYING -> 1
        CalendarSyncStatus.CONFLICT -> 2
        CalendarSyncStatus.FAILED -> SEVERITY_FAILED
    }

    private const val SEVERITY_FAILED = 3
}
