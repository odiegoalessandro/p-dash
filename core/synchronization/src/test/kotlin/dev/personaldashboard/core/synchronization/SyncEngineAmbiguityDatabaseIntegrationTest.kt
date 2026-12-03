package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncEngineAmbiguityDatabaseIntegrationTest : SyncEngineDatabaseTest() {
    @Test
    fun timeoutAfterRemoteCommitReconcilesWithoutDuplicating() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.candidates = listOf(remote.seedEntity("remote-1"))
        remote.createFailures += RemoteSyncException(statusCode = null, message = "timeout")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(1, remote.createCalls)
        assertEquals(1, remote.entities.size)
        assertEquals("remote-1", database.taskDao().getById(ACCOUNT_ID, task.id)?.remoteId)
        assertTrue(operations().isEmpty())
    }

    @Test
    fun unresolvedAmbiguousCreateIsNeverRetriedBlindly() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.createFailures += RemoteSyncException(statusCode = null, message = "timeout")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.conflicts)
        val operation = operations().single()
        assertEquals(OutboxOperationState.CONFLICT, operation.state)
        assertTrue(operation.lastError!!.startsWith("AMBIGUOUS_CREATE"))

        clock.advanceBy(Duration.ofHours(12))
        val later = engine.processAccount(ACCOUNT_ID)

        assertEquals(0, later.succeeded)
        assertEquals(1, remote.createCalls)
        assertEquals(OutboxOperationState.CONFLICT, operations().single().state)
    }

    @Test
    fun ambiguousCreateWithSeveralCandidatesBecomesConflict() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.candidates = listOf(remote.seedEntity("remote-1"), remote.seedEntity("remote-2"))
        remote.createFailures += RemoteSyncException(statusCode = null, message = "timeout")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.conflicts)
        val operation = operations().single()
        assertEquals(OutboxOperationState.CONFLICT, operation.state)
        assertTrue(operation.lastError!!.contains("2 matching remote entities"))
    }

    @Test
    fun stableClientIdCreateIsRetriedWithTheSameId() = runTest {
        seedAccountAndList()
        remote.stableClientIdTypes = setOf(SyncEntityType.CALENDAR_EVENT)
        insertOperation(
            operationId = "op-calendar-1",
            operationType = OutboxOperationType.CREATE,
            entityLocalId = "event-1",
            entityType = SyncEntityType.CALENDAR_EVENT,
        )
        remote.createFailures += IOException("connection reset")

        val first = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, first.deferred)
        assertEquals(OutboxOperationState.RETRY_WAIT, operations().single().state)

        clock.advanceBy(Duration.ofSeconds(30))
        val second = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, second.succeeded)
        assertEquals(listOf("op-calendar-1", "op-calendar-1"), remote.createdClientIds)
        assertEquals(1, remote.entities.size)
        assertTrue(operations().isEmpty())
    }

    @Test
    fun conflictOnStableIdCreateReconcilesToTheExistingEntity() = runTest {
        seedAccountAndList()
        remote.stableClientIdTypes = setOf(SyncEntityType.CALENDAR_EVENT)
        remote.candidates = listOf(remote.seedEntity("op-calendar-1"))
        remote.createFailures += RemoteSyncException(409, "already exists")
        insertOperation(
            operationId = "op-calendar-1",
            operationType = OutboxOperationType.CREATE,
            entityLocalId = "event-1",
            entityType = SyncEntityType.CALENDAR_EVENT,
        )

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(1, remote.createCalls)
        assertTrue(operations().isEmpty())
    }
}
