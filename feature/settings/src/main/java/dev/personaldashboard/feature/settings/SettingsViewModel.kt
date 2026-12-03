package dev.personaldashboard.feature.settings

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.notifications.permission.NotificationPermissionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Settings chrome view model: theme, dashboard layout and the notification
 * permission state. Feature-specific settings have their own view models so
 * each stays small and owns a single concern.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UiPreferencesRepository,
    private val permissionManager: NotificationPermissionManager,
) : ViewModel() {

    private val permissionTick = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.uiPreferences,
        permissionManager.permanentlyDenied,
        permissionTick,
    ) { preferences, denied, _ -> preferences.toUiState(denied) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState(),
        )

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferencesRepository.setThemeMode(mode)
    }

    fun toggleSection(section: DashboardSection) = viewModelScope.launch {
        val expanded = section !in uiState.value.expandedSections
        preferencesRepository.setSectionExpanded(section = section, expanded = expanded)
    }

    fun moveSectionUp(section: DashboardSection) = viewModelScope.launch {
        preferencesRepository.moveSectionUp(section = section)
    }

    fun moveSectionDown(section: DashboardSection) = viewModelScope.launch {
        preferencesRepository.moveSectionDown(section = section)
    }

    fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) =
        viewModelScope.launch {
            permissionManager.recordPermissionResult(granted, shouldShowRationale)
            refreshPermissionState()
        }

    /** Re-reads the synchronous permission checks after the system dialog or a return from settings. */
    fun refreshPermissionState() {
        permissionTick.update { it + 1 }
    }

    fun isRuntimePermissionRequired(): Boolean = permissionManager.isRuntimePermissionRequired()

    fun notificationSettingsIntent(): Intent = permissionManager.notificationSettingsIntent()

    private fun UiPreferences.toUiState(permanentlyDenied: Boolean): SettingsUiState = SettingsUiState(
        themeMode = themeMode,
        sectionOrder = sectionOrder,
        expandedSections = expandedSections,
        notificationRequired = permissionManager.isRuntimePermissionRequired(),
        notificationsEnabled = permissionManager.canPostNotifications(),
        notificationsPermanentlyDenied = permanentlyDenied,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
