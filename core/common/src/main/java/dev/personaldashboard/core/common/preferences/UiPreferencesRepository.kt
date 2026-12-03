package dev.personaldashboard.core.common.preferences

import kotlinx.coroutines.flow.Flow

/**
 * Repository boundary for user interface preferences. Composables and view models
 * observe [uiPreferences] and request changes here; storage stays an implementation detail.
 */
interface UiPreferencesRepository {
    val uiPreferences: Flow<UiPreferences>

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setSectionExpanded(section: DashboardSection, expanded: Boolean)

    suspend fun moveSectionUp(section: DashboardSection)

    suspend fun moveSectionDown(section: DashboardSection)
}
