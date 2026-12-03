package dev.personaldashboard.core.news.model

import dev.personaldashboard.core.model.NewsArticle
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Safe classification of a single feed failure. It never carries a URL, body
 * or server message, so it is safe to persist and surface.
 */
enum class NewsFailureKind {
    CONNECTIVITY,
    TIMEOUT,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    RATE_LIMITED,
    SERVER,
    PAYLOAD_TOO_LARGE,
    UNSAFE_DOCUMENT,
    MALFORMED_XML,
    UNSUPPORTED_FORMAT,
    EMPTY_BODY,
    UNEXPECTED,
    ;

    val isConnectivity: Boolean
        get() = this == CONNECTIVITY || this == TIMEOUT
}

/** A source that could not be refreshed on the last attempt. */
data class NewsRefreshFailure(
    val sourceId: String,
    val kind: NewsFailureKind,
)

/** Outcome of a manual or scheduled refresh across the selected sources. */
data class NewsRefreshSummary(
    val successCount: Int,
    val failures: List<NewsRefreshFailure>,
) {
    val failureCount: Int get() = failures.size

    val hasConnectivityFailure: Boolean
        get() = failures.any { it.kind.isConnectivity }
}

/**
 * Room-first view of one news category: the cached articles, the display names
 * of their sources and how stale the cache is.
 */
data class NewsCategoryFeed(
    val category: NewsCategory,
    val articles: List<NewsArticle>,
    val sourceNames: Map<String, String>,
    val lastFetchedAt: Instant?,
    val freshness: NewsFreshness,
    val hasEnabledSources: Boolean,
)

/**
 * Observable news cache plus the only allowed writes: enable/disable a source
 * and fetch the enabled ones. Headlines are never scraped beyond the feed text.
 */
interface NewsRepository {
    fun observeSources(): Flow<List<NewsSource>>

    fun observeCategory(
        category: NewsCategory,
        limit: Int = CATEGORY_LIMIT,
    ): Flow<NewsCategoryFeed>

    /** Inserts the verified default feeds only when they are still absent. */
    suspend fun ensureSeeded()

    /** Fetches every enabled source, or only those of [category] when given. */
    suspend fun refresh(category: NewsCategory? = null): NewsRefreshSummary

    /** Enables or disables a configured source, preserving its cache. */
    suspend fun setSourceEnabled(sourceId: String, enabled: Boolean)

    companion object {
        const val CATEGORY_LIMIT = 20
    }
}
