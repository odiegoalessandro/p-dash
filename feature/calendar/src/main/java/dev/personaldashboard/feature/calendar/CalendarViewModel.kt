package dev.personaldashboard.feature.calendar

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.ActiveAccountStore
import dev.personaldashboard.core.calendar.CalendarEventDraft
import dev.personaldashboard.core.calendar.CalendarFailure
import dev.personaldashboard.core.calendar.CalendarRefreshOutcome
import dev.personaldashboard.core.calendar.CalendarRepository
import dev.personaldashboard.core.calendar.CalendarSummary
import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/**
 * State boundary for the calendar section. Room flows provide the window and sync
 * badges; the view model adds refresh state, the calendar picker and the create/edit
 * form. Composables never touch the repository.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: CalendarRepository,
    private val accountStore: ActiveAccountStore,
    private val clock: Clock,
) : ViewModel() {

    private val account = MutableStateFlow<String?>(null)
    private val hasAccount = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val isLoadingCalendars = MutableStateFlow(false)
    private val hasLoadedCalendars = MutableStateFlow(false)
    private val availableCalendars = MutableStateFlow<List<CalendarSummary>>(emptyList())
    private val error = MutableStateFlow<CalendarUiError?>(null)
    private val editor = MutableStateFlow<CalendarEditorState?>(null)

    private val zone: ZoneId = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now(clock.withZone(zone))
    private val windowFrom: Instant = today.minusDays(WINDOW_DAYS_PAST).atStartOfDay(zone).toInstant()
    private val windowUntil: Instant = today.plusDays(WINDOW_DAYS_FUTURE + 1)
        .atStartOfDay(zone)
        .toInstant()

    private val selectedCalendars: Flow<List<SelectedCalendar>> = account.flatMapLatest { accountId ->
        if (accountId == null) flowOf(emptyList()) else repository.observeSelectedCalendars(accountId)
    }

    private val windowEvents: Flow<List<CalendarEvent>> = account.flatMapLatest { accountId ->
        if (accountId == null) {
            flowOf(emptyList())
        } else {
            repository.observeWindow(accountId, windowFrom, windowUntil)
        }
    }

    private val syncStatuses: Flow<Map<String, CalendarSyncStatus>> =
        account.flatMapLatest { accountId ->
            if (accountId == null) flowOf(emptyMap()) else repository.observeSyncStatuses(accountId)
        }

    private val auxiliary: Flow<CalendarUiState> = combine(
        isRefreshing,
        isLoadingCalendars,
        hasLoadedCalendars,
        availableCalendars,
        error,
    ) { refreshing, loadingCalendars, loadedCalendars, calendars, currentError ->
        CalendarUiState(
            isRefreshing = refreshing,
            isLoadingCalendars = loadingCalendars,
            hasLoadedCalendars = loadedCalendars,
            availableCalendars = calendars,
            error = currentError,
        )
    }.combine(editor) { state, currentEditor -> state.copy(editor = currentEditor) }

    val uiState: StateFlow<CalendarUiState> = combine(
        windowEvents,
        selectedCalendars,
        syncStatuses,
        auxiliary,
    ) { events, calendars, statuses, base ->
        base.copy(
            hasAccount = hasAccount.value,
            selectedCalendars = calendars,
            days = CalendarWindowMapper.build(
                events = events,
                calendarLabels = calendars.associate { it.calendarId to it.summary },
                statuses = statuses,
                window = CalendarWindow(
                    from = today,
                    dayCount = VISIBLE_DAYS,
                    zone = zone,
                    locale = Locale.getDefault(),
                ),
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CalendarUiState(),
    )

    init {
        viewModelScope.launch {
            val accountId = accountStore.load()?.subject
            hasAccount.value = accountId != null
            account.value = accountId
        }
    }

    fun refresh() {
        val accountId = account.value ?: return
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            error.value = null
            try {
                val result = repository.refresh(accountId)
                error.value = result.failures.firstOrNull()?.toUiError()
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                error.value = CalendarUiError.UNKNOWN
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun loadCalendars() {
        val accountId = account.value ?: return
        if (isLoadingCalendars.value) return
        viewModelScope.launch {
            isLoadingCalendars.value = true
            try {
                val result = repository.availableCalendars(accountId)
                availableCalendars.value = result.calendars
                error.value = result.failure?.toUiError()
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                error.value = CalendarUiError.UNKNOWN
            } finally {
                hasLoadedCalendars.value = true
                isLoadingCalendars.value = false
            }
        }
    }

    fun toggleCalendar(calendar: CalendarSummary, selected: Boolean) {
        val accountId = account.value ?: return
        viewModelScope.launch {
            try {
                if (selected) {
                    repository.selectCalendar(accountId, calendar.calendarId, calendar.summary)
                } else {
                    repository.deselectCalendar(accountId, calendar.calendarId)
                }
                if (selected) {
                    val result = repository.refresh(accountId)
                    if (result.outcome == CalendarRefreshOutcome.FAILED) {
                        error.value = result.failures.firstOrNull()?.toUiError()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                error.value = CalendarUiError.UNKNOWN
            }
        }
    }

    fun openCreate() {
        val calendars = uiState.value.selectedCalendars
        val (start, end) = CalendarEditorMapper.defaultWindow(clock, zone)
        editor.value = CalendarEditorState(
            calendarOptions = calendars,
            calendarId = calendars.firstOrNull()?.calendarId.orEmpty(),
            start = start,
            end = end,
            timeZone = zone.id,
        )
    }

    fun openEdit(event: CalendarEvent) {
        val eventZone = runCatching { ZoneId.of(event.timeZone) }.getOrDefault(zone)
        editor.value = CalendarEditorState(
            eventId = event.id,
            calendarId = event.calendarId,
            calendarOptions = uiState.value.selectedCalendars,
            summary = event.summary,
            description = event.description.orEmpty(),
            start = CalendarEditorMapper.format(event.startAt, eventZone),
            end = CalendarEditorMapper.format(event.endAt, eventZone),
            timeZone = event.timeZone.ifBlank { eventZone.id },
            reminderMinutes = event.reminderMinutes?.toString().orEmpty(),
        )
    }

    fun updateEditor(transform: (CalendarEditorState) -> CalendarEditorState) {
        editor.update { current -> current?.let(transform) }
    }

    fun saveEditor() {
        val current = editor.value
        val accountId = account.value
        if (current == null || accountId == null) return
        when (val outcome = CalendarEditorMapper.draftOf(current)) {
            is CalendarEditorResult.Invalid -> editor.update { it?.copy(error = outcome.error) }
            is CalendarEditorResult.Valid -> persistEditor(accountId, current, outcome.draft)
        }
    }

    fun deleteEvent() {
        val eventId = editor.value?.eventId ?: return
        val accountId = account.value ?: return
        viewModelScope.launch {
            try {
                repository.deleteEvent(accountId, eventId)
                editor.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                editor.update { it?.copy(error = CalendarEditorError.SAVE_FAILED) }
            }
        }
    }

    fun dismissEditor() {
        editor.value = null
    }

    private fun persistEditor(
        accountId: String,
        current: CalendarEditorState,
        draft: CalendarEventDraft,
    ) {
        viewModelScope.launch {
            editor.update { it?.copy(isSaving = true, error = null) }
            val saved = try {
                if (current.eventId == null) {
                    repository.createEvent(accountId, current.calendarId, draft)
                } else {
                    repository.updateEvent(accountId, current.eventId, draft)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                null
            }
            if (saved == null) {
                editor.update { it?.copy(isSaving = false, error = CalendarEditorError.SAVE_FAILED) }
            } else {
                editor.value = null
            }
        }
    }

    private fun CalendarFailure.toUiError(): CalendarUiError = when (this) {
        is CalendarFailure.NetworkUnavailable -> CalendarUiError.NETWORK
        is CalendarFailure.Unauthorized -> CalendarUiError.UNAUTHORIZED
        is CalendarFailure.Forbidden, is CalendarFailure.QuotaExceeded -> CalendarUiError.FORBIDDEN
        is CalendarFailure.RateLimited, is CalendarFailure.ServerError -> CalendarUiError.SERVER
        else -> CalendarUiError.UNKNOWN
    }

    private companion object {
        const val VISIBLE_DAYS = 7
        const val WINDOW_DAYS_PAST = 7L
        const val WINDOW_DAYS_FUTURE = 30L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
