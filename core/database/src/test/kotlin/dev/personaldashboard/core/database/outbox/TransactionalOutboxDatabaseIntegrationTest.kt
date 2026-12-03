package dev.personaldashboard.core.database.outbox

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.accountEntity
import dev.personaldashboard.core.database.outboxEntity
import dev.personaldashboard.core.database.taskEntity
import dev.personaldashboard.core.database.taskListEntity
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
class TransactionalOutboxDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase
    private lateinit var transactions: LocalMutationTransaction

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        transactions = LocalMutationTransaction(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun entityWriteAndOperationCommitTogether() = runTest {
        seedAccountAndList()

        val operation = transactions.commit {
            tasks.upsert(taskEntity())
            outbox.enqueue(taskTarget(), OutboxOperationType.CREATE, PAYLOAD, now = NOW)
        }

        assertNotNull(database.taskDao().getById(ACCOUNT_ID, TASK_ID))
        val stored = database.outboxOperationDao().getById(ACCOUNT_ID, operation.operationId)
        assertEquals(OutboxOperationState.PENDING, stored?.state)
        assertEquals(TASK_ID, stored?.entityLocalId)
        assertEquals(NOW, stored?.createdAt)
    }

    @Test
    fun failureAfterBothWritesRollsBackTheEntityAndTheOperation() = runTest {
        seedAccountAndList()

        runCatching {
            transactions.commit {
                tasks.upsert(taskEntity())
                outbox.enqueue(taskTarget(), OutboxOperationType.CREATE, PAYLOAD, now = NOW)
                error("simulated failure after both writes")
            }
        }

        assertNull(database.taskDao().getById(ACCOUNT_ID, TASK_ID))
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun failedOutboxWriteRollsBackTheEntityWrite() = runTest {
        seedAccountAndList()

        val failure = runCatching {
            transactions.commit {
                tasks.upsert(taskEntity())
                outbox.enqueue(
                    OutboxTarget(
                        accountId = "missing-account",
                        entityType = SyncEntityType.TASK,
                        entityLocalId = TASK_ID,
                    ),
                    OutboxOperationType.CREATE,
                    PAYLOAD,
                    now = NOW,
                )
            }
        }.exceptionOrNull()

        assertNotNull(failure)
        assertNull(database.taskDao().getById(ACCOUNT_ID, TASK_ID))
        assertTrue(database.outboxOperationDao().observeAll(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun operationsCarryStableClientGeneratedIds() = runTest {
        seedAccountAndList()

        val first = transactions.commit {
            outbox.enqueue(taskTarget(), OutboxOperationType.CREATE, PAYLOAD, now = NOW)
        }
        val second = transactions.commit {
            outbox.enqueue(taskTarget(), OutboxOperationType.UPDATE, PAYLOAD, now = NOW)
        }

        assertTrue(first.operationId.isNotBlank())
        assertNotEquals(first.operationId, second.operationId)
        assertEquals(
            first.operationId,
            database.outboxOperationDao().getById(ACCOUNT_ID, first.operationId)?.operationId,
        )
    }

    @Test
    fun pendingOperationsSurviveCloseAndReopenInEnqueueOrder() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(RESTART_DB)
        val expectedIds = mutableListOf<String>()

        val original = openFileDatabase(context)
        try {
            original.accountDao().upsert(accountEntity())
            val fileTransactions = LocalMutationTransaction(original)
            // Timestamps are deliberately out of order: processing order must follow
            // enqueue order (sequence), not the client clock.
            val late = fileTransactions.commit {
                outbox.enqueue(taskTarget(), OutboxOperationType.CREATE, PAYLOAD, now = AT_08)
            }
            val first = fileTransactions.commit {
                outbox.enqueue(taskTarget(), OutboxOperationType.UPDATE, PAYLOAD, now = AT_06)
            }
            val middle = fileTransactions.commit {
                outbox.enqueue(taskTarget(), OutboxOperationType.DELETE, PAYLOAD, now = AT_07)
            }
            expectedIds += listOf(late.operationId, first.operationId, middle.operationId)
        } finally {
            original.close()
        }

        val reopened = openFileDatabase(context)
        try {
            val batch = reopened.outboxOperationDao().nextBatch(ACCOUNT_ID, AT_09, BATCH_LIMIT)
            assertEquals(expectedIds, batch.map { it.operationId })
            assertTrue(batch.all { it.state == OutboxOperationState.PENDING })
        } finally {
            reopened.close()
            context.deleteDatabase(RESTART_DB)
        }
    }

    @Test
    fun operationsAreNeverReturnedToAnotherAccount() = runTest {
        database.accountDao().upsert(accountEntity(id = ACCOUNT_ID))
        database.accountDao().upsert(accountEntity(id = OTHER_ACCOUNT_ID, email = "second@example.com"))

        val own = transactions.commit {
            outbox.enqueue(taskTarget(), OutboxOperationType.CREATE, PAYLOAD, now = NOW)
        }
        transactions.commit {
            outbox.enqueue(taskTarget(accountId = OTHER_ACCOUNT_ID), OutboxOperationType.CREATE, PAYLOAD, now = NOW)
        }

        val batch = database.outboxOperationDao().nextBatch(ACCOUNT_ID, AT_09, BATCH_LIMIT)

        assertEquals(listOf(own.operationId), batch.map { it.operationId })
    }

    @Test
    fun everyExplicitOutboxStateIsPersisted() = runTest {
        database.accountDao().upsert(accountEntity())

        OutboxOperationState.entries.forEachIndexed { index, state ->
            database.outboxOperationDao().upsert(outboxEntity(operationId = "op-$index", state = state))
        }

        OutboxOperationState.entries.forEachIndexed { index, state ->
            assertEquals(state, database.outboxOperationDao().getById(ACCOUNT_ID, "op-$index")?.state)
        }
    }

    private suspend fun seedAccountAndList() {
        database.accountDao().upsert(accountEntity())
        database.taskListDao().upsert(taskListEntity())
    }

    private fun taskTarget(accountId: String = ACCOUNT_ID): OutboxTarget =
        OutboxTarget(accountId = accountId, entityType = SyncEntityType.TASK, entityLocalId = TASK_ID)

    private fun openFileDatabase(context: Context): PDashDatabase =
        Room.databaseBuilder(context, PDashDatabase::class.java, RESTART_DB)
            .allowMainThreadQueries()
            .build()

    private companion object {
        const val ACCOUNT_ID = "account-1"
        const val OTHER_ACCOUNT_ID = "account-2"
        const val TASK_ID = "task-1"
        const val RESTART_DB = "outbox-restart.db"
        const val BATCH_LIMIT = 10
        const val PAYLOAD = "{}"
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
        val AT_06: Instant = Instant.parse("2026-01-02T03:04:06Z")
        val AT_07: Instant = Instant.parse("2026-01-02T03:04:07Z")
        val AT_08: Instant = Instant.parse("2026-01-02T03:04:08Z")
        val AT_09: Instant = Instant.parse("2026-01-02T03:04:09Z")
    }
}
