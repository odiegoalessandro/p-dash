package dev.personaldashboard.core.synchronization

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.repository.RoomTasksRepository
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.synchronization.remote.RemoteEntity
import dev.personaldashboard.core.synchronization.remote.RemoteSnapshot
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Before
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal const val ACCOUNT_ID = "account-1"
internal const val OTHER_ACCOUNT_ID = "account-2"
internal const val LIST_ID = "list-1"
internal const val OTHER_LIST_ID = "list-2"
internal val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")

internal class MutableClock(private var current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current

    fun advanceBy(duration: Duration) {
        current = current.plus(duration)
    }
}

/**
 * A deterministic stand-in for a real backend. Failures are queued and thrown
 * when the matching call is made, so a test can script an exact outcome.
 */
internal class FakeSyncRemote : SyncRemotePort {
    var stableClientIdTypes: Set<SyncEntityType> = emptySet()
    var candidates: List<RemoteEntity> = emptyList()
    var candidatesFailure: Throwable? = null

    val createFailures = ArrayDeque<Throwable>()
    val updateFailures = ArrayDeque<Throwable>()
    val deleteFailures = ArrayDeque<Throwable>()
    val fetchFailures = ArrayDeque<Throwable>()

    val entities = mutableMapOf<String, RemoteEntity>()
    val payloads = mutableMapOf<String, String>()
    val createdClientIds = mutableListOf<String?>()
    val createdPayloads = mutableListOf<String>()
    var createCalls = 0
    var updateCalls = 0
    var deleteCalls = 0
    var fetchCalls = 0
    var findCandidatesCalls = 0
    var lastUpdatedRemoteId: String? = null
    private var nextEntityId = 0
    private var nextVersion = 0

    fun seedEntity(
        remoteId: String,
        payloadJson: String? = null,
        version: String? = null,
    ): RemoteEntity {
        val entity = RemoteEntity(remoteId, version ?: "v${++nextVersion}")
        entities[remoteId] = entity
        payloadJson?.let { payloads[remoteId] = it }
        return entity
    }

    override fun supportsClientGeneratedId(entityType: SyncEntityType): Boolean =
        entityType in stableClientIdTypes

    override suspend fun create(
        accountId: String,
        entityType: SyncEntityType,
        clientId: String?,
        payloadJson: String,
    ): RemoteEntity {
        createCalls++
        createdClientIds += clientId
        createFailures.removeFirstOrNull()?.let { throw it }
        clientId?.let { id -> entities[id]?.let { return it } }
        val remoteId = clientId ?: "remote-task-${++nextEntityId}"
        val entity = RemoteEntity(remoteId, "v${++nextVersion}")
        entities[remoteId] = entity
        payloads[remoteId] = payloadJson
        createdPayloads += payloadJson
        return entity
    }

    override suspend fun update(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        payloadJson: String,
        expectedVersion: String?,
    ): RemoteEntity {
        updateCalls++
        lastUpdatedRemoteId = remoteId
        updateFailures.removeFirstOrNull()?.let { throw it }
        val current = entities[remoteId] ?: throw RemoteSyncException(404, "entity not found")
        if (expectedVersion != null && current.remoteVersion != expectedVersion) {
            throw RemoteSyncException(409, "version mismatch")
        }
        val entity = RemoteEntity(remoteId, "v${++nextVersion}")
        entities[remoteId] = entity
        payloads[remoteId] = payloadJson
        return entity
    }

    override suspend fun delete(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
        expectedVersion: String?,
    ) {
        deleteCalls++
        deleteFailures.removeFirstOrNull()?.let { throw it }
        val current = entities[remoteId] ?: throw RemoteSyncException(404, "entity not found")
        if (expectedVersion != null && current.remoteVersion != expectedVersion) {
            throw RemoteSyncException(409, "version mismatch")
        }
        entities.remove(remoteId)
        payloads.remove(remoteId)
    }

    override suspend fun fetch(
        accountId: String,
        entityType: SyncEntityType,
        remoteId: String,
    ): RemoteSnapshot? {
        fetchCalls++
        fetchFailures.removeFirstOrNull()?.let { throw it }
        val entity = entities[remoteId] ?: return null
        return RemoteSnapshot(entity.remoteId, entity.remoteVersion, payloads[remoteId])
    }

    override suspend fun findCreateCandidates(
        accountId: String,
        entityType: SyncEntityType,
        payloadJson: String,
    ): List<RemoteEntity> {
        findCandidatesCalls++
        candidatesFailure?.let { throw it }
        return candidates
    }
}

@Config(sdk = [35])
internal abstract class SyncEngineDatabaseTest {
    protected lateinit var database: PDashDatabase
    protected lateinit var clock: MutableClock
    protected lateinit var remote: FakeSyncRemote
    protected lateinit var repository: RoomTasksRepository
    protected lateinit var engine: SyncEngine

    @Before
    fun setUpSyncEngine() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        clock = MutableClock(NOW)
        remote = FakeSyncRemote()
        repository = RoomTasksRepository(database, LocalMutationTransaction(database), clock)
        engine = SyncEngine(database, remote, clock)
    }

    @After
    fun tearDownSyncEngine() {
        database.close()
    }

    protected suspend fun seedAccountAndList(
        accountId: String = ACCOUNT_ID,
        listId: String = LIST_ID,
    ) {
        database.accountDao().upsert(
            AccountEntity(id = accountId, email = "$accountId@example.com", displayName = null, updatedAt = NOW),
        )
        database.taskListDao().upsert(
            TaskListEntity(
                id = listId,
                accountId = accountId,
                title = "Inbox",
                updatedAt = NOW,
                remoteId = null,
                remoteVersion = null,
                isDeleted = false,
            ),
        )
    }

    protected suspend fun seedTask(id: String, remoteId: String?): TaskEntity {
        val task = TaskEntity(
            id = id,
            accountId = ACCOUNT_ID,
            taskListId = LIST_ID,
            title = "Seeded",
            updatedAt = NOW,
            notes = null,
            dueDate = null,
            status = TaskStatus.NEEDS_ACTION,
            position = 0,
            remoteId = remoteId,
            remoteVersion = "v1",
            isDeleted = false,
        )
        database.taskDao().upsert(task)
        return task
    }

    protected suspend fun insertOperation(
        operationId: String,
        operationType: OutboxOperationType,
        entityLocalId: String,
        state: OutboxOperationState = OutboxOperationState.PENDING,
        entityType: SyncEntityType = SyncEntityType.TASK,
    ) {
        database.outboxOperationDao().upsert(
            OutboxOperationEntity(
                operationId = operationId,
                sequence = NOW.toEpochMilli(),
                accountId = ACCOUNT_ID,
                entityType = entityType,
                entityLocalId = entityLocalId,
                operationType = operationType,
                payloadJson = "{}",
                basePayloadJson = null,
                remoteVersion = null,
                state = state,
                attemptCount = 0,
                nextAttemptAt = NOW,
                lastError = null,
                createdAt = NOW,
                updatedAt = NOW,
            ),
        )
    }

    protected suspend fun operations(accountId: String = ACCOUNT_ID): List<OutboxOperationEntity> =
        database.outboxOperationDao().observeAll(accountId).first()
}
