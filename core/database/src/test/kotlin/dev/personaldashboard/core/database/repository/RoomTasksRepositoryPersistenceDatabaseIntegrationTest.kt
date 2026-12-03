package dev.personaldashboard.core.database.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.accountEntity
import dev.personaldashboard.core.database.taskListEntity
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomTasksRepositoryPersistenceDatabaseIntegrationTest {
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
    fun recreatingTheRepositoryPreservesDataAndPendingOperations() = runTest {
        seedAccountAndList()
        val created = newRepository().createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        val recreated = newRepository()

        assertEquals(listOf(LIST_ID), recreated.observeTaskLists(ACCOUNT_ID).first().map { it.id })
        assertEquals(listOf(created.id), recreated.observeTasks(ACCOUNT_ID, LIST_ID).first().map { it.id })
        assertEquals(1, recreated.observePendingOperationCount(ACCOUNT_ID).first())
    }

    @Test
    fun anotherAccountCannotObserveOrMutateTheTask() = runTest {
        seedAccountAndList()
        database.accountDao().upsert(accountEntity(id = OTHER_ACCOUNT_ID, email = "second@example.com"))
        val created = newRepository().createTask(ACCOUNT_ID, LIST_ID, "Buy milk")

        assertNull(newRepository().updateTask(OTHER_ACCOUNT_ID, created.id, TaskUpdate(title = "Hijacked")))
        assertNull(newRepository().setTaskCompleted(OTHER_ACCOUNT_ID, created.id, completed = true))
        newRepository().deleteTask(OTHER_ACCOUNT_ID, created.id)

        assertEquals("Buy milk", newRepository().observeTasks(ACCOUNT_ID, LIST_ID).first().single().title)
        assertEquals(1, newRepository().observePendingOperationCount(ACCOUNT_ID).first())
        assertEquals(0, newRepository().observePendingOperationCount(OTHER_ACCOUNT_ID).first())
        assertTrue(newRepository().observeTasks(OTHER_ACCOUNT_ID, LIST_ID).first().isEmpty())
    }

    @Test
    fun hiltModuleProvidesTheRepositoryDependencies() {
        assertNotNull(RepositoryModule.provideLocalMutationTransaction(database))
        assertNotNull(RepositoryModule.provideClock())
    }

    private fun newRepository(): RoomTasksRepository =
        RoomTasksRepository(database, LocalMutationTransaction(database), FIXED_CLOCK)

    private suspend fun seedAccountAndList() {
        database.accountDao().upsert(accountEntity())
        database.taskListDao().upsert(taskListEntity())
    }

    private companion object {
        const val ACCOUNT_ID = "account-1"
        const val OTHER_ACCOUNT_ID = "account-2"
        const val LIST_ID = "list-1"
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
        val FIXED_CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    }
}
