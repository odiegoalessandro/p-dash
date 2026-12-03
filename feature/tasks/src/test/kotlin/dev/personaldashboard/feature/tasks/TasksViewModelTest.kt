package dev.personaldashboard.feature.tasks

import android.app.Activity
import android.content.Intent
import dev.personaldashboard.core.authentication.AccountIdentityException
import dev.personaldashboard.core.authentication.AccountIdentityFailure
import dev.personaldashboard.core.authentication.AccountInfoSource
import dev.personaldashboard.core.authentication.AuthorizationOutcome
import dev.personaldashboard.core.authentication.GoogleAccount
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.authentication.GoogleAuthorizer
import dev.personaldashboard.core.authentication.InMemoryActiveAccountStore
import dev.personaldashboard.core.database.repository.TaskUpdate
import dev.personaldashboard.core.database.repository.TasksRepository
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.model.TaskList
import dev.personaldashboard.core.model.TaskStatus
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListFailure
import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.TasksRefreshResult
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.repository.TasksIntegrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
internal class TasksViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun withoutAnAccountItShowsTheConnectStateAndSkipsTheRefresh() {
        val integration = FakeIntegration()

        val state = viewModel(integration = integration, account = null).uiState.value

        assertFalse(state.loading)
        assertNull(state.accountId)
        assertEquals(0, integration.refreshCount)
    }

    @Test
    fun combinesTheSelectionTheTasksAndThePendingSlices() {
        val repository = FakeTasksRepository(
            tasks = listOf(
                task(id = "t1", title = "Comprar pão", dueDate = LocalDate.parse("2026-12-03")),
                task(id = "t2", title = "Pagar contas", completed = true),
            ),
            pendingCount = 3,
        )
        val integration = FakeIntegration(
            lists = listOf(
                TasksListOption("list-a", "Inbox"),
                TasksListOption("list-b", "Trabalho"),
            ),
            defaultListId = "list-b",
            pendingIds = setOf("t1"),
        )

        val state = viewModel(repository = repository, integration = integration).uiState.value

        assertFalse(state.loading)
        assertEquals(ACCOUNT, state.accountId)
        assertEquals(listOf("list-a", "list-b"), state.lists.map { it.id })
        assertEquals(listOf(false, true), state.lists.map { it.isDefault })
        assertEquals("list-b", state.selectedListId)
        assertEquals(listOf("t1", "t2"), state.tasks.map { it.id })
        assertEquals("2026-12-03", state.tasks[0].dueLabel)
        assertTrue(state.tasks[0].pending)
        assertFalse(state.tasks[1].pending)
        assertTrue(state.tasks[1].completed)
        assertEquals(3, state.pendingCount)
    }

    @Test
    fun selectingAListSwitchesTheObservedTasksAndUnknownListsFallBack() {
        val repository = FakeTasksRepository()
        val integration = FakeIntegration(
            lists = listOf(
                TasksListOption("list-a", "Inbox"),
                TasksListOption("list-b", "Trabalho"),
            ),
            defaultListId = "list-a",
        )
        val viewModel = viewModel(repository = repository, integration = integration)

        viewModel.selectList("list-b")

        assertEquals("list-b", viewModel.uiState.value.selectedListId)
        assertEquals(listOf("list-a", "list-b"), repository.observedLists)

        viewModel.selectList("missing")

        assertEquals("list-a", viewModel.uiState.value.selectedListId)
    }

    @Test
    fun togglesCompletionAndDeletesThroughTheRepository() {
        val repository = FakeTasksRepository()
        val viewModel = viewModel(repository = repository)

        viewModel.toggleCompleted(taskUi(id = "t1", completed = false))
        viewModel.deleteTask(taskUi(id = "t2"))

        assertEquals("t1" to true, repository.completedChanges)
        assertEquals(listOf("t2"), repository.deleted)
    }

    @Test
    fun creatingATaskClosesTheEditorAndPersistsTheTrimmedValues() {
        val repository = FakeTasksRepository()
        val viewModel = viewModel(repository = repository)

        viewModel.openEditor()
        assertTrue(viewModel.uiState.value.editor?.isNew == true)

        viewModel.updateEditor(
            requireNotNull(viewModel.uiState.value.editor).copy(
                title = "  Nova tarefa  ",
                notes = "  notas  ",
                dueDateText = "2026-12-10",
            ),
        )
        viewModel.submitEditor()

        assertNull(viewModel.uiState.value.editor)
        assertFalse(viewModel.uiState.value.saving)
        assertEquals(
            CreatedTask("Nova tarefa", "notas", LocalDate.parse("2026-12-10")),
            repository.created,
        )
    }

    @Test
    fun anInvalidDueDateKeepsTheEditorOpenWithAnError() {
        val repository = FakeTasksRepository()
        val viewModel = viewModel(repository = repository)

        viewModel.openEditor()
        viewModel.updateEditor(
            requireNotNull(viewModel.uiState.value.editor).copy(
                title = "Nova",
                dueDateText = "31/12/2026",
            ),
        )
        viewModel.submitEditor()

        assertTrue(viewModel.uiState.value.editor?.invalidDueDate == true)
        assertNull(repository.created)
    }

    @Test
    fun blankTitlesAreNotSubmitted() {
        val repository = FakeTasksRepository()
        val viewModel = viewModel(repository = repository)

        viewModel.openEditor()
        viewModel.updateEditor(requireNotNull(viewModel.uiState.value.editor).copy(title = "   "))
        viewModel.submitEditor()

        assertNull(repository.created)
        assertNullableEditor(viewModel.uiState.value.editor)
    }

    @Test
    fun editingAnExistingTaskUpdatesItWithTheParsedFields() {
        val repository = FakeTasksRepository()
        val viewModel = viewModel(repository = repository)
        val existing = taskUi(id = "t1", title = "Antiga", notes = "velho", dueLabel = "2026-12-01")

        viewModel.openEditor(existing)
        assertEquals("t1", viewModel.uiState.value.editor?.taskId)
        assertEquals("Antiga", viewModel.uiState.value.editor?.title)

        viewModel.updateEditor(
            requireNotNull(viewModel.uiState.value.editor).copy(title = "Nova", dueDateText = ""),
        )
        viewModel.submitEditor()

        assertEquals(
            UpdatedTask("t1", TaskUpdate(title = "Nova", notes = "velho", dueDate = null)),
            repository.updated,
        )
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun refreshFailuresAreExposedOnTheState() {
        val integration = FakeIntegration(
            refreshResult = TasksRefreshResult(
                status = TasksRefreshStatus.PARTIAL,
                refreshedAt = NOW,
                listsRefreshed = 1,
                failures = listOf(TasksListFailure("list-a", TasksFailure.RateLimited(1_000))),
            ),
        )

        val state = viewModel(integration = integration).uiState.value

        assertEquals(TasksFailure.RateLimited(1_000), state.failure)
        assertFalse(state.refreshing)
    }

    @Test
    fun aSuccessfulRefreshClearsThePreviousFailure() {
        val integration = FakeIntegration(
            refreshResult = TasksRefreshResult(
                status = TasksRefreshStatus.FAILED,
                refreshedAt = NOW,
                failures = listOf(TasksListFailure("list-a", TasksFailure.NetworkUnavailable)),
            ),
        )
        val viewModel = viewModel(integration = integration)
        assertEquals(TasksFailure.NetworkUnavailable, viewModel.uiState.value.failure)

        integration.refreshResult = TasksRefreshResult(TasksRefreshStatus.SUCCESS, NOW)
        viewModel.refresh()

        assertNull(viewModel.uiState.value.failure)
        assertEquals(2, integration.refreshCount)
    }

    @Test
    fun unexpectedRefreshExceptionsBecomeUnexpectedFailures() {
        val integration = FakeIntegration(throwOnRefresh = true)

        val state = viewModel(integration = integration).uiState.value

        assertEquals(TasksFailure.Unexpected(null), state.failure)
    }

    @Test
    fun openingThePickerLoadsTheAvailableLists() {
        val integration = FakeIntegration(
            available = TasksListsResult.Success(listOf(TasksListOption("list-c", "Projetos"))),
        )
        val viewModel = viewModel(integration = integration)

        viewModel.setListPickerOpen(true)

        val state = viewModel.uiState.value
        assertTrue(state.listPickerOpen)
        assertEquals(1, integration.availableCount)
        assertEquals(listOf("list-c"), state.availableLists.map { it.taskListId })
        assertFalse(state.loadingAvailableLists)
    }

    @Test
    fun pickerFailuresAreExposedSeparatelyFromTheRefresh() {
        val integration = FakeIntegration(
            available = TasksListsResult.Failure(TasksFailure.NetworkUnavailable),
        )
        val viewModel = viewModel(integration = integration)

        viewModel.setListPickerOpen(true)

        assertEquals(TasksFailure.NetworkUnavailable, viewModel.uiState.value.availableListsFailure)
        assertNull(viewModel.uiState.value.failure)
    }

    @Test
    fun togglingAListSelectsOrUnselectsItAndDefaultListIsPersisted() {
        val integration = FakeIntegration(
            lists = listOf(TasksListOption("list-a", "Inbox")),
        )
        val viewModel = viewModel(integration = integration)

        viewModel.toggleListSelection(TasksListOption("list-a", "Inbox"))
        viewModel.toggleListSelection(TasksListOption("list-c", "Projetos"))
        viewModel.setDefaultList("list-c")

        assertEquals(listOf("list-a"), integration.unselected)
        assertEquals(listOf("list-c"), integration.selected)
        assertEquals("list-c", integration.persistedDefault)
    }

    private fun viewModel(
        repository: FakeTasksRepository = FakeTasksRepository(),
        integration: FakeIntegration = FakeIntegration(lists = listOf(INBOX)),
        account: GoogleAccount? = GoogleAccount(subject = ACCOUNT),
    ): TasksViewModel = TasksViewModel(repository, integration, session(account))

    private fun session(account: GoogleAccount?): GoogleAuthSession {
        val store = InMemoryActiveAccountStore()
        account?.let(store::save)
        return GoogleAuthSession(FakeAuthorizer(), FakeAccountInfoSource(account), store)
    }

    private fun task(
        id: String,
        title: String = "Tarefa",
        notes: String? = null,
        dueDate: LocalDate? = null,
        completed: Boolean = false,
    ): Task = Task(
        id = id,
        accountId = ACCOUNT,
        taskListId = "list-a",
        title = title,
        updatedAt = NOW,
        notes = notes,
        dueDate = dueDate,
        status = if (completed) TaskStatus.COMPLETED else TaskStatus.NEEDS_ACTION,
        remoteId = "list-a|remote-$id",
    )

    private fun taskUi(
        id: String,
        title: String = "Tarefa",
        notes: String? = null,
        dueLabel: String? = null,
        completed: Boolean = false,
    ): TaskUi = TaskUi(
        id = id,
        title = title,
        notes = notes,
        dueLabel = dueLabel,
        completed = completed,
        pending = false,
    )

    private fun assertNullableEditor(editor: TaskEditorUi?) {
        assertEquals(TaskEditorUi(taskId = null, title = "   "), editor)
    }

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")
        val INBOX = TasksListOption("list-a", "Inbox")
    }
}

