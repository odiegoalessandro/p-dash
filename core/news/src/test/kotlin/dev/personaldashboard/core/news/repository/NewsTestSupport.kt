package dev.personaldashboard.core.news.repository

import dev.personaldashboard.core.news.fetch.FeedFetchResult
import dev.personaldashboard.core.news.fetch.FeedFetcher
import dev.personaldashboard.core.news.parser.FeedParseResult
import dev.personaldashboard.core.news.parser.FeedParser
import dev.personaldashboard.core.news.parser.ParsedFeed
import dev.personaldashboard.core.news.parser.ParsedFeedItem
import dev.personaldashboard.core.news.source.DefaultNewsSources
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A clock the tests advance by hand so freshness and retention stay deterministic. */
internal class MutableClock(var current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current
}

/** Returns a per-URL result; the default echoes the URL as the fetched body. */
internal class FakeFeedFetcher : FeedFetcher {
    val results = mutableMapOf<String, FeedFetchResult>()
    val fetchedUrls = mutableListOf<String>()
    var fallback: (String) -> FeedFetchResult = { url -> FeedFetchResult.Success(url, url) }

    override suspend fun fetch(url: String): FeedFetchResult {
        fetchedUrls += url
        return results[url] ?: fallback(url)
    }
}

/** Keys its result by the fetched body, which [FakeFeedFetcher] sets to the URL. */
internal class FakeFeedParser : FeedParser {
    val results = mutableMapOf<String, FeedParseResult>()
    var fallback: (String) -> FeedParseResult = { FeedParseResult.Success(ParsedFeed("Feed", emptyList())) }

    override fun parse(xml: String, baseUrl: String?): FeedParseResult = results[xml] ?: fallback(xml)
}

internal fun feedItem(identity: String, publishedAt: Instant? = null): ParsedFeedItem = ParsedFeedItem(
    identity = identity,
    title = "Título $identity",
    summary = "Resumo",
    link = "https://example.com/$identity",
    publishedAt = publishedAt,
)

internal fun successfulFeed(vararg items: ParsedFeedItem): FeedParseResult =
    FeedParseResult.Success(ParsedFeed("Feed", items.toList()))

internal fun sourceUrl(id: String): String = DefaultNewsSources.sources.first { it.id == id }.url

internal const val TECH_SOURCE = "g1_tecnologia"
