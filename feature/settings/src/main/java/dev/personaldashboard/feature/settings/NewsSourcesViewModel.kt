package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The configured feeds, each with its own enable switch, plus the browsing category. */
data class NewsSourcesUiState(
    val sources: List<NewsSource> = emptyList(),
    val selectedCategory: NewsCategory = NewsCategory.TECHNOLOGY,
    val loaded: Boolean = false,
)

@HiltViewModel
class NewsSourcesViewModel @Inject constructor(
    private val repository: NewsRepository,
    private val preferences: UiPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<NewsSourcesUiState> = combine(
        repository.observeSources(),
        preferences.uiPreferences,
    ) { sources, uiPreferences ->
        NewsSourcesUiState(
            sources = sources,
            selectedCategory = uiPreferences.selectedNewsCategory,
            loaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = NewsSourcesUiState(),
    )

    fun setEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setSourceEnabled(sourceId = sourceId, enabled = enabled) }
    }

    fun setCategory(category: NewsCategory) {
        viewModelScope.launch { preferences.setSelectedNewsCategory(category = category) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
