package dev.personaldashboard.core.tasks.refresh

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
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.error.TasksErrorMapper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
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
class TasksRefresherTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var refresher: TasksRefresher

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), TasksApi::class.java)
        refresher = TasksRefresher(
            api = api,
            database = database,
            clock = Clock.fixed(NOW, ZoneOffset.UTC),
            errorMapper = TasksErrorMapper(NetworkModule.provideJson()),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun noSelectionSkipsTheNetwork() = runTest {
        seedAccount()

        val result = refresher.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.NO_SELECTION, result.status)
        assertEquals(NOW, result.refreshedAt)
        assertEquals(0, serverRule.server.requestCount)
    }

    @Test
    fun newRemoteTasksAreMirroredWithCompositeIdentities() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        enqueue(okBody(TWO_TASKS_BODY))

        val result = refresher.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.SUCCESS, result.status)
        assertEquals(1, result.listsRefreshed)
        assertEquals(2, result.tasksWritten)

        val list = database.taskListDao().getById(ACCOUNT, "list-1")
        assertNotNull(list)
        assertEquals("Inbox", list?.title)
        assertEquals("list-1", list?.remoteId)

        val tasks = database.taskDao().observeByTaskList(ACCOUNT, "list-1").first()
        assertEquals(
            setOf("list-1|task-1", "list-1|task-2"),
            tasks.map { it.remoteId }.toSet(),
        )
        val first = tasks.first { it.remoteId == "list-1|task-1" }
        assertEquals("Comprar pão", first.title)
        assertEquals("Padaria", first.notes)
        assertEquals(LocalDate.parse("2026-12-03"), first.dueDate)
        assertEquals(TaskStatus.NEEDS_ACTION, first.status)
        assertEquals(Instant.parse("2026-12-02T10:00:00Z"), first.updatedAt)
        assertEquals(setOf(0L, 1L), tasks.map { it.position }.toSet())
    }

    @Test
    fun existingRowsAreMergedInPlaceKeepingLocalIdentityAndPosition() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        database.taskListDao().upsert(taskList())
        database.taskDao().upsert(
            task(id = "local-1", remoteId = "list-1|task-1", title = "Antigo", position = 7),
        )
        enqueue(
            okBody(
                """
                {"items":[{"id":"task-1","title":"Novo","status":"completed",
                 "due":"2026-12-05T00:00:00.000Z","updated":"2026-12-02T12:00:00Z","etag":"etag-2"}]}
                """.trimIndent(),
            ),
        )

        refresher.refresh(ACCOUNT)

        val merged = database.taskDao().getById(ACCOUNT, "local-1")
        assertNotNull(merged)
        assertEquals("Novo", merged?.title)
        assertEquals(TaskStatus.COMPLETED, merged?.status)
        assertEquals(LocalDate.parse("2026-12-05"), merged?.dueDate)
        assertEquals(7L, merged?.position)
        assertEquals("etag-2", merged?.remoteVersion)
        assertEquals(Instant.parse("2026-12-02T12:00:00Z"), merged?.updatedAt)
    }

    @Test
    fun remoteTombstonesDeleteTheCachedRow() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        database.taskListDao().upsert(taskList())
        database.taskDao().upsert(task(id = "local-1", remoteId = "list-1|task-1", title = "Some"))
        enqueue(okBody("""{"items":[{"id":"task-1","deleted":true,"updated":"2026-12-02T12:00:00Z"}]}"""))

        val result = refresher.refresh(ACCOUNT)

        assertEquals(1, result.tasksWritten)
        assertNull(database.taskDao().getById(ACCOUNT, "local-1"))
    }

    @Test
    fun rowsWithAQueuedOutboxOperationAreNeverOverwritten() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        database.taskListDao().upsert(taskList())
        val local = task(id = "local-1", remoteId = "list-1|task-1", title = "Local", position = 3)
        database.taskDao().upsert(local)
        queueUpdate(local)
        enqueue(
            okBody(
                """{"items":[{"id":"task-1","title":"Remoto","status":"completed",
                 "updated":"2026-12-02T12:00:00Z","etag":"etag-2"}]}""",
            ),
        )

        refresher.refresh(ACCOUNT)

        val untouched = database.taskDao().getById(ACCOUNT, "local-1")
        assertEquals("Local", untouched?.title)
        assertEquals(TaskStatus.NEEDS_ACTION, untouched?.status)
        assertNull(untouched?.remoteVersion)
        assertEquals(3L, untouched?.position)
    }

    @Test
    fun anUnauthorizedListStopsTheRefresh() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        selectList("list-2", "Trabalho")
        enqueue(MockResponse.Builder().code(401).build())

        val result = refresher.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.FAILED, result.status)
        assertEquals(listOf("list-1"), result.failures.map { it.taskListId })
        assertEquals(TasksFailure.Unauthorized, result.failures.single().failure)
        assertEquals(1, serverRule.server.requestCount)
    }

    @Test
    fun exhaustedQuotaStopsTheRefresh() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        selectList("list-2", "Trabalho")
        enqueue(
            MockResponse.Builder()
                .code(403)
                .addHeader("Content-Type", "application/json")
                .body("""{"error":{"errors":[{"reason":"quotaExceeded"}]}}""")
                .build(),
        )

        val result = refresher.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.FAILED, result.status)
        assertEquals(TasksFailure.QuotaExceeded, result.failures.single().failure)
        assertEquals(1, serverRule.server.requestCount)
    }

    @Test
    fun oneFailedListKeepsTheOthersAndReportsPartial() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        selectList("list-2", "Trabalho")
        enqueue(okBody("""{"items":[{"id":"task-1","title":"Feita","updated":"2026-12-02T10:00:00Z"}]}"""))
        enqueue(MockResponse.Builder().code(500).build())

        val result = refresher.refresh(ACCOUNT)

        assertEquals(TasksRefreshStatus.PARTIAL, result.status)
        assertEquals(1, result.listsRefreshed)
        assertEquals(1, result.tasksWritten)
        assertEquals("list-2", result.failures.single().taskListId)
        assertEquals(TasksFailure.ServerError(500), result.failures.single().failure)
        assertEquals(1, database.taskDao().observeByTaskList(ACCOUNT, "list-1").first().size)
    }

    @Test
    fun everyPageIsFollowedUntilTheTokenRunsOut() = runTest {
        seedAccount()
        selectList("list-1", "Inbox")
        enqueue(
            okBody(
                """{"nextPageToken":"page-2","items":[
                    {"id":"task-1","title":"Primeira","updated":"2026-12-02T10:00:00Z"}]}""",
            ),
        )
        enqueue(okBody("""{"items":[{"id":"task-2","title":"Segunda","updated":"2026-12-02T10:00:00Z"}]}"""))

        val result = refresher.refresh(ACCOUNT)

        assertEquals(2, result.tasksWritten)
        assertEquals(2, database.taskDao().observeByTaskList(ACCOUNT, "list-1").first().size)
        assertNull(serverRule.server.takeRequest().url.queryParameter("pageToken"))
        assertEquals("page-2", serverRule.server.takeRequest().url.queryParameter("pageToken"))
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

    private fun taskList(): TaskListEntity = TaskListEntity(
        id = "list-1",
        accountId = ACCOUNT,
        title = "Inbox",
        updatedAt = NOW,
        remoteId = "list-1",
        remoteVersion = null,
        isDeleted = false,
    )

    private fun task(
        id: String,
        remoteId: String,
        title: String,
        position: Long = 0,
    ): TaskEntity = TaskEntity(
        id = id,
        accountId = ACCOUNT,
        taskListId = "list-1",
        title = title,
        updatedAt = Instant.parse("2026-12-01T00:00:00Z"),
        notes = null,
        dueDate = null,
        status = TaskStatus.NEEDS_ACTION,
        position = position,
        remoteId = remoteId,
        remoteVersion = null,
        isDeleted = false,
    )

    private suspend fun queueUpdate(task: TaskEntity) {
        database.outboxOperationDao().upsert(
            OutboxOperationEntity(
                operationId = "op-1",
                sequence = 1,
                accountId = ACCOUNT,
                entityType = SyncEntityType.TASK,
                entityLocalId = task.id,
                operationType = OutboxOperationType.UPDATE,
                payloadJson = TaskPayloadCodec.encode(
                    Task(
                        id = task.id,
                        accountId = ACCOUNT,
                        taskListId = task.taskListId,
                        title = task.title,
                        updatedAt = task.updatedAt,
                        remoteId = task.remoteId,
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

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")

        const val TWO_TASKS_BODY = """
            {"items":[
              {"id":"task-1","title":"Comprar pão","notes":"Padaria","status":"needsAction",
               "due":"2026-12-03T00:00:00.000Z","updated":"2026-12-02T10:00:00Z","etag":"etag-1"},
              {"id":"task-2","title":"Pagar contas","status":"completed","updated":"2026-12-02T10:00:00Z"}
            ]}
        """
    }
}