private data class CreatedTask(val title: String, val notes: String?, val dueDate: LocalDate?)

private data class UpdatedTask(val taskId: String, val update: TaskUpdate)

private class FakeTasksRepository(
    tasks: List<Task> = emptyList(),
    private val pendingCount: Int = 0,
) : TasksRepository {
    private val tasks = MutableStateFlow(tasks)

    val observedLists = mutableListOf<String>()
    var created: CreatedTask? = null
        private set
    var updated: UpdatedTask? = null
        private set
    var completedChanges: Pair<String, Boolean>? = null
        private set
    val deleted = mutableListOf<String>()

    override fun observeTaskLists(accountId: String): Flow<List<TaskList>> = flowOf(emptyList())

    override fun observeTasks(accountId: String, taskListId: String): Flow<List<Task>> {
        observedLists += taskListId
        return tasks
    }

    override fun observeActiveTaskCount(accountId: String): Flow<Int> = flowOf(0)

    override fun observePendingOperationCount(accountId: String): Flow<Int> = flowOf(pendingCount)

    override suspend fun createTask(
        accountId: String,
        taskListId: String,
        title: String,
        notes: String?,
        dueDate: LocalDate?,
    ): Task {
        created = CreatedTask(title, notes, dueDate)
        return Task(
            id = "local-new",
            accountId = accountId,
            taskListId = taskListId,
            title = title,
            updatedAt = Instant.EPOCH,
            notes = notes,
            dueDate = dueDate,
        )
    }

    override suspend fun updateTask(accountId: String, taskId: String, update: TaskUpdate): Task? {
        updated = UpdatedTask(taskId, update)
        return null
    }

    override suspend fun setTaskCompleted(
        accountId: String,
        taskId: String,
        completed: Boolean,
    ): Task? {
        completedChanges = taskId to completed
        return null
    }

    override suspend fun deleteTask(accountId: String, taskId: String) {
        deleted += taskId
    }
}

