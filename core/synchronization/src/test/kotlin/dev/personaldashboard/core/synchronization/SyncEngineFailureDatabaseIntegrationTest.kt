package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncEngineFailureDatabaseIntegrationTest : SyncEngineDatabaseTest() {
    @Test
    fun rateLimitedOperationIsDeferredWithBackoff() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.createFailures += RemoteSyncException(429, "slow down")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.deferred)
        val operation = operations().single()
        assertEquals(OutboxOperationState.RETRY_WAIT, operation.state)
        assertEquals(1, operation.attemptCount)
        assertEquals(NOW.plusSeconds(30), operation.nextAttemptAt)
        assertTrue(operation.lastError!!.startsWith("RATE_LIMITED (429)"))

        // Before the next attempt is due the row is not claimed again.
        engine.processAccount(ACCOUNT_ID)
        assertEquals(1, remote.createCalls)

        clock.advanceBy(Duration.ofSeconds(30))
        val resumed = engine.processAccount(ACCOUNT_ID)
        assertEquals(1, resumed.succeeded)
        assertTrue(operations().isEmpty())
    }

    @Test
    fun serverErrorBackoffGrowsWithEachAttempt() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.createFailures += RemoteSyncException(503, "unavailable")
        engine.processAccount(ACCOUNT_ID)

        clock.advanceBy(Duration.ofSeconds(30))
        remote.createFailures += RemoteSyncException(500, "boom")
        engine.processAccount(ACCOUNT_ID)

        val operation = operations().single()
        assertEquals(2, operation.attemptCount)
        assertEquals(NOW.plusSeconds(30 + 60), operation.nextAttemptAt)
        assertTrue(operation.lastError!!.startsWith("SERVER_ERROR (500)"))
    }

    @Test
    fun badRequestStopsPermanentlyWithAnActionableError() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.createFailures += RemoteSyncException(400, "title too long")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.failed)
        val operation = operations().single()
        assertEquals(OutboxOperationState.PERMANENT_FAILURE, operation.state)
        assertTrue(operation.lastError!!.startsWith("VALIDATION (400): title too long"))

        clock.advanceBy(Duration.ofHours(24))
        val later = engine.processAccount(ACCOUNT_ID)
        assertEquals(0, later.succeeded)
        assertEquals(1, remote.createCalls)
    }

    @Test
    fun unauthorizedIsDeferredRatherThanFailed() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        remote.createFailures += RemoteSyncException(401, "reauthorise")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.deferred)
        val operation = operations().single()
        assertEquals(OutboxOperationState.RETRY_WAIT, operation.state)
        assertTrue(operation.lastError!!.startsWith("UNAUTHORIZED (401)"))
    }

    @Test
    fun aFailureStopsTheRunBeforeLaterOperations() = runTest {
        seedAccountAndList()
        repository.createTask(ACCOUNT_ID, LIST_ID, "First")
        repository.createTask(ACCOUNT_ID, LIST_ID, "Second")
        remote.createFailures += RemoteSyncException(503, "unavailable")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.deferred)
        val queued = operations()
        assertEquals(OutboxOperationState.RETRY_WAIT, queued[0].state)
        assertEquals(OutboxOperationState.PENDING, queued[1].state)
        assertEquals(1, remote.createCalls)

        clock.advanceBy(Duration.ofSeconds(30))
        val resumed = engine.processAccount(ACCOUNT_ID)

        assertEquals(2, resumed.succeeded)
        assertEquals(
            listOf("First", "Second"),
            remote.createdPayloads.map { TaskPayloadCodec.decode(it).title },
        )
    }
}
