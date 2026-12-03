package dev.personaldashboard.core.model

import java.time.Instant

enum class NewsCategory {
    TECHNOLOGY,
    ECONOMY,
    BRAZIL,
    WORLD,
}

/** The declared feed format; parsing still detects the actual root element. */
enum class NewsFeedFormat {
    RSS,
    ATOM,
    RDF,
}

data class NewsSource(
    val id: String,
    val name: String,
    val url: String,
    val category: NewsCategory,
    val format: NewsFeedFormat,
    val enabled: Boolean = true,
    val lastFetchedAt: Instant? = null,
    val lastError: String? = null,
)

/**
 * A cached headline. Only metadata is stored, never full article text; [link]
 * is the required way to read the story. [publishedAt] may be unknown, in which
 * case retention and ordering fall back to [fetchedAt].
 */
data class NewsArticle(
    val id: String,
    val sourceId: String,
    val category: NewsCategory,
    val title: String,
    val summary: String,
    val link: String,
    val publishedAt: Instant? = null,
    val fetchedAt: Instant,
)
