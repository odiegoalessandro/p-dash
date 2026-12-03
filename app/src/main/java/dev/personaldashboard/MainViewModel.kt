package dev.personaldashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Hosts the app-level theme preference so the activity can wrap its content in
 * [dev.personaldashboard.core.designsystem.theme.PDashTheme] with the persisted mode.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: UiPreferencesRepository,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = preferencesRepository.uiPreferences
        .map { preferences -> preferences.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeMode.DARK,
        )
}
