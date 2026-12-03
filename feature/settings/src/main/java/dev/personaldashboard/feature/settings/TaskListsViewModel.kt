package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.tasks.TasksListOption
import dev.personaldashboard.core.tasks.TasksListsResult
import dev.personaldashboard.core.tasks.repository.TasksIntegrationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Selected task lists, the per-account default and the one-shot remote catalog. */
data class TaskListsUiState(
    val hasAccount: Boolean = false,
    val selected: List<TasksListOption> = emptyList(),
    val defaultListId: String? = null,
    val available: List<TasksListOption> = emptyList(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
)

/**
 * Per-account task list selection. Selections are local writes that also queue
 * the outbox work, so they apply immediately and survive offline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskListsViewModel @Inject constructor(
    private val integration: TasksIntegrationRepository,
    authSession: GoogleAuthSession,
) : ViewModel() {

    private val accountId: StateFlow<String?> = authSession.activeAccount
        .map { account -> account?.subject }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = authSession.activeAccount.value?.subject,
        )

    private val available = MutableStateFlow<List<TasksListOption>>(emptyList())
    private val loaded = MutableStateFlow(false)
    private val loading = MutableStateFlow(false)

    private val auxiliary = combine(accountId, available, loaded, loading) { id, lists, isLoaded, isLoading ->
        AuxiliaryState(
            hasAccount = id != null,
            available = lists,
            loaded = isLoaded,
            loading = isLoading,
        )
    }

    private val selected: Flow<List<TasksListOption>> = accountId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else integration.observeSelectedLists(id)
    }
    private val defaultListId: Flow<String?> = accountId.flatMapLatest { id ->
        if (id == null) flowOf(null) else integration.observeDefaultListId(id)
    }

    val uiState: StateFlow<TaskListsUiState> = combine(selected, defaultListId, auxiliary) { lists, defaultId, aux ->
        TaskListsUiState(
            hasAccount = aux.hasAccount,
            selected = lists,
            defaultListId = defaultId,
            available = aux.available,
            loaded = aux.loaded,
            loading = aux.loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TaskListsUiState(hasAccount = accountId.value != null),
    )

    /** Fetches the remote catalog once; failures leave the previous selection intact. */
    fun loadLists() {
        val id = accountId.value ?: return
        if (loading.value) return
        viewModelScope.launch {
            loading.value = true
            try {
                val result = runCatching { integration.availableLists(id) }.getOrNull()
                if (result is TasksListsResult.Success) available.value = result.lists
            } finally {
                loaded.value = true
                loading.value = false
            }
        }
    }

    fun toggleSelection(option: TasksListOption, selected: Boolean) {
        val id = accountId.value ?: return
        viewModelScope.launch {
            if (selected) {
                integration.unselectList(id, option.taskListId)
            } else {
                integration.selectList(id, option)
            }
        }
    }

    fun setDefault(option: TasksListOption) {
        val id = accountId.value ?: return
        viewModelScope.launch { integration.setDefaultList(id, option.taskListId) }
    }

    private data class AuxiliaryState(
        val hasAccount: Boolean,
        val available: List<TasksListOption>,
        val loaded: Boolean,
        val loading: Boolean,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
