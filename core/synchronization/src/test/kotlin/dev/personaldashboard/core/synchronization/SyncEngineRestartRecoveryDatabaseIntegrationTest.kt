package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncEngineRestartRecoveryDatabaseIntegrationTest : SyncEngineDatabaseTest() {
    @Test
    fun interruptedCreateBecomesAConflictInsteadOfBeingReinserted() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        val operation = operations().single()
        database.outboxOperationDao().upsert(operation.copy(state = OutboxOperationState.IN_FLIGHT))

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(0, summary.succeeded)
        assertEquals(0, remote.createCalls)
        val recovered = operations().single()
        assertEquals(OutboxOperationState.CONFLICT, recovered.state)
        assertTrue(recovered.lastError!!.startsWith("AMBIGUOUS_CREATE"))
        assertEquals("Buy milk", database.taskDao().getById(ACCOUNT_ID, task.id)?.title)
    }

    @Test
    fun interruptedUpdateIsRetriedAfterRestart() = runTest {
        seedAccountAndList()
        val task = seedTask(id = "task-1", remoteId = "remote-1")
        remote.seedEntity("remote-1")
        insertOperation(
            operationId = "op-update-1",
            operationType = OutboxOperationType.UPDATE,
            entityLocalId = task.id,
            state = OutboxOperationState.IN_FLIGHT,
        )

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(1, remote.updateCalls)
        assertEquals("remote-1", remote.lastUpdatedRemoteId)
        assertTrue(operations().isEmpty())
    }

    @Test
    fun interruptedStableIdCreateIsRetriedWithTheSameId() = runTest {
        seedAccountAndList()
        remote.stableClientIdTypes = setOf(SyncEntityType.CALENDAR_EVENT)
        insertOperation(
            operationId = "op-calendar-1",
            operationType = OutboxOperationType.CREATE,
            entityLocalId = "event-1",
            state = OutboxOperationState.IN_FLIGHT,
            entityType = SyncEntityType.CALENDAR_EVENT,
        )

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(listOf("op-calendar-1"), remote.createdClientIds)
        assertTrue(operations().isEmpty())
    }
}
