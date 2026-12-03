package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.calendar.CalendarRepository
import dev.personaldashboard.core.calendar.CalendarSummary
import dev.personaldashboard.core.model.SelectedCalendar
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

/** Selected calendars and the remote catalog used to add more. */
data class CalendarsUiState(
    val hasAccount: Boolean = false,
    val selected: List<SelectedCalendar> = emptyList(),
    val available: List<CalendarSummary> = emptyList(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
)

/** Per-account calendar selection; changes apply locally and sync via the outbox. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarsViewModel @Inject constructor(
    private val repository: CalendarRepository,
    authSession: GoogleAuthSession,
) : ViewModel() {

    private val accountId: StateFlow<String?> = authSession.activeAccount
        .map { account -> account?.subject }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = authSession.activeAccount.value?.subject,
        )

    private val available = MutableStateFlow<List<CalendarSummary>>(emptyList())
    private val loaded = MutableStateFlow(false)
    private val loading = MutableStateFlow(false)

    private val selected: Flow<List<SelectedCalendar>> = accountId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeSelectedCalendars(id)
    }

    private val auxiliary = combine(accountId, available, loaded, loading) { id, calendars, isLoaded, isLoading ->
        CalendarsUiState(
            hasAccount = id != null,
            available = calendars,
            loaded = isLoaded,
            loading = isLoading,
        )
    }

    val uiState: StateFlow<CalendarsUiState> = combine(selected, auxiliary) { calendars, aux ->
        aux.copy(selected = calendars)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CalendarsUiState(hasAccount = accountId.value != null),
    )

    /** Fetches the calendar list; a failure keeps whatever is already selected. */
    fun loadCalendars() {
        val id = accountId.value ?: return
        if (loading.value) return
        viewModelScope.launch {
            loading.value = true
            try {
                val result = runCatching { repository.availableCalendars(id) }.getOrNull()
                if (result != null) available.value = result.calendars
            } finally {
                loaded.value = true
                loading.value = false
            }
        }
    }

    fun toggleCalendar(calendar: CalendarSummary, selected: Boolean) {
        val id = accountId.value ?: return
        viewModelScope.launch {
            if (selected) {
                repository.selectCalendar(id, calendar.calendarId, calendar.summary)
            } else {
                repository.deselectCalendar(id, calendar.calendarId)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
