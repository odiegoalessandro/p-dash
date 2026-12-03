package dev.personaldashboard.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.model.OutboxOperationState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PDashDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun openingTheDatabaseCreatesAllFourTables() = runTest {
        val tableNames = mutableListOf<String>()
        database.openHelper.readableDatabase
            .query("SELECT name FROM sqlite_master WHERE type = 'table'")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    tableNames += cursor.getString(0)
                }
            }

        assertTrue(
            tableNames.containsAll(
                listOf("accounts", "task_lists", "tasks", "outbox_operations"),
            ),
        )
    }

    @Test
    fun taskCrudAndObservationWork() = runTest {
        seedAccountAndList()
        val taskDao = database.taskDao()
        taskDao.upsert(taskEntity(id = "task-2", position = 1))
        taskDao.upsert(taskEntity(id = "task-1", position = 0))

        assertEquals(
            listOf("task-1", "task-2"),
            taskDao.observeByTaskList(ACCOUNT_ID, LIST_ID).first().map { it.id },
        )
        assertEquals(2, taskDao.observeActiveCount(ACCOUNT_ID).first())

        taskDao.upsert(taskEntity(id = "task-1").copy(title = "Buy oat milk"))

        assertEquals("Buy oat milk", taskDao.getById(ACCOUNT_ID, "task-1")?.title)

        taskDao.deleteById(ACCOUNT_ID, "task-1")

        assertNull(taskDao.getById(ACCOUNT_ID, "task-1"))
        assertEquals(listOf("task-2"), taskDao.observeByTaskList(ACCOUNT_ID, LIST_ID).first().map { it.id })
    }

    @Test
    fun deletedTombstonesAreHiddenFromActiveObservations() = runTest {
        seedAccountAndList()
        database.taskDao().upsert(taskEntity(id = "task-1", isDeleted = true))
        database.taskListDao().upsert(taskListEntity(id = "list-2", title = "Done", isDeleted = true))

        assertEquals(0, database.taskDao().observeActiveCount(ACCOUNT_ID).first())
        assertTrue(database.taskDao().observeByTaskList(ACCOUNT_ID, LIST_ID).first().isEmpty())
        assertEquals(listOf("list-1"), database.taskListDao().observeActive(ACCOUNT_ID).first().map { it.id })
    }

    @Test
    fun queriesNeverCrossAccountBoundaries() = runTest {
        database.accountDao().upsert(accountEntity(id = "account-1"))
        database.accountDao().upsert(accountEntity(id = "account-2", email = "second@example.com"))
        database.taskListDao().upsert(taskListEntity(id = "list-a", accountId = "account-1"))
        database.taskListDao().upsert(taskListEntity(id = "list-b", accountId = "account-2"))
        database.taskDao().upsert(taskEntity(id = "task-a", accountId = "account-1", taskListId = "list-a"))
        database.taskDao().upsert(taskEntity(id = "task-b", accountId = "account-2", taskListId = "list-b"))

        assertEquals(
            listOf("list-a"),
            database.taskListDao().observeActive("account-1").first().map { it.id },
        )
        assertEquals(
            listOf("task-a"),
            database.taskDao().observeByTaskList("account-1", "list-a").first().map { it.id },
        )
        assertEquals(1, database.taskDao().observeActiveCount("account-1").first())
        assertEquals(1, database.taskDao().observeActiveCount("account-2").first())
        assertNull(database.taskDao().getById("account-1", "task-b"))
        assertNull(database.taskListDao().getById("account-1", "list-b"))
    }

    @Test
    fun nextBatchIsOrderedByCreationAndRespectsDueTime() = runTest {
        database.accountDao().upsert(accountEntity())
        val outboxDao = database.outboxOperationDao()
        val later = Instant.parse("2026-01-02T03:05:05Z")
        outboxDao.upsert(outboxEntity(operationId = "op-late", createdAt = Instant.parse("2026-01-02T03:04:07Z")))
        outboxDao.upsert(
            outboxEntity(
                operationId = "op-permanent",
                state = OutboxOperationState.PERMANENT_FAILURE,
                createdAt = NOW,
            ),
        )
        outboxDao.upsert(outboxEntity(operationId = "op-first", createdAt = NOW))
        outboxDao.upsert(
            outboxEntity(
                operationId = "op-retry",
                state = OutboxOperationState.RETRY_WAIT,
                createdAt = Instant.parse("2026-01-02T03:04:06Z"),
            ),
        )
        outboxDao.upsert(
            outboxEntity(
                operationId = "op-not-due",
                state = OutboxOperationState.RETRY_WAIT,
                nextAttemptAt = later,
                createdAt = Instant.parse("2026-01-02T03:04:08Z"),
            ),
        )

        val justBeforeDue = Instant.parse("2026-01-02T03:05:04Z")
        val batch = outboxDao.nextBatch(ACCOUNT_ID, justBeforeDue, BATCH_LIMIT)

        assertEquals(listOf("op-first", "op-retry", "op-late"), batch.map { it.operationId })
    }

    @Test
    fun outboxCountsAreScopedAndRowsCanBeRemoved() = runTest {
        database.accountDao().upsert(accountEntity(id = "account-1"))
        database.accountDao().upsert(accountEntity(id = "account-2", email = "second@example.com"))
        val outboxDao = database.outboxOperationDao()
        outboxDao.upsert(outboxEntity(operationId = "op-a1", accountId = "account-1"))
        outboxDao.upsert(outboxEntity(operationId = "op-a2", accountId = "account-1"))
        outboxDao.upsert(outboxEntity(operationId = "op-b1", accountId = "account-2"))

        assertEquals(2, outboxDao.observeCount("account-1", OutboxOperationState.PENDING).first())
        assertEquals(0, outboxDao.observeCount("account-1", OutboxOperationState.PERMANENT_FAILURE).first())
        assertEquals(1, outboxDao.observeCount("account-2", OutboxOperationState.PENDING).first())

        outboxDao.deleteById("account-1", "op-a1")

        assertNull(outboxDao.getById("account-1", "op-a1"))
        assertEquals(1, outboxDao.observeCount("account-1", OutboxOperationState.PENDING).first())
        assertEquals(listOf("op-a2"), outboxDao.observeAll("account-1").first().map { it.operationId })
    }

    @Test
    fun hiltModuleProvidesTheDatabaseAndItsDaos() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val provided = DatabaseModule.provideDatabase(context)
        try {
            // Room creates the file lazily on first open; touching the helper forces it.
            provided.openHelper.writableDatabase
            assertTrue(context.getDatabasePath("pdash.db").exists())
            assertNotNull(DatabaseModule.provideAccountDao(provided))
            assertNotNull(DatabaseModule.provideTaskListDao(provided))
            assertNotNull(DatabaseModule.provideTaskDao(provided))
            assertNotNull(DatabaseModule.provideOutboxOperationDao(provided))
            assertNotNull(DatabaseModule.provideSyncConflictDao(provided))
        } finally {
            provided.close()
        }
    }

    @Test
    fun deletingAnAccountCascadesToItsRows() = runTest {
        seedAccountAndList()
        database.taskDao().upsert(taskEntity())
        database.outboxOperationDao().upsert(outboxEntity())

        database.accountDao().deleteById(ACCOUNT_ID)

        assertNull(database.accountDao().getById(ACCOUNT_ID))
        assertNull(database.taskListDao().getById(ACCOUNT_ID, LIST_ID))
        assertNull(database.taskDao().getById(ACCOUNT_ID, "task-1"))
        assertNull(database.outboxOperationDao().getById(ACCOUNT_ID, "op-1"))
    }

    private suspend fun seedAccountAndList() {
        database.accountDao().upsert(accountEntity())
        database.taskListDao().upsert(taskListEntity())
    }

    private companion object {
        const val ACCOUNT_ID = "account-1"
        const val LIST_ID = "list-1"
        const val BATCH_LIMIT = 10
    }
}
