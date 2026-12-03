package dev.personaldashboard.core.synchronization.work

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestDriver
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dev.personaldashboard.core.database.DatabaseModule
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.repository.RepositoryModule
import dev.personaldashboard.core.database.repository.RoomTasksRepository
import dev.personaldashboard.core.database.repository.TaskUpdate
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.synchronization.ACCOUNT_ID
import dev.personaldashboard.core.synchronization.FakeSyncRemote
import dev.personaldashboard.core.synchronization.LIST_ID
import dev.personaldashboard.core.synchronization.MutableClock
import dev.personaldashboard.core.synchronization.NOW
import dev.personaldashboard.core.synchronization.SyncEngine
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import dev.personaldashboard.core.synchronization.retry.SyncRetryPolicy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = HiltTestApplication::class)
@UninstallModules(DatabaseModule::class, RepositoryModule::class)
internal class SyncWorkManagerDatabaseIntegrationTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var database: PDashDatabase

    @Inject
    lateinit var remote: SyncRemotePort

    @Inject
    lateinit var engine: SyncEngine

    @Inject
    lateinit var clock: Clock

    @Inject
    lateinit var scheduler: SyncScheduler

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var testDriver: TestDriver
    private lateinit var repository: RoomTasksRepository

    private val fakeRemote: FakeSyncRemote
        get() = remote as FakeSyncRemote

    @Before
    fun setUp() {
        hiltRule.inject()
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder()
                .setExecutor(SynchronousExecutor())
                .setWorkerFactory(workerFactory)
                .build(),
        )
        workManager = WorkManager.getInstance(context)
        testDriver = requireNotNull(WorkManagerTestInitHelper.getTestDriver(context))
        repository = RoomTasksRepository(database, LocalMutationTransaction(database), clock)
    }

    private suspend fun seedAccountAndList() {
        database.accountDao().upsert(AccountEntity(ACCOUNT_ID, "$ACCOUNT_ID@example.com", null, NOW))
        database.taskListDao().upsert(
            TaskListEntity(
                id = LIST_ID,
                accountId = ACCOUNT_ID,
                title = "Inbox",
                updatedAt = NOW,
                remoteId = null,
                remoteVersion = null,
                isDeleted = false,
            ),
        )
    }

    private suspend fun seedOfflineCreate(): Task {
        seedAccountAndList()
        return repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
    }

    private suspend fun seedSyncedTask(): Task {
        seedAccountAndList()
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Seeded")
        engine.processAccount(ACCOUNT_ID)
        return task
    }

    private fun workInfo(id: UUID): WorkInfo? =
        workManager.getWorkInfoById(id).get(5, TimeUnit.SECONDS)

    /** Waits for the worker coroutine to finish, since it runs off the test thread. */
    private fun awaitWorkInfo(id: UUID, condition: (WorkInfo) -> Boolean): WorkInfo {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (System.nanoTime() < deadline) {
            val info = workInfo(id)
            if (info != null && condition(info)) return info
            Thread.sleep(20)
        }
        error("Work $id did not reach the expected state")
    }

    private fun directWorker(): SyncWorker =
        TestListenableWorkerBuilder<SyncWorker>(context)
            .setWorkerFactory(workerFactory)
            .setInputData(workDataOf(SyncScheduler.INPUT_ACCOUNT_ID to ACCOUNT_ID))
            .build()

    @Test
    fun drainsTheOutboxOnlyWhenConnectivityIsAvailable() = runTest {
        val task = seedOfflineCreate()
        val id = scheduler.enqueue(ACCOUNT_ID)

        assertEquals(0, fakeRemote.createCalls)
        assertEquals(WorkInfo.State.ENQUEUED, workInfo(id)?.state)

        testDriver.setAllConstraintsMet(id)

        awaitWorkInfo(id) { it.state == WorkInfo.State.SUCCEEDED }
        assertEquals(1, fakeRemote.createCalls)
        assertEquals("remote-task-1", database.taskDao().getById(ACCOUNT_ID, task.id)?.remoteId)
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun aSecondEnqueueSharesTheSingleUniqueWork() = runTest {
        seedOfflineCreate()
        val first = scheduler.enqueue(ACCOUNT_ID)
        scheduler.enqueue(ACCOUNT_ID)

        val infos = workManager.getWorkInfosForUniqueWork(SyncScheduler.uniqueWorkName(ACCOUNT_ID))
            .get(5, TimeUnit.SECONDS)
        assertEquals(1, infos.size)
        assertEquals(first, infos.single().id)

        testDriver.setAllConstraintsMet(first)

        awaitWorkInfo(first) { it.state == WorkInfo.State.SUCCEEDED }
        assertEquals(1, fakeRemote.createCalls)
    }

    @Test
    fun backoffMatchesTheEngineRetryPolicy() {
        assertEquals(SyncRetryPolicy().firstRetryDelay.toMillis(), scheduler.backoffDelayMillis)
    }

    @Test
    fun defersATransientFailureAndResumesAfterTheBackoff() = runTest {
        val task = seedSyncedTask()
        repository.updateTask(ACCOUNT_ID, task.id, TaskUpdate(title = "Updated"))
        fakeRemote.updateFailures += IOException("offline")

        val id = scheduler.enqueue(ACCOUNT_ID)
        testDriver.setAllConstraintsMet(id)

        val retried = awaitWorkInfo(id) {
            it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount == 1
        }
        assertEquals(1, retried.runAttemptCount)
        val deferred = database.outboxOperationDao().observeAll(ACCOUNT_ID).first().single()
        assertEquals(OutboxOperationState.RETRY_WAIT, deferred.state)
        assertEquals(1, fakeRemote.updateCalls)

        (clock as MutableClock).advanceBy(Duration.ofMinutes(1))

        assertTrue(directWorker().doWork() is ListenableWorker.Result.Success)
        assertEquals(2, fakeRemote.updateCalls)
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun recoversAnOperationInterruptedByProcessDeath() = runTest {
        val task = seedSyncedTask()
        repository.updateTask(ACCOUNT_ID, task.id, TaskUpdate(title = "Updated"))
        val interrupted = database.outboxOperationDao().observeAll(ACCOUNT_ID).first().single()
        database.outboxOperationDao().upsert(interrupted.copy(state = OutboxOperationState.IN_FLIGHT))

        val id = scheduler.enqueue(ACCOUNT_ID)
        testDriver.setAllConstraintsMet(id)

        awaitWorkInfo(id) { it.state == WorkInfo.State.SUCCEEDED }
        assertEquals(1, fakeRemote.updateCalls)
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
    }
}
