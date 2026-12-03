package dev.personaldashboard.core.common.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.personaldashboard.core.model.NewsCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private const val MOVE_UP = -1
private const val MOVE_DOWN = 1

internal object UiPreferencesKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SECTION_ORDER = stringPreferencesKey("section_order")
    val EXPANDED_SECTIONS = stringSetPreferencesKey("expanded_sections")
    val SELECTED_NEWS_CATEGORY = stringPreferencesKey("selected_news_category")
}

/**
 * DataStore-backed [UiPreferencesRepository]. Every write happens inside a single
 * [DataStore.edit] transaction, so concurrent changes cannot interleave.
 */
internal class DataStoreUiPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UiPreferencesRepository {
    override val uiPreferences: Flow<UiPreferences> =
        dataStore.data.map { preferences -> preferences.toUiPreferences() }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[UiPreferencesKeys.THEME_MODE] = themeMode.storageValue()
        }
    }

    override suspend fun setSelectedNewsCategory(category: NewsCategory) {
        dataStore.edit { preferences ->
            preferences[UiPreferencesKeys.SELECTED_NEWS_CATEGORY] =
                category.toNewsCategoryStorage()
        }
    }

    override suspend fun setSectionExpanded(section: DashboardSection, expanded: Boolean) {
        dataStore.edit { preferences ->
            val current = expandedSectionsFromStorage(preferences[UiPreferencesKeys.EXPANDED_SECTIONS])
            val updated = if (expanded) current + section else current - section
            preferences[UiPreferencesKeys.EXPANDED_SECTIONS] = updated.toExpandedSectionsStorage()
        }
    }

    override suspend fun moveSectionUp(section: DashboardSection) = moveSectionBy(section, MOVE_UP)

    override suspend fun moveSectionDown(section: DashboardSection) = moveSectionBy(section, MOVE_DOWN)

    private suspend fun moveSectionBy(section: DashboardSection, offset: Int) {
        dataStore.edit { preferences ->
            val order = sectionOrderFromStorage(preferences[UiPreferencesKeys.SECTION_ORDER])
            val fromIndex = order.indexOf(section)
            val toIndex = fromIndex + offset
            if (fromIndex < 0 || toIndex !in order.indices) {
                return@edit
            }
            val reordered = order.toMutableList().apply {
                removeAt(fromIndex)
                add(toIndex, section)
            }
            preferences[UiPreferencesKeys.SECTION_ORDER] = reordered.toSectionOrderStorage()
        }
    }
}

private fun Preferences.toUiPreferences(): UiPreferences = UiPreferences(
    themeMode = themeModeFromStorage(this[UiPreferencesKeys.THEME_MODE]),
    sectionOrder = sectionOrderFromStorage(this[UiPreferencesKeys.SECTION_ORDER]),
    expandedSections = expandedSectionsFromStorage(this[UiPreferencesKeys.EXPANDED_SECTIONS]),
    selectedNewsCategory = newsCategoryFromStorage(this[UiPreferencesKeys.SELECTED_NEWS_CATEGORY]),
)
