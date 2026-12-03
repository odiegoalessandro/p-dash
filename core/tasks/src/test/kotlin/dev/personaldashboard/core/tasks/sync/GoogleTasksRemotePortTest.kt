package dev.personaldashboard.core.tasks.sync

import dev.personaldashboard.core.database.sync.TaskPayloadCodec
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.synchronization.remote.RemoteSyncException
import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.api.TasksApi
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class GoogleTasksRemotePortTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val json = NetworkModule.provideJson()
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)

    @Test
    fun googleTasksAssignedIdsAreNeverClientGenerated() {
        assertFalse(port().supportsClientGeneratedId(SyncEntityType.TASK))
        assertFalse(port().supportsClientGeneratedId(SyncEntityType.TASK_LIST))
    }

    @Test
    fun fetchTaskCombinesTheListAndTaskIdsAndExposesThePayload() {
        enqueue(okBody(TASK_BODY))

        val snapshot = runBlocking {
            port().fetch(ACCOUNT, SyncEntityType.TASK, "list-1|task-1")
        }

        requireNotNull(snapshot)
        assertEquals("list-1|task-1", snapshot.remoteId)
        assertEquals("etag-1", snapshot.remoteVersion)
        val payload = TaskPayloadCodec.decode(requireNotNull(snapshot.payloadJson))
        assertEquals("task-1", payload.id)
        assertEquals("list-1", payload.taskListId)
        assertEquals("Comprar pão", payload.title)
        assertEquals("Padaria", payload.notes)
        assertEquals("2026-12-03", payload.dueDate)
        assertEquals("NEEDS_ACTION", payload.status)
        assertFalse(payload.isDeleted)
    }

    @Test
    fun fetchTaskReturnsNullOnNotFound() {
        enqueue(MockResponse.Builder().code(404).build())

        val snapshot = runBlocking {
            port().fetch(ACCOUNT, SyncEntityType.TASK, "list-1|missing")
        }

        assertNull(snapshot)
    }

    @Test
    fun fetchTaskRejectsMalformedRemoteIdsWithoutCallingTheApi() {
        val snapshot = runBlocking {
            port().fetch(ACCOUNT, SyncEntityType.TASK, "not-a-composite-id")
        }

        assertNull(snapshot)
    }

    @Test
    fun fetchTaskListExposesATaskListPayload() {
        enqueue(
            okBody(
                """{"id":"list-1","title":"Trabalho","updated":"2026-12-02T12:00:00Z","etag":"etag-list"}""",
            ),
        )

        val snapshot = runBlocking {
            port().fetch(ACCOUNT, SyncEntityType.TASK_LIST, "list-1")
        }

        requireNotNull(snapshot)
        assertEquals("list-1", snapshot.remoteId)
        assertEquals("etag-list", snapshot.remoteVersion)
        val payload = TaskListPayloadCodec.decode(requireNotNull(snapshot.payloadJson))
        assertEquals("Trabalho", payload.title)
        assertEquals("list-1", payload.remoteId)
    }

    @Test
    fun createTaskPostsTheWritablePayloadAndReturnsTheCompositeId() {
        enqueue(okBody("""{"id":"task-9","etag":"etag-9","updated":"2026-12-02T12:00:00Z"}"""))

        val created = runBlocking {
            port().create(ACCOUNT, SyncEntityType.TASK, clientId = null, payloadJson = taskPayloadJson())
        }

        assertEquals("list-1|task-9", created.remoteId)
        assertEquals("etag-9", created.remoteVersion)
        val request = serverRule.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/lists/list-1/tasks", request.url.encodedPath)
        val body = requireNotNull(request.body).utf8()
        assertTrue(body.contains("\"title\":\"Comprar pão\""))
        assertTrue(body.contains("\"status\":\"needsAction\""))
        assertTrue(body.contains("\"due\":\"2026-12-03T00:00:00.000Z\""))
        assertFalse(body.contains("id"))
    }

    @Test
    fun createTaskWithoutAReturnedIdFailsTheOperation() {
        enqueue(okBody("{}"))

        val failure = remoteFailure {
            port().create(ACCOUNT, SyncEntityType.TASK, clientId = null, payloadJson = taskPayloadJson())
        }

        assertNull(failure.statusCode)
    }

    @Test
    fun createTaskListPostsTheTitle() {
        enqueue(okBody("""{"id":"list-9","etag":"etag-9"}"""))

        val created = runBlocking {
            port().create(
                ACCOUNT,
                SyncEntityType.TASK_LIST,
                clientId = null,
                payloadJson = TaskListPayloadCodec.encode(
                    TaskListPayload(
                        id = "list-local",
                        accountId = ACCOUNT,
                        title = "Trabalho",
                        updatedAt = NOW.toString(),
                    ),
                ),
            )
        }

        assertEquals("list-9", created.remoteId)
        val request = serverRule.server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/users/@me/lists", request.url.encodedPath)
        assertTrue(requireNotNull(request.body).utf8().contains("\"title\":\"Trabalho\""))
    }

    @Test
    fun updateTaskReplacesTheBodyAndReturnsTheNewVersion() {
        enqueue(okBody("""{"id":"task-1","etag":"etag-2"}"""))

        val updated = runBlocking {
            port().update(
                ACCOUNT,
                SyncEntityType.TASK,
                remoteId = "list-1|task-1",
                payloadJson = taskPayloadJson(),
                expectedVersion = "etag-1",
            )
        }

        assertEquals("list-1|task-1", updated.remoteId)
        assertEquals("etag-2", updated.remoteVersion)
        val request = serverRule.server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/lists/list-1/tasks/task-1", request.url.encodedPath)
        assertTrue(requireNotNull(request.body).utf8().contains("\"title\":\"Comprar pão\""))
    }

    @Test
    fun updateTaskListPatchesTheTitle() {
        enqueue(okBody("""{"id":"list-1","etag":"etag-2"}"""))

        val updated = runBlocking {
            port().update(
                ACCOUNT,
                SyncEntityType.TASK_LIST,
                remoteId = "list-1",
                payloadJson = TaskListPayloadCodec.encode(
                    TaskListPayload(
                        id = "list-1",
                        accountId = ACCOUNT,
                        title = "Pessoal",
                        updatedAt = NOW.toString(),
                    ),
                ),
                expectedVersion = null,
            )
        }

        assertEquals("etag-2", updated.remoteVersion)
        val request = serverRule.server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/users/@me/lists/list-1", request.url.encodedPath)
    }

    @Test
    fun deleteRemovesTasksAndLists() {
        enqueue(MockResponse.Builder().code(204).build())
        runBlocking { port().delete(ACCOUNT, SyncEntityType.TASK, "list-1|task-1", "etag-1") }
        val taskRequest = serverRule.server.takeRequest()
        assertEquals("DELETE", taskRequest.method)
        assertEquals("/lists/list-1/tasks/task-1", taskRequest.url.encodedPath)

        enqueue(MockResponse.Builder().code(204).build())
        runBlocking { port().delete(ACCOUNT, SyncEntityType.TASK_LIST, "list-1", null) }
        val listRequest = serverRule.server.takeRequest()
        assertEquals("DELETE", listRequest.method)
        assertEquals("/users/@me/lists/list-1", listRequest.url.encodedPath)
    }

    @Test
    fun findCreateCandidatesMatchesRecentRowsAndAsksOnlyForTheLookbackWindow() {
        enqueue(
            okBody(
                """
                {"items":[
                  {"id":"task-1","title":"Comprar pão","notes":"Padaria",
                   "due":"2026-12-03T00:00:00.000Z","updated":"2026-12-02T11:00:00Z"},
                  {"id":"task-2","title":"Outra coisa","updated":"2026-12-02T11:00:00Z"}
                ]}
                """.trimIndent(),
            ),
        )

        val candidates = runBlocking {
            port().findCreateCandidates(ACCOUNT, SyncEntityType.TASK, taskPayloadJson())
        }

        assertEquals(listOf("list-1|task-1"), candidates.map { it.remoteId })
        val request = serverRule.server.takeRequest().url
        assertEquals("/lists/list-1/tasks", request.encodedPath)
        assertEquals("false", request.queryParameter("showDeleted"))
        assertEquals("2026-12-02T11:00:00Z", request.queryParameter("updatedMin"))
        assertEquals(
            TasksEndpoints.TASKS_PAGE_SIZE.toString(),
            request.queryParameter("maxResults"),
        )
    }

    @Test
    fun findTaskListCreateCandidatesMatchesByTitle() {
        enqueue(
            okBody(
                """{"items":[{"id":"list-1","title":"Trabalho"},{"id":"list-2","title":"Pessoal"}]}""",
            ),
        )

        val candidates = runBlocking {
            port().findCreateCandidates(
                ACCOUNT,
                SyncEntityType.TASK_LIST,
                TaskListPayloadCodec.encode(
                    TaskListPayload(
                        id = "list-local",
                        accountId = ACCOUNT,
                        title = "Trabalho",
                        updatedAt = NOW.toString(),
                    ),
                ),
            )
        }

        assertEquals(listOf("list-1"), candidates.map { it.remoteId })
    }

    @Test
    fun httpFailuresSurfaceAsRemoteSyncExceptionsWithTheStatus() {
        enqueue(MockResponse.Builder().code(500).build())

        val failure = remoteFailure {
            port().fetch(ACCOUNT, SyncEntityType.TASK, "list-1|task-1")
        }

        assertEquals(500, failure.statusCode)
    }

    @Test
    fun malformedResponsesSurfaceAsRemoteSyncExceptions() {
        enqueue(okBody("not-json"))

        val failure = remoteFailure {
            port().fetch(ACCOUNT, SyncEntityType.TASK, "list-1|task-1")
        }

        assertNull(failure.statusCode)
    }

    @Test
    fun calendarEventsAreRejected() {
        val failure = runCatching {
            runBlocking { port().create(ACCOUNT, SyncEntityType.CALENDAR_EVENT, null, "{}") }
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun fetchTaskListReturnsNullWhenTheListVanished() {
        enqueue(MockResponse.Builder().code(404).build())

        val snapshot = runBlocking { port().fetch(ACCOUNT, SyncEntityType.TASK_LIST, "list-1") }

        assertNull(snapshot)
    }

    @Test
    fun updateRejectsMalformedTaskRemoteIds() {
        val failure = remoteFailure {
            port().update(ACCOUNT, SyncEntityType.TASK, "no-separator", taskPayloadJson(), null)
        }

        assertNull(failure.statusCode)
    }

    @Test
    fun deleteRejectsMalformedTaskRemoteIds() {
        val failure = remoteFailure {
            port().delete(ACCOUNT, SyncEntityType.TASK, "no-separator", null)
        }

        assertNull(failure.statusCode)
    }

    private fun port(): GoogleTasksRemotePort {
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), json)
            .create(serverRule.server.url("/").toString(), TasksApi::class.java)
        return GoogleTasksRemotePort(api = api, clock = clock, json = json)
    }

    private fun taskPayloadJson(): String = TaskPayloadCodec.encode(
        Task(
            id = "task-local",
            accountId = ACCOUNT,
            taskListId = "list-1",
            title = "Comprar pão",
            updatedAt = NOW,
            notes = "Padaria",
            dueDate = LocalDate.parse("2026-12-03"),
            status = TaskStatus.NEEDS_ACTION,
        ),
    )

    private fun remoteFailure(block: suspend () -> Unit): RemoteSyncException {
        val thrown = runCatching { runBlocking { block() } }.exceptionOrNull()
        if (thrown !is RemoteSyncException) error("expected a RemoteSyncException but was $thrown")
        return thrown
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

        const val TASK_BODY = """
            {"id":"task-1","title":"Comprar pão","notes":"Padaria",
             "status":"needsAction","due":"2026-12-03T00:00:00.000Z",
             "updated":"2026-12-02T11:00:00Z","etag":"etag-1"}
        """
    }
}
