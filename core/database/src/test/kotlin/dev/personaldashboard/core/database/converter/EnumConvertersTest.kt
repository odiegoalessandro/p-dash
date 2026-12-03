package dev.personaldashboard.core.database.converter

import dev.personaldashboard.core.model.ConflictResolution
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncConflictKind
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EnumConvertersTest {
    private val converters = EnumConverters()
    private val conflictConverters = ConflictConverters()

    @Test
    fun taskStatusRoundTripsByName() {
        assertEquals(
            TaskStatus.COMPLETED,
            converters.nameToTaskStatus(converters.taskStatusToName(TaskStatus.COMPLETED)),
        )
    }

    @Test
    fun syncEntityTypeRoundTripsByName() {
        assertEquals(
            SyncEntityType.TASK_LIST,
            converters.nameToSyncEntityType(converters.syncEntityTypeToName(SyncEntityType.TASK_LIST)),
        )
    }

    @Test
    fun outboxOperationTypeRoundTripsByName() {
        assertEquals(
            OutboxOperationType.DELETE,
            converters.nameToOutboxOperationType(
                converters.outboxOperationTypeToName(OutboxOperationType.DELETE),
            ),
        )
    }

    @Test
    fun outboxOperationStateRoundTripsByName() {
        assertEquals(
            OutboxOperationState.RETRY_WAIT,
            converters.nameToOutboxOperationState(
                converters.outboxOperationStateToName(OutboxOperationState.RETRY_WAIT),
            ),
        )
    }

    @Test
    fun conflictKindRoundTripsByName() {
        assertEquals(
            SyncConflictKind.CONCURRENT_DELETION,
            conflictConverters.nameToSyncConflictKind(
                conflictConverters.syncConflictKindToName(SyncConflictKind.CONCURRENT_DELETION),
            ),
        )
    }

    @Test
    fun conflictResolutionRoundTripsAndKeepsNullNull() {
        assertEquals(
            ConflictResolution.REMOTE,
            conflictConverters.nameToConflictResolution(
                conflictConverters.conflictResolutionToName(ConflictResolution.REMOTE),
            ),
        )
        assertEquals(null, conflictConverters.conflictResolutionToName(null))
        assertEquals(null, conflictConverters.nameToConflictResolution(null))
    }

    @Test
    fun unknownValuesFailLoudly() {
        assertThrows(IllegalArgumentException::class.java) {
            converters.nameToOutboxOperationState("NOT_A_STATE")
        }
    }
}
