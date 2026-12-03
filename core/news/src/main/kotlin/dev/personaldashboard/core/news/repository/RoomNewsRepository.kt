package dev.personaldashboard.core.news.repository

import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.fetch.FeedFetchResult
import dev.personaldashboard.core.news.fetch.FeedFetcher
import dev.personaldashboard.core.news.model.NewsCategoryFeed
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsFreshnessPolicy
import dev.personaldashboard.core.news.model.NewsRefreshFailure
import dev.personaldashboard.core.news.model.NewsRefreshSummary
import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.parser.FeedParseResult
import dev.personaldashboard.core.news.parser.FeedParser
import dev.personaldashboard.core.news.source.NewsSourceSeeder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room is the single UI source. Refresh only ever adds cache: a failed source
 * records its last error and keeps the headlines already stored.
 */
@Singleton
internal class RoomNewsRepository @Inject constructor(
    private val newsDao: NewsDao,
    database: PDashDatabase,
    private val feedFetcher: FeedFetcher,
    private val feedParser: FeedParser,
    private val clock: Clock,
    private val sourceSeeder: NewsSourceSeeder,
) : NewsRepository {
    private val cache = NewsCacheWriter(newsDao, database)

    override fun observeSources(): Flow<List<NewsSource>> =
        newsDao.observeSources().map { sources -> sources.map { it.toDomain() } }

    override fun observeCategory(category: NewsCategory, limit: Int): Flow<NewsCategoryFeed> =
        combine(newsDao.observeSources(), newsDao.observeLatest(category, limit)) { sources, items ->
            categoryFeed(category, sources, items, clock)
        }

    override suspend fun ensureSeeded() {
        sourceSeeder.seed()
    }

    override suspend fun refresh(category: NewsCategory?): NewsRefreshSummary {
        sourceSeeder.seed()
        val sources = newsDao.enabledSources().filter { category == null || it.category == category }
        val summary = refreshSources(sources, feedFetcher, feedParser, cache, clock)
        cache.prune(category, clock.instant())
        return summary
    }

    override suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) {
        newsDao.getSource(sourceId)?.let { source ->
            newsDao.upsertSource(source.copy(enabled = enabled))
        }
    }
}

private fun categoryFeed(
    category: NewsCategory,
    sources: List<NewsSourceEntity>,
    items: List<NewsItemEntity>,
    clock: Clock,
): NewsCategoryFeed {
    val enabled = sources.filter { it.category == category && it.enabled }
    val lastFetchedAt = enabled.mapNotNull { it.lastFetchedAt }.maxOrNull()
    return NewsCategoryFeed(
        category = category,
        articles = items.map { it.toDomain() },
        sourceNames = sources.associate { it.id to it.name },
        lastFetchedAt = lastFetchedAt,
        freshness = NewsFreshnessPolicy.classify(lastFetchedAt, clock.instant()),
        hasEnabledSources = enabled.isNotEmpty(),
    )
}

private suspend fun refreshSources(
    sources: List<NewsSourceEntity>,
    fetcher: FeedFetcher,
    parser: FeedParser,
    cache: NewsCacheWriter,
    clock: Clock,
): NewsRefreshSummary {
    var successes = 0
    val failures = mutableListOf<NewsRefreshFailure>()
    for (source in sources) {
        val failure = fetchAndParse(source, fetcher, parser, cache, clock)
        if (failure == null) {
            successes += 1
        } else {
            cache.markFailure(source, failure)
            failures += NewsRefreshFailure(source.id, failure)
        }
    }
    return NewsRefreshSummary(successCount = successes, failures = failures)
}

private suspend fun fetchAndParse(
    source: NewsSourceEntity,
    fetcher: FeedFetcher,
    parser: FeedParser,
    cache: NewsCacheWriter,
    clock: Clock,
): NewsFailureKind? =
    when (val fetched = fetcher.fetch(source.url)) {
        is FeedFetchResult.Success -> parseAndStore(source, fetched, parser, cache, clock)
        is FeedFetchResult.HttpError -> fetched.kind
        FeedFetchResult.PayloadTooLarge -> NewsFailureKind.PAYLOAD_TOO_LARGE
        FeedFetchResult.DoctypeRejected -> NewsFailureKind.UNSAFE_DOCUMENT
        FeedFetchResult.EmptyBody -> NewsFailureKind.EMPTY_BODY
    }

private suspend fun parseAndStore(
    source: NewsSourceEntity,
    fetched: FeedFetchResult.Success,
    parser: FeedParser,
    cache: NewsCacheWriter,
    clock: Clock,
): NewsFailureKind? =
    when (val parsed = parser.parse(fetched.xml, fetched.baseUrl)) {
        is FeedParseResult.Success -> {
            cache.store(source, parsed.feed.items, clock.instant())
            null
        }
        FeedParseResult.DoctypeRejected -> NewsFailureKind.UNSAFE_DOCUMENT
        FeedParseResult.InvalidXml -> NewsFailureKind.MALFORMED_XML
        FeedParseResult.UnsupportedFormat -> NewsFailureKind.UNSUPPORTED_FORMAT
    }