private class FakeIntegration(
    lists: List<TasksListOption> = emptyList(),
    defaultListId: String? = null,
    pendingIds: Set<String> = emptySet(),
    var available: TasksListsResult = TasksListsResult.Success(emptyList()),
    var refreshResult: TasksRefreshResult = TasksRefreshResult(TasksRefreshStatus.SUCCESS, Instant.EPOCH),
    private val throwOnRefresh: Boolean = false,
) : TasksIntegrationRepository {
    val lists = MutableStateFlow(lists)
    private val defaultListId = MutableStateFlow(defaultListId)
    private val pendingIds = MutableStateFlow(pendingIds)

    var refreshCount: Int = 0
        private set
    var availableCount: Int = 0
        private set
    val selected = mutableListOf<String>()
    val unselected = mutableListOf<String>()
    var persistedDefault: String? = null
        private set

    override fun observeSelectedLists(accountId: String): Flow<List<TasksListOption>> = lists

    override fun observeDefaultListId(accountId: String): Flow<String?> = defaultListId

    override fun observePendingTaskIds(accountId: String): Flow<Set<String>> = pendingIds

    override suspend fun availableLists(accountId: String): TasksListsResult {
        availableCount++
        return available
    }

    override suspend fun selectList(accountId: String, list: TasksListOption) {
        selected += list.taskListId
    }

    override suspend fun unselectList(accountId: String, taskListId: String) {
        unselected += taskListId
    }

    override suspend fun setDefaultList(accountId: String, taskListId: String) {
        persistedDefault = taskListId
        defaultListId.value = taskListId
    }

    override suspend fun refresh(accountId: String): TasksRefreshResult {
        refreshCount++
        if (throwOnRefresh) error("refresh failed")
        return refreshResult
    }
}

private class FakeAuthorizer : GoogleAuthorizer {
    override suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): AuthorizationOutcome = AuthorizationOutcome.Denied

    override suspend fun consentResult(
        activity: Activity,
        consentIntent: Intent,
    ): AuthorizationOutcome = AuthorizationOutcome.Denied

    override suspend fun clearToken(accessToken: String): Boolean = true

    override suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean = true
}

private class FakeAccountInfoSource(private val account: GoogleAccount?) : AccountInfoSource {
    override suspend fun fetchAccount(accessToken: String): GoogleAccount =
        account ?: throw AccountIdentityException(AccountIdentityFailure.MISSING_SUBJECT)
}
