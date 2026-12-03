package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The configured feeds, each with its own enable switch. */
data class NewsSourcesUiState(
    val sources: List<NewsSource> = emptyList(),
    val loaded: Boolean = false,
)

@HiltViewModel
class NewsSourcesViewModel @Inject constructor(
    private val repository: NewsRepository,
) : ViewModel() {

    val uiState: StateFlow<NewsSourcesUiState> = repository.observeSources()
        .map { sources -> NewsSourcesUiState(sources = sources, loaded = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = NewsSourcesUiState(),
        )

    fun setEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setSourceEnabled(sourceId = sourceId, enabled = enabled) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
