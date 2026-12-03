package dev.personaldashboard.core.synchronization.work

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.repository.RoomTasksRepository
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.synchronization.ACCOUNT_ID
import dev.personaldashboard.core.synchronization.FakeSyncRemote
import dev.personaldashboard.core.synchronization.LIST_ID
import dev.personaldashboard.core.synchronization.MutableClock
import dev.personaldashboard.core.synchronization.NOW
import dev.personaldashboard.core.synchronization.SyncEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncWorkerRestartDatabaseIntegrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "sync-restart-test.db"
    private val clock = MutableClock(NOW)
    private val remote = FakeSyncRemote()

    @Before
    fun removeDatabase() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun removeDatabaseAfterTheTest() {
        context.deleteDatabase(databaseName)
    }

    private fun openDatabase(): PDashDatabase =
        Room.databaseBuilder(context, PDashDatabase::class.java, databaseName)
            .allowMainThreadQueries()
            .build()

    private fun buildWorker(engine: SyncEngine, accountId: String? = ACCOUNT_ID): SyncWorker {
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker? {
                if (workerClassName != SyncWorker::class.java.name) return null
                return SyncWorker(appContext, workerParameters, engine, clock)
            }
        }
        val builder = TestListenableWorkerBuilder<SyncWorker>(context).setWorkerFactory(factory)
        if (accountId != null) {
            builder.setInputData(workDataOf(SyncScheduler.INPUT_ACCOUNT_ID to accountId))
        }
        return builder.build()
    }

    @Test
    fun pendingOperationsSurviveDatabaseCloseAndReopen() = runTest {
        var database = openDatabase()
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
        val repository = RoomTasksRepository(database, LocalMutationTransaction(database), clock)
        val task = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")
        database.close()

        database = openDatabase()
        try {
            val worker = buildWorker(SyncEngine(database, remote, clock))

            assertTrue(worker.doWork() is ListenableWorker.Result.Success)

            assertEquals(1, remote.createCalls)
            assertEquals("remote-task-1", database.taskDao().getById(ACCOUNT_ID, task.id)?.remoteId)
            assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun aWorkerWithoutAnAccountFailsExplicitly() = runTest {
        val database = openDatabase()
        try {
            val worker = buildWorker(SyncEngine(database, remote, clock), accountId = null)

            assertTrue(worker.doWork() is ListenableWorker.Result.Failure)
            assertEquals(0, remote.createCalls)
        } finally {
            database.close()
        }
    }
}
