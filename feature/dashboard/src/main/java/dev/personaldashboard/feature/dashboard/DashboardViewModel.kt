package dev.personaldashboard.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * View-model boundary for the dashboard: exposes persisted layout preferences
 * together with the read-only [SyncStatus] snapshot, and forwards user changes to
 * the repository. Composables never touch storage or the outbox.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferencesRepository: UiPreferencesRepository,
    syncStatusProvider: SyncStatusProvider,
) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> = combine(
        preferencesRepository.uiPreferences,
        syncStatusProvider.status,
    ) { preferences, syncStatus ->
        DashboardUiState(preferences = preferences, syncStatus = syncStatus)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardUiState(),
    )

    fun toggleSection(section: DashboardSection) {
        val expanded = section !in uiState.value.preferences.expandedSections
        viewModelScope.launch {
            preferencesRepository.setSectionExpanded(section = section, expanded = expanded)
        }
    }
}
