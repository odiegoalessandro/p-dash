package dev.personaldashboard.core.database.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.accountEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.database.taskListEntity
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomTasksRepositoryDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase
    private lateinit var repository: RoomTasksRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = newRepository()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createTaskIsVisibleImmediatelyAndEnqueuesCreate() = runTest {
        seedAccountAndList()

        val created = repository.createTask(ACCOUNT_ID, LIST_ID, "  Buy milk  ", notes = "Semi-skimmed")

        assertEquals("Buy milk", created.title)
        assertEquals(TaskStatus.NEEDS_ACTION, created.status)
        assertEquals(0L, created.position)
        assertEquals(NOW, created.updatedAt)
        assertEquals(listOf(created.id), repository.observeTasks(ACCOUNT_ID, LIST_ID).first().map { it.id })
        assertEquals(1, repository.observePendingOperationCount(ACCOUNT_ID).first())

        val operation = database.outboxOperationDao().observeAll(ACCOUNT_ID).first().single()
        assertEquals(OutboxOperationType.CREATE, operation.operationType)
        assertEquals(SyncEntityType.TASK, operation.entityType)
        assertEquals(created.id, operation.entityLocalId)
        assertEquals("Buy milk", TaskPayloadCodec.decode(operation.payloadJson).title)
    }

    @Test
    fun createdTasksAppendInObservableOrder() = runTest {
        seedAccountAndList()

        val first = repository.createTask(ACCOUNT_ID, LIST_ID, "First")
        val second = repository.createTask(ACCOUNT_ID, LIST_ID, "Second")

        assertEquals(0L, first.position)
        assertEquals(1L, second.position)
        assertEquals(
            listOf("First", "Second"),
            repository.observeTasks(ACCOUNT_ID, LIST_ID).first().map { it.title },
        )
        assertEquals(2, repository.observeActiveTaskCount(ACCOUNT_ID).first())
    }

    @Test
    fun updateTaskChangesTheFlowAndEnqueuesUpdate() = runTest {
        seedAccountAndList()
        val created = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        val updated = repository.updateTask(
            ACCOUNT_ID,
            created.id,
            TaskUpdate(title = "Buy oat milk", notes = "Unsweetened", dueDate = DUE_DATE),
        )

        assertNotNull(updated)
        assertEquals("Buy oat milk", repository.observeTasks(ACCOUNT_ID, LIST_ID).first().single().title)
        assertEquals(DUE_DATE, updated?.dueDate)
        assertEquals(2, repository.observePendingOperationCount(ACCOUNT_ID).first())
        assertEquals(
            listOf(OutboxOperationType.CREATE, OutboxOperationType.UPDATE),
            database.outboxOperationDao().observeAll(ACCOUNT_ID).first().map { it.operationType },
        )
    }

    @Test
    fun completingAndReopeningATaskEnqueuesUpdates() = runTest {
        seedAccountAndList()
        val created = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        val completed = repository.setTaskCompleted(ACCOUNT_ID, created.id, completed = true)
        val reopened = repository.setTaskCompleted(ACCOUNT_ID, created.id, completed = false)

        assertEquals(TaskStatus.COMPLETED, completed?.status)
        assertEquals(TaskStatus.NEEDS_ACTION, reopened?.status)
        assertEquals(3, repository.observePendingOperationCount(ACCOUNT_ID).first())
        assertEquals(
            listOf(OutboxOperationType.CREATE, OutboxOperationType.UPDATE, OutboxOperationType.UPDATE),
            database.outboxOperationDao().observeAll(ACCOUNT_ID).first().map { it.operationType },
        )
    }

    @Test
    fun deleteTaskWritesATombstoneAndEnqueuesDelete() = runTest {
        seedAccountAndList()
        val created = repository.createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        repository.deleteTask(ACCOUNT_ID, created.id)

        assertTrue(repository.observeTasks(ACCOUNT_ID, LIST_ID).first().isEmpty())
        assertEquals(0, repository.observeActiveTaskCount(ACCOUNT_ID).first())
        assertTrue(database.taskDao().getById(ACCOUNT_ID, created.id)?.isDeleted == true)
        assertEquals(
            listOf(OutboxOperationType.CREATE, OutboxOperationType.DELETE),
            database.outboxOperationDao().observeAll(ACCOUNT_ID).first().map { it.operationType },
        )
        assertEquals(2, repository.observePendingOperationCount(ACCOUNT_ID).first())
    }

    private fun newRepository(): RoomTasksRepository =
        RoomTasksRepository(database, LocalMutationTransaction(database), FIXED_CLOCK)

    private suspend fun seedAccountAndList() {
        database.accountDao().upsert(accountEntity())
        database.taskListDao().upsert(taskListEntity())
    }

    private companion object {
        const val ACCOUNT_ID = "account-1"
        const val LIST_ID = "list-1"
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
        val FIXED_CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
        val DUE_DATE: LocalDate = LocalDate.of(2026, 2, 10)
    }
}
