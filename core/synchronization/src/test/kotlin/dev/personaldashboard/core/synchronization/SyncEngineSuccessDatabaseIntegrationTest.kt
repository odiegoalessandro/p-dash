package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.database.repository.TaskUpdate
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncEngineSuccessDatabaseIntegrationTest : SyncEngineDatabaseTest() {
    @Test
    fun createAppliesTheRemoteIdentityAndDeletesTheOperation() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        val stored = database.taskDao().getById(ACCOUNT_ID, task.id)
        assertEquals("remote-task-1", stored?.remoteId)
        assertEquals("v1", stored?.remoteVersion)
        assertTrue(operations().isEmpty())
        assertEquals(0, repository.observePendingOperationCount(ACCOUNT_ID).first())
    }

    @Test
    fun createThenUpdateSendsBothOperationsInEnqueueOrder() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        engine.processAccount(ACCOUNT_ID)

        repository.updateTask(ACCOUNT_ID, task.id, TaskUpdate("Oat milk"))
        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(1, remote.updateCalls)
        assertEquals("remote-task-1", remote.lastUpdatedRemoteId)
        assertEquals("v2", database.taskDao().getById(ACCOUNT_ID, task.id)?.remoteVersion)
        assertTrue(operations().isEmpty())
    }

    @Test
    fun deleteRemovesTheLocalTombstoneAfterAcknowledgement() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        engine.processAccount(ACCOUNT_ID)

        repository.deleteTask(ACCOUNT_ID, task.id)
        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(1, remote.deleteCalls)
        assertNull(database.taskDao().getById(ACCOUNT_ID, task.id))
        assertTrue(operations().isEmpty())
    }

    @Test
    fun deleteOfAnAlreadyDeletedRemoteEntityIsAcknowledged() = runTest {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        engine.processAccount(ACCOUNT_ID)
        remote.deleteFailures += RemoteSyncException(404, "already gone")

        repository.deleteTask(ACCOUNT_ID, task.id)
        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertNull(database.taskDao().getById(ACCOUNT_ID, task.id))
        assertTrue(operations().isEmpty())
    }

    @Test
    fun processingOneAccountLeavesAnotherAccountsOperationsUntouched() = runTest {
        seedAccountAndList()
        seedAccountAndList(OTHER_ACCOUNT_ID, OTHER_LIST_ID)
        repository.createTask(OTHER_ACCOUNT_ID, OTHER_LIST_ID, "Other")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(0, summary.succeeded)
        assertEquals(0, remote.createCalls)
        val other = operations(OTHER_ACCOUNT_ID).single()
        assertEquals(OutboxOperationState.PENDING, other.state)
        assertEquals(0, operations(ACCOUNT_ID).size)
    }
}
