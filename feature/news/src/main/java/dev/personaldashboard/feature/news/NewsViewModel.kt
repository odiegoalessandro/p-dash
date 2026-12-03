package dev.personaldashboard.feature.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.model.NewsArticle
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsCategoryFeed
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private const val PT_BR_LANGUAGE_TAG = "pt-BR"
private val DATE_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.forLanguageTag(PT_BR_LANGUAGE_TAG))

/**
 * Combines the category chosen in Settings, its Room-backed headline stream and
 * the in-flight refresh, so changing the category re-subscribes the cache flow
 * and a failed refresh never blanks the cached articles.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NewsViewModel @Inject constructor(
    private val repository: NewsRepository,
    private val preferences: UiPreferencesRepository,
    private val clock: Clock,
) : ViewModel() {
    private val selectedCategory: StateFlow<NewsCategory> = preferences.uiPreferences
        .map { uiPreferences -> uiPreferences.selectedNewsCategory }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = NewsCategory.TECHNOLOGY,
        )
    private val refreshState = MutableStateFlow(RefreshState())

    private val feed: Flow<NewsCategoryFeed> = selectedCategory.flatMapLatest { category ->
        repository.observeCategory(category, NewsRepository.CATEGORY_LIMIT)
    }

    val uiState: StateFlow<NewsUiState> = combine(
        selectedCategory,
        feed,
        repository.observeSources(),
        refreshState,
    ) { category, latest, sources, refresh ->
        NewsUiState(
            loading = false,
            selectedCategory = category,
            articles = latest.articles.map { it.toArticleUi(latest.sourceNames[it.sourceId]) },
            sources = sources.map { it.toSourceUi() },
            freshness = latest.freshness,
            updatedAtLabel = latest.lastFetchedAt?.let { formatTime(it) },
            hasEnabledSources = latest.hasEnabledSources,
            refreshing = refresh.refreshing,
            failure = refresh.failure,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NewsUiState(),
    )

    init {
        viewModelScope.launch { repository.ensureSeeded() }
        viewModelScope.launch {
            val category = preferences.uiPreferences.first().selectedNewsCategory
            refreshFor(category)
        }
    }

    fun refresh() {
        refreshFor(selectedCategory.value)
    }

    fun setSourceEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setSourceEnabled(sourceId, enabled) }
    }

    private fun refreshFor(category: NewsCategory) {
        if (refreshState.value.refreshing) return
        refreshState.value = RefreshState(refreshing = true)
        viewModelScope.launch {
            val failure = runCatching { repository.refresh(category) }.fold(
                onSuccess = { summary -> summary.failures.firstOrNull()?.kind?.toUiFailure() },
                onFailure = { NewsUiFailure.REFRESH_FAILED },
            )
            refreshState.value = RefreshState(refreshing = false, failure = failure)
        }
    }

    private fun formatTime(instant: Instant): String =
        DATE_TIME_FORMATTER.format(instant.atZone(clock.zone))

    private fun NewsArticle.toArticleUi(sourceName: String?): NewsArticleUi {
        val stamp = publishedAt ?: fetchedAt
        return NewsArticleUi(
            id = id,
            title = title,
            summary = summary,
            link = link,
            sourceName = sourceName,
            publishedAtLabel = DATE_TIME_FORMATTER.format(stamp.atZone(clock.zone)),
        )
    }

    private fun NewsSource.toSourceUi(): NewsSourceUi = NewsSourceUi(
        id = id,
        name = name,
        category = category,
        enabled = enabled,
    )

    private fun NewsFailureKind.toUiFailure(): NewsUiFailure = when (this) {
        NewsFailureKind.CONNECTIVITY,
        NewsFailureKind.TIMEOUT -> NewsUiFailure.OFFLINE
        NewsFailureKind.RATE_LIMITED -> NewsUiFailure.RATE_LIMITED
        else -> NewsUiFailure.REFRESH_FAILED
    }

    private data class RefreshState(
        val refreshing: Boolean = false,
        val failure: NewsUiFailure? = null,
    )
}
