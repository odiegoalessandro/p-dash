package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEnumsTest {
    @Test
    fun taskStatusHasExpectedEntries() {
        assertEquals(
            listOf(TaskStatus.NEEDS_ACTION, TaskStatus.COMPLETED),
            TaskStatus.entries.toList(),
        )
    }

    @Test
    fun entityTypesCoverTheSynchronizedEntities() {
        assertEquals(
            listOf(SyncEntityType.TASK_LIST, SyncEntityType.TASK, SyncEntityType.CALENDAR_EVENT),
            SyncEntityType.entries.toList(),
        )
    }

    @Test
    fun operationTypesCoverSupportedMutations() {
        assertEquals(
            listOf(OutboxOperationType.CREATE, OutboxOperationType.UPDATE, OutboxOperationType.DELETE),
            OutboxOperationType.entries.toList(),
        )
    }

    @Test
    fun outboxStateCoversTheFullLifecycle() {
        assertEquals(
            listOf(
                OutboxOperationState.PENDING,
                OutboxOperationState.IN_FLIGHT,
                OutboxOperationState.RETRY_WAIT,
                OutboxOperationState.CONFLICT,
                OutboxOperationState.PERMANENT_FAILURE,
            ),
            OutboxOperationState.entries.toList(),
        )
        assertTrue(OutboxOperationState.entries.contains(OutboxOperationState.RETRY_WAIT))
    }

    @Test
    fun conflictKindsCoverBothConflictShapes() {
        assertEquals(
            listOf(SyncConflictKind.FIELD_CONFLICT, SyncConflictKind.CONCURRENT_DELETION),
            SyncConflictKind.entries.toList(),
        )
    }

    @Test
    fun resolutionOffersBothSides() {
        assertEquals(
            listOf(ConflictResolution.LOCAL, ConflictResolution.REMOTE),
            ConflictResolution.entries.toList(),
        )
    }
}
