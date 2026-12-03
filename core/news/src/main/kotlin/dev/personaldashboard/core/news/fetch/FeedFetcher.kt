package dev.personaldashboard.core.news.fetch

import dev.personaldashboard.core.news.model.NewsFailureKind

/** Typed fetch outcome; it never carries the URL, headers or payload body. */
sealed interface FeedFetchResult {
    data class Success(val xml: String, val baseUrl: String) : FeedFetchResult

    data class HttpError(val kind: NewsFailureKind) : FeedFetchResult

    data object PayloadTooLarge : FeedFetchResult

    data object DoctypeRejected : FeedFetchResult

    data object EmptyBody : FeedFetchResult
}

/** Downloads one feed body, enforcing the body cap and XML safety guards. */
interface FeedFetcher {
    suspend fun fetch(url: String): FeedFetchResult
}
