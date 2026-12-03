package dev.personaldashboard.core.synchronization

import dev.personaldashboard.core.database.entity.SyncConflictEntity
import dev.personaldashboard.core.database.repository.TaskUpdate
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.ConflictResolution
import dev.personaldashboard.core.model.SyncConflictKind
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.synchronization.conflict.SyncConflictService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncConflictDatabaseIntegrationTest : SyncEngineDatabaseTest() {
    private val taskId = "task-1"
    private val remoteId = "remote-1"
    private val remoteDueDate = LocalDate.of(2026, 3, 1)

    private fun payload(
        title: String,
        notes: String? = null,
        dueDate: LocalDate? = null,
        isDeleted: Boolean = false,
    ): String = TaskPayloadCodec.encode(
        Task(
            id = taskId,
            accountId = ACCOUNT_ID,
            taskListId = LIST_ID,
            title = title,
            updatedAt = NOW,
            notes = notes,
            dueDate = dueDate,
            isDeleted = isDeleted,
        ),
    )

    private fun conflictService(): SyncConflictService = SyncConflictService(database, clock = clock)

    private suspend fun seedSyncedTask() {
        seedAccountAndList()
        seedTask(id = taskId, remoteId = remoteId)
        remote.seedEntity(remoteId, payload(title = "Seeded"), version = "v1")
    }

    private suspend fun createTitleConflict(): SyncConflictEntity {
        seedSyncedTask()
        repository.updateTask(ACCOUNT_ID, taskId, TaskUpdate(title = "Local title"))
        remote.seedEntity(remoteId, payload(title = "Remote title"), version = "v2")
        engine.processAccount(ACCOUNT_ID)
        return database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().single()
    }

    @Test
    fun independentLocalAndRemoteEditsMergeAutomatically() = runTest {
        seedSyncedTask()
        repository.updateTask(ACCOUNT_ID, taskId, TaskUpdate(title = "Seeded", notes = "local note"))
        remote.seedEntity(remoteId, payload(title = "Seeded", dueDate = remoteDueDate), version = "v2")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.succeeded)
        assertEquals(0, summary.conflicts)
        val local = database.taskDao().getById(ACCOUNT_ID, taskId)
        assertEquals("local note", local?.notes)
        assertEquals(remoteDueDate, local?.dueDate)
        val sent = TaskPayloadCodec.decode(remote.payloads.getValue(remoteId))
        assertEquals("local note", sent.notes)
        assertEquals(remoteDueDate.toString(), sent.dueDate)
        assertTrue(database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().isEmpty())
        assertTrue(operations().isEmpty())
    }

    @Test
    fun sameFieldEditsAreAVisibleConflictThatKeepsBothVersions() = runTest {
        val conflict = createTitleConflict()

        assertEquals(SyncConflictKind.FIELD_CONFLICT, conflict.kind)
        assertEquals("title", conflict.conflictingFields)
        assertEquals("Local title", TaskPayloadCodec.decode(conflict.localPayloadJson).title)
        assertEquals("Remote title", TaskPayloadCodec.decode(requireNotNull(conflict.remotePayloadJson)).title)
        // Nothing was overwritten while the conflict is unresolved.
        assertEquals("Local title", database.taskDao().getById(ACCOUNT_ID, taskId)?.title)
        assertEquals("v2", remote.entities.getValue(remoteId).remoteVersion)
    }

    @Test
    fun localResolutionKeepsTheLocalVersionAndResumesSynchronization() = runTest {
        val conflict = createTitleConflict()

        conflictService().resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.LOCAL)
        val resumed = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, resumed.succeeded)
        assertEquals("Local title", database.taskDao().getById(ACCOUNT_ID, taskId)?.title)
        assertEquals("Local title", TaskPayloadCodec.decode(remote.payloads.getValue(remoteId)).title)
        assertTrue(operations().isEmpty())
        assertTrue(database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().isEmpty())
        assertNotNull(database.syncConflictDao().getById(ACCOUNT_ID, conflict.conflictId)?.resolvedAt)
    }

    @Test
    fun remoteResolutionCommitsTheRemoteVersionAndClearsTheConflict() = runTest {
        val conflict = createTitleConflict()

        conflictService().resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.REMOTE)

        val local = database.taskDao().getById(ACCOUNT_ID, taskId)
        assertEquals("Remote title", local?.title)
        assertEquals("v2", local?.remoteVersion)
        assertTrue(operations().isEmpty())
        assertTrue(database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun concurrentRemoteDeletionKeepsLocalDataAndLocalResolutionRecreatesTheEntity() = runTest {
        seedAccountAndList()
        seedTask(id = taskId, remoteId = remoteId)
        repository.updateTask(ACCOUNT_ID, taskId, TaskUpdate(title = "Seeded", notes = "local note"))

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.conflicts)
        val conflict = database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().single()
        assertEquals(SyncConflictKind.CONCURRENT_DELETION, conflict.kind)
        assertNull(conflict.remotePayloadJson)
        assertEquals("local note", database.taskDao().getById(ACCOUNT_ID, taskId)?.notes)

        conflictService().resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.LOCAL)
        val resumed = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, resumed.succeeded)
        val recreated = database.taskDao().getById(ACCOUNT_ID, taskId)
        assertEquals("remote-task-1", recreated?.remoteId)
        assertEquals("local note", TaskPayloadCodec.decode(remote.payloads.getValue("remote-task-1")).notes)
        assertTrue(operations().isEmpty())
        assertTrue(database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun remoteEditDuringDeleteConflictsAndRemoteChoiceRestoresTheEditedCopy() = runTest {
        seedSyncedTask()
        repository.deleteTask(ACCOUNT_ID, taskId)
        remote.seedEntity(remoteId, payload(title = "Remote edited"), version = "v2")

        val summary = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, summary.conflicts)
        val conflict = database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().single()
        assertEquals(SyncConflictKind.CONCURRENT_DELETION, conflict.kind)
        assertEquals(true, database.taskDao().getById(ACCOUNT_ID, taskId)?.isDeleted)

        conflictService().resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.REMOTE)

        val restored = database.taskDao().getById(ACCOUNT_ID, taskId)
        assertEquals("Remote edited", restored?.title)
        assertEquals(false, restored?.isDeleted)
        assertTrue(operations().isEmpty())
        assertTrue(database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().isEmpty())
    }

    @Test
    fun localChoiceOfADeletionConflictDeletesTheEditedRemote() = runTest {
        seedSyncedTask()
        repository.deleteTask(ACCOUNT_ID, taskId)
        remote.seedEntity(remoteId, payload(title = "Remote edited"), version = "v2")

        engine.processAccount(ACCOUNT_ID)
        val conflict = database.syncConflictDao().observeUnresolved(ACCOUNT_ID).first().single()

        conflictService().resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.LOCAL)
        val resumed = engine.processAccount(ACCOUNT_ID)

        assertEquals(1, resumed.succeeded)
        assertNull(database.taskDao().getById(ACCOUNT_ID, taskId))
        assertFalse(remote.entities.containsKey(remoteId))
        assertTrue(operations().isEmpty())
    }

    @Test
    fun aResolvedConflictIsNotReportedAsUnresolvedTwice() = runTest {
        val conflict = createTitleConflict()

        val service = conflictService()
        service.resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.REMOTE)
        service.resolve(ACCOUNT_ID, conflict.conflictId, ConflictResolution.LOCAL)

        val stored = database.syncConflictDao().getById(ACCOUNT_ID, conflict.conflictId)
        assertEquals(ConflictResolution.REMOTE, stored?.resolution)
    }
}
