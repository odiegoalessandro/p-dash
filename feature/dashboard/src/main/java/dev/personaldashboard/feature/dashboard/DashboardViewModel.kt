package dev.personaldashboard.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * View-model boundary for the dashboard: exposes persisted [UiPreferences] as state
 * and forwards user changes to the repository. Composables never touch storage.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferencesRepository: UiPreferencesRepository,
) : ViewModel() {
    val uiState: StateFlow<UiPreferences> = preferencesRepository.uiPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UiPreferences(),
        )

    fun toggleSection(section: DashboardSection) {
        val expanded = section !in uiState.value.expandedSections
        viewModelScope.launch {
            preferencesRepository.setSectionExpanded(section = section, expanded = expanded)
        }
    }

    fun moveSectionUp(section: DashboardSection) {
        viewModelScope.launch {
            preferencesRepository.moveSectionUp(section = section)
        }
    }

    fun moveSectionDown(section: DashboardSection) {
        viewModelScope.launch {
            preferencesRepository.moveSectionDown(section = section)
        }
    }
}
