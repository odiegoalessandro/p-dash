package dev.personaldashboard.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.database.repository.TaskUpdate
import dev.personaldashboard.core.database.repository.TasksRepository
import dev.personaldashboard.core.model.Task
import dev.personaldashboard.core.tasks.TasksFailure
import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.TasksRefreshStatus
import dev.personaldashboard.core.tasks.repository.TasksIntegrationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Combines the Room-first task streams with the selected/default list and the
 * transient UI slices. Mutations go through `TasksRepository`, which queues an
 * outbox operation in the same transaction, so the list stays usable offline;
 * the remote pull is delegated to the integration repository.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: TasksRepository,
    private val integration: TasksIntegrationRepository,
    private val authSession: GoogleAuthSession,
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())
    private val pickerState = MutableStateFlow(PickerState())
    private val editorState = MutableStateFlow<TaskEditorUi?>(null)
    private val savingState = MutableStateFlow(false)
    private val chosenList = MutableStateFlow<String?>(null)

    private val transient: Flow<TransientState> = combine(
        refreshState,
        pickerState,
        editorState,
        savingState,
    ) { refresh, picker, editor, saving ->
        TransientState(refresh = refresh, picker = picker, editor = editor, saving = saving)
    }

    val uiState: StateFlow<TasksUiState> = authSession.activeAccount
        .map { it?.subject }
        .flatMapLatest { accountId ->
            if (accountId == null) {
                flowOf(TasksUiState(loading = false))
            } else {
                observeAccount(accountId)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = TasksUiState(),
        )

    init {
        viewModelScope.launch {
            val account = authSession.activeAccount.filterNotNull().first()
            refreshAccount(account.subject)
        }
    }

    private fun observeAccount(accountId: String): Flow<TasksUiState> =
        combine(
            integration.observeSelectedLists(accountId),
            integration.observeDefaultListId(accountId),
            chosenList,
        ) { lists, defaultListId, chosen ->
            ListSelection(
                lists = lists,
                defaultListId = defaultListId,
                listId = TasksUiMapper.resolveListId(lists, defaultListId, chosen),
            )
        }.flatMapLatest { selection ->
            val listId = selection.listId
            val tasksFlow = if (listId == null) {
                flowOf(emptyList<Task>())
            } else {
                repository.observeTasks(accountId, listId)
            }
            combine(
                tasksFlow,
                integration.observePendingTaskIds(accountId),
                repository.observePendingOperationCount(accountId),
                transient,
            ) { tasks, pendingIds, pendingCount, state ->
                TasksUiMapper.toUiState(
                    accountId = accountId,
                    selection = selection,
                    tasks = tasks,
                    pending = PendingState(ids = pendingIds, count = pendingCount),
                    transient = state,
                )
            }
        }

    fun selectList(taskListId: String) {
        chosenList.value = taskListId
    }

    fun refresh() {
        val accountId = uiState.value.accountId ?: return
        refreshAccount(accountId)
    }

    private fun refreshAccount(accountId: String) {
        if (refreshState.value.refreshing) return
        refreshState.value = refreshState.value.copy(refreshing = true, failure = null)
        viewModelScope.launch {
            val failure = runCatching { integration.refresh(accountId) }.fold(
                onSuccess = { result ->
                    when (result.status) {
                        TasksRefreshStatus.SUCCESS, TasksRefreshStatus.NO_SELECTION -> null
                        TasksRefreshStatus.PARTIAL, TasksRefreshStatus.FAILED ->
                            result.failures.firstOrNull()?.failure ?: TasksFailure.Unexpected(null)
                    }
                },
                onFailure = { TasksFailure.Unexpected(null) },
            )
            refreshState.value = RefreshState(failure = failure)
        }
    }

    fun toggleCompleted(task: TaskUi) {
        val accountId = uiState.value.accountId ?: return
        viewModelScope.launch {
            repository.setTaskCompleted(accountId, task.id, !task.completed)
        }
    }

    fun deleteTask(task: TaskUi) {
        val accountId = uiState.value.accountId ?: return
        viewModelScope.launch {
            repository.deleteTask(accountId, task.id)
        }
    }

    fun openEditor(task: TaskUi? = null) {
        editorState.value = if (task == null) {
            TaskEditorUi()
        } else {
            TaskEditorUi(
                taskId = task.id,
                title = task.title,
                notes = task.notes.orEmpty(),
                dueDateText = task.dueLabel.orEmpty(),
            )
        }
    }

    fun updateEditor(editor: TaskEditorUi) {
        editorState.value = editor
    }

    fun dismissEditor() {
        editorState.value = null
    }

    fun submitEditor(editor: TaskEditorUi? = null) {
        val current = editor ?: editorState.value ?: return
        val title = current.title.trim()
        val accountId = uiState.value.accountId
        val listId = uiState.value.selectedListId
        val target = if (accountId != null && listId != null && title.isNotEmpty()) {
            accountId to listId
        } else {
            null
        }
        val dueText = current.dueDateText.trim()
        val dueDate = if (dueText.isEmpty()) null else TasksUiMapper.parseDate(dueText)
        val invalidDueDate = dueText.isNotEmpty() && dueDate == null
        if (target != null && invalidDueDate) {
            editorState.value = current.copy(invalidDueDate = true)
        }
        if (target == null || invalidDueDate) return
        val (targetAccountId, targetListId) = target
        val notes = current.notes.trim().ifEmpty { null }
        val taskId = current.taskId
        savingState.value = true
        viewModelScope.launch {
            runCatching {
                if (taskId == null) {
                    repository.createTask(targetAccountId, targetListId, title, notes, dueDate)
                } else {
                    repository.updateTask(
                        accountId = targetAccountId,
                        taskId = taskId,
                        update = TaskUpdate(title = title, notes = notes, dueDate = dueDate),
                    )
                }
            }
            savingState.value = false
            editorState.value = null
        }
    }

    fun setListPickerOpen(open: Boolean) {
        pickerState.value = pickerState.value.copy(open = open)
        if (!open || pickerState.value.loading) return
        val accountId = uiState.value.accountId ?: return
        pickerState.value = pickerState.value.copy(loading = true, failure = null)
        viewModelScope.launch {
            val state = when (val result = integration.availableLists(accountId)) {
                is TasksListsResult.Success ->
                    pickerState.value.copy(loading = false, failure = null, available = result.lists)
                is TasksListsResult.Failure ->
                    pickerState.value.copy(loading = false, failure = result.failure)
            }
            pickerState.value = state
        }
    }

    fun toggleListSelection(option: TasksListOption) {
        val accountId = uiState.value.accountId ?: return
        val selected = uiState.value.lists.any { it.id == option.taskListId }
        viewModelScope.launch {
            if (selected) {
                integration.unselectList(accountId, option.taskListId)
            } else {
                integration.selectList(accountId, option)
            }
        }
    }

    fun setDefaultList(taskListId: String) {
        val accountId = uiState.value.accountId ?: return
        viewModelScope.launch {
            integration.setDefaultList(accountId, taskListId)
        }
    }
}
