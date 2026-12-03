package dev.personaldashboard.core.news.parser

import java.time.Instant

/** One entry extracted from a feed, before it is mapped into the cached row. */
data class ParsedFeedItem(
    val identity: String,
    val title: String,
    val summary: String,
    val link: String,
    val publishedAt: Instant?,
)

/** A parsed feed and the channel/feed title it declared. */
data class ParsedFeed(
    val sourceTitle: String,
    val items: List<ParsedFeedItem>,
)

/** Typed parser outcome; failures never carry raw payload content. */
sealed interface FeedParseResult {
    data class Success(val feed: ParsedFeed) : FeedParseResult

    data object InvalidXml : FeedParseResult

    data object UnsupportedFormat : FeedParseResult

    data object DoctypeRejected : FeedParseResult
}

/** Parses RSS 2.0, RSS 1.0 (RDF) and Atom 1.0 documents safely. */
interface FeedParser {
    fun parse(xml: String, baseUrl: String?): FeedParseResult
}
