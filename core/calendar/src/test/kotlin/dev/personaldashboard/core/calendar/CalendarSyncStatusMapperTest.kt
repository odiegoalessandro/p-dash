package dev.personaldashboard.core.calendar

import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CalendarSyncStatusMapperTest {
    @Test
    fun queuedAndRunningOperationsArePending() {
        val statuses = CalendarSyncStatusMapper.map(
            listOf(
                operation("queued", OutboxOperationState.PENDING),
                operation("running", OutboxOperationState.IN_FLIGHT),
            ),
        )

        assertEquals(CalendarSyncStatus.PENDING, statuses["queued"])
        assertEquals(CalendarSyncStatus.PENDING, statuses["running"])
    }

    @Test
    fun waitingForRetryConflictAndPermanentFailureMapToTheirStatuses() {
        val statuses = CalendarSyncStatusMapper.map(
            listOf(
                operation("retrying", OutboxOperationState.RETRY_WAIT),
                operation("conflict", OutboxOperationState.CONFLICT),
                operation("failed", OutboxOperationState.PERMANENT_FAILURE),
            ),
        )

        assertEquals(CalendarSyncStatus.RETRYING, statuses["retrying"])
        assertEquals(CalendarSyncStatus.CONFLICT, statuses["conflict"])
        assertEquals(CalendarSyncStatus.FAILED, statuses["failed"])
    }

    @Test
    fun theMostSevereOperationWinsForOneEvent() {
        val statuses = CalendarSyncStatusMapper.map(
            listOf(
                operation("evt-1", OutboxOperationState.CONFLICT),
                operation("evt-1", OutboxOperationState.PENDING),
                operation("evt-1", OutboxOperationState.PERMANENT_FAILURE),
            ),
        )

        assertEquals(CalendarSyncStatus.FAILED, statuses["evt-1"])
    }

    @Test
    fun otherEntityTypesAreIgnored() {
        val statuses = CalendarSyncStatusMapper.map(
            listOf(
                operation("task-1", OutboxOperationState.PENDING).copy(entityType = SyncEntityType.TASK),
            ),
        )

        assertTrue(statuses.isEmpty())
    }

    private fun operation(localId: String, state: OutboxOperationState): OutboxOperationEntity {
        val now = Instant.parse("2026-01-02T09:00:00Z")
        return OutboxOperationEntity(
            operationId = "$localId-${state.name}",
            sequence = 0,
            accountId = "account-1",
            entityType = SyncEntityType.CALENDAR_EVENT,
            entityLocalId = localId,
            operationType = OutboxOperationType.UPDATE,
            payloadJson = "{}",
            basePayloadJson = null,
            remoteVersion = null,
            state = state,
            attemptCount = 0,
            nextAttemptAt = now,
            lastError = null,
            createdAt = now,
            updatedAt = now,
        )
    }
}
