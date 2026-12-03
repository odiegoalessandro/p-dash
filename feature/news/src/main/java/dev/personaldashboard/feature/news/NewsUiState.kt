package dev.personaldashboard.feature.news

import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.news.model.NewsFreshness

/**
 * Render-ready news state. Room is the source of the cached headlines, so a
 * failed refresh only adds [failure] and keeps the last articles visible.
 */
data class NewsUiState(
    val loading: Boolean = true,
    val selectedCategory: NewsCategory = NewsCategory.TECHNOLOGY,
    val articles: List<NewsArticleUi> = emptyList(),
    val sources: List<NewsSourceUi> = emptyList(),
    val freshness: NewsFreshness? = null,
    val updatedAtLabel: String? = null,
    val hasEnabledSources: Boolean = true,
    val refreshing: Boolean = false,
    val failure: NewsUiFailure? = null,
) {
    /** Only the sources of the selected category are shown as settings toggles. */
    val visibleSources: List<NewsSourceUi>
        get() = sources.filter { it.category == selectedCategory }
}

/** One cached headline, ready to render; [link] opens the source site. */
data class NewsArticleUi(
    val id: String,
    val title: String,
    val summary: String,
    val link: String,
    val sourceName: String?,
    val publishedAtLabel: String?,
)

/** A configurable source and whether it is currently refreshed. */
data class NewsSourceUi(
    val id: String,
    val name: String,
    val category: NewsCategory,
    val enabled: Boolean,
)

/** Safe, user-facing classification of a failed refresh. */
enum class NewsUiFailure {
    OFFLINE,
    RATE_LIMITED,
    REFRESH_FAILED,
}
