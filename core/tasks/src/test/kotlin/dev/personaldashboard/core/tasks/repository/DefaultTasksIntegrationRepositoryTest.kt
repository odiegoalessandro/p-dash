package dev.personaldashboard.core.tasks.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.error.TasksErrorMapper
import dev.personaldashboard.core.tasks.refresh.TasksRefresher
import dev.personaldashboard.core.tasks.settings.TasksPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultTasksIntegrationRepositoryTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var preferences: FakeTasksPreferences
    private lateinit var repository: DefaultTasksIntegrationRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = FakeTasksPreferences()
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), TasksApi::class.java)
        val errorMapper = TasksErrorMapper(NetworkModule.provideJson())
        val clock = Clock.fixed(NOW, ZoneOffset.UTC)
        repository = DefaultTasksIntegrationRepository(
            database = database,
            api = api,
            preferences = preferences,
            refresher = TasksRefresher(api, database, clock, errorMapper),
            errorMapper = errorMapper,
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun selectedListsAreProjectedInDatabaseOrder() = runTest {
        seedAccount()

        repository.selectList(ACCOUNT, TasksListOption("list-b", "Trabalho"))
        repository.selectList(ACCOUNT, TasksListOption("list-a", "Inbox"))

        assertEquals(
            listOf(TasksListOption("list-a", "Inbox"), TasksListOption("list-b", "Trabalho")),
            repository.observeSelectedLists(ACCOUNT).first(),
        )
    }

    @Test
    fun pendingIdsOnlyTrackTaskOperations() = runTest {
        seedAccount()
        queueTaskOperation(operationId = "op-1", entityLocalId = "task-1", taskListId = "list-1")
        queueCalendarOperation()

        assertEquals(setOf("task-1"), repository.observePendingTaskIds(ACCOUNT).first())
    }

    @Test
    fun availableListsAreDeduplicatedAndSortedIgnoringCase() = runTest {
        enqueue(
            okBody(
                """
                {"items":[
                  {"id":"list-b","title":"trabalho"},
                  {"id":"list-a","title":"Alpha"},
                  {"id":"list-a","title":"Alpha"}
                ]}
                """.trimIndent(),
            ),
        )

        val result = repository.availableLists(ACCOUNT)

        assertTrue(result is TasksListsResult.Success)
        assertEquals(
            listOf(TasksListOption("list-a", "Alpha"), TasksListOption("list-b", "trabalho")),
            (result as TasksListsResult.Success).lists,
        )
        assertEquals("1000", serverRule.server.takeRequest().url.queryParameter("maxResults"))
    }

    @Test
    fun availableListsFollowThePageToken() = runTest {
        enqueue(okBody("""{"nextPageToken":"page-2","items":[{"id":"list-1","title":"Primeira"}]}"""))
        enqueue(okBody("""{"items":[{"id":"list-2","title":"Segunda"}]}"""))

        val result = repository.availableLists(ACCOUNT)

        assertEquals(2, (result as TasksListsResult.Success).lists.size)
        assertNull(serverRule.server.takeRequest().url.queryParameter("pageToken"))
        assertEquals("page-2", serverRule.server.takeRequest().url.queryParameter("pageToken"))
    }

    @Test
    fun availableListFailuresAreClassified() = runTest {
        enqueue(MockResponse.Builder().code(401).build())

        val result = repository.availableLists(ACCOUNT)

        assertEquals(TasksListsResult.Failure(TasksFailure.Unauthorized), result)
    }

    @Test
    fun unselectListPurgesTheSelectionTheCacheAndQueuedWork() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        selectList("list-2", "Trabalho")
        database.taskListDao().upsert(taskList("list-1"))
        database.taskDao().upsert(task("task-1", "list-1"))
        queueTaskOperation(operationId = "op-1", entityLocalId = "task-1", taskListId = "list-1")
        queueTaskOperation(operationId = "op-2", entityLocalId = "task-2", taskListId = "list-2")
        preferences.setDefaultListId(ACCOUNT, "list-1")

        repository.unselectList(ACCOUNT, "list-1")

        assertEquals(
            listOf("list-2"),
            database.integrationSelectionDao().getTaskLists(ACCOUNT).map { it.taskListId },
        )
        assertNull(database.taskListDao().getById(ACCOUNT, "list-1"))
        assertTrue(database.taskDao().observeByTaskList(ACCOUNT, "list-1").first().isEmpty())
        assertEquals(
            listOf("op-2"),
            database.outboxOperationDao().observeAll(ACCOUNT).first().map { it.operationId },
        )
        assertNull(preferences.currentDefaultListId(ACCOUNT))
    }

    @Test
    fun unselectListKeepsTheDefaultWhenItPointsElsewhere() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        selectList("list-2", "Trabalho")
        preferences.setDefaultListId(ACCOUNT, "list-2")

        repository.unselectList(ACCOUNT, "list-1")

        assertEquals("list-2", preferences.currentDefaultListId(ACCOUNT))
    }

    @Test
    fun theDefaultListIsExposedAsAFlowAndPersisted() = runTest {
        assertNull(repository.observeDefaultListId(ACCOUNT).first())

        repository.setDefaultList(ACCOUNT, "list-2")

        assertEquals("list-2", repository.observeDefaultListId(ACCOUNT).first())
    }

    @Test
    fun refreshWithoutSelectionDoesNotTouchTheNetwork() = runTest {
        seedAccount()

        val result = repository.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.NO_SELECTION, result.status)
        assertEquals(0, serverRule.server.requestCount)
    }

    private suspend fun seedAccount() {
        database.accountDao().upsert(
            AccountEntity(
                id = ACCOUNT,
                email = "person@example.com",
                displayName = "Diego",
                updatedAt = NOW,
            ),
        )
    }

    private suspend fun selectList(taskListId: String, title: String) {
        database.integrationSelectionDao().upsertTaskList(
            SelectedTaskListEntity(accountId = ACCOUNT, taskListId = taskListId, title = title),
        )
    }

    private fun taskList(taskListId: String): TaskListEntity = TaskListEntity(
        id = taskListId,
        accountId = ACCOUNT,
        title = "Inbox",
        updatedAt = NOW,
        remoteId = taskListId,
        remoteVersion = null,
        isDeleted = false,
    )

    private fun task(id: String, taskListId: String): TaskEntity = TaskEntity(
        id = id,
        accountId = ACCOUNT,
        taskListId = taskListId,
        title = "Tarefa",
        updatedAt = NOW,
        notes = null,
        dueDate = null,
        status = TaskStatus.NEEDS_ACTION,
        position = 0,
        remoteId = "$taskListId|remote-$id",
        remoteVersion = null,
        isDeleted = false,
    )

    private suspend fun queueTaskOperation(
        operationId: String,
        entityLocalId: String,
        taskListId: String,
    ) {
        database.outboxOperationDao().upsert(
            OutboxOperationEntity(
                operationId = operationId,
                sequence = sequence++,
                accountId = ACCOUNT,
                entityType = SyncEntityType.TASK,
                entityLocalId = entityLocalId,
                operationType = OutboxOperationType.UPDATE,
                payloadJson = TaskPayloadCodec.encode(
                    Task(
                        id = entityLocalId,
                        accountId = ACCOUNT,
                        taskListId = taskListId,
                        title = "Tarefa",
                        updatedAt = NOW,
                    ),
                ),
                basePayloadJson = null,
                remoteVersion = null,
                state = OutboxOperationState.PENDING,
                attemptCount = 0,
                nextAttemptAt = NOW,
                lastError = null,
                createdAt = NOW,
                updatedAt = NOW,
            ),
        )
    }

    private suspend fun queueCalendarOperation() {
        database.outboxOperationDao().upsert(
            OutboxOperationEntity(
                operationId = "op-calendar",
                sequence = sequence++,
                accountId = ACCOUNT,
                entityType = SyncEntityType.CALENDAR_EVENT,
                entityLocalId = "event-1",
                operationType = OutboxOperationType.CREATE,
                payloadJson = "{}",
                basePayloadJson = null,
                remoteVersion = null,
                state = OutboxOperationState.PENDING,
                attemptCount = 0,
                nextAttemptAt = NOW,
                lastError = null,
                createdAt = NOW,
                updatedAt = NOW,
            ),
        )
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private var sequence = 1L

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}

private class FakeTasksPreferences(initial: Map<String, String> = emptyMap()) : TasksPreferences {
    private val defaults = MutableStateFlow(initial)

    override fun defaultListId(accountId: String): Flow<String?> =
        defaults.map { byAccount -> byAccount[accountId] }

    override suspend fun currentDefaultListId(accountId: String): String? = defaults.value[accountId]

    override suspend fun setDefaultListId(accountId: String, taskListId: String?) {
        defaults.update { current ->
            if (taskListId == null) current - accountId else current + (accountId to taskListId)
        }
    }
}
