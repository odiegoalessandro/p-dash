package dev.personaldashboard.core.news.fetch

import dev.personaldashboard.core.network.ApiFailure
import dev.personaldashboard.core.news.model.NewsFailureKind
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HttpFeedFetcherTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val fetcher = HttpFeedFetcher(OkHttpClient())

    @Test
    fun returnsTheBodyAndFinalUrlOnSuccess() = runTest {
        enqueue(okBody(RSS))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString()) as FeedFetchResult.Success

        assertEquals(RSS, result.xml)
        assertEquals(serverRule.server.url("/feed.xml").toString(), result.baseUrl)
    }

    @Test
    fun stripsAByteOrderMark() = runTest {
        enqueue(okBody("\uFEFF$RSS"))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString()) as FeedFetchResult.Success

        assertFalse(result.xml.startsWith('\uFEFF'))
        assertEquals(RSS, result.xml)
    }

    @Test
    fun usesTheDeclaredEncodingWhenNoHeaderCharsetExists() = runTest {
        enqueue(okBody("""<?xml version="1.0" encoding="ISO-8859-1"?><rss version="2.0"/>"""))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString())

        assertTrue(result is FeedFetchResult.Success)
    }

    @Test
    fun usesTheHeaderCharsetWhenPresent() = runTest {
        enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/rss+xml; charset=ISO-8859-1")
                .body(RSS)
                .build(),
        )

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString())

        assertTrue(result is FeedFetchResult.Success)
    }

    @Test
    fun followsRedirectsAndReportsTheFinalUrlAsBase() = runTest {
        enqueue(
            MockResponse.Builder()
                .code(302)
                .addHeader("Location", "/feed.xml")
                .build(),
        )
        enqueue(okBody(RSS))

        val result = fetcher.fetch(serverRule.server.url("/old.xml").toString()) as FeedFetchResult.Success

        assertEquals(serverRule.server.url("/feed.xml").toString(), result.baseUrl)
    }

    @Test
    fun rejectsDocumentsContainingDoctype() = runTest {
        enqueue(okBody("""<?xml version="1.0"?><!DOCTYPE rss><rss version="2.0"/>"""))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString())

        assertEquals(FeedFetchResult.DoctypeRejected, result)
    }

    @Test
    fun reportsEmptyBodies() = runTest {
        enqueue(okBody(""))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString())

        assertEquals(FeedFetchResult.EmptyBody, result)
    }

    @Test
    fun rejectsBodiesAboveTheFiveMegabyteCap() = runTest {
        enqueue(okBody("a".repeat(MAX_BODY_BYTES + 1)))

        val result = fetcher.fetch(serverRule.server.url("/feed.xml").toString())

        assertEquals(FeedFetchResult.PayloadTooLarge, result)
    }

    @Test
    fun mapsHttpStatusCodesToFailureKinds() = runTest {
        assertEquals(expectedFailure(404), fetchFailure(404))
        assertEquals(expectedFailure(403), fetchFailure(403))
        assertEquals(expectedFailure(429), fetchFailure(429))
        assertEquals(expectedFailure(503), fetchFailure(503))
    }

    @Test
    fun mapsAnInvalidUrlToUnexpected() = runTest {
        val result = fetcher.fetch("")

        assertEquals(FeedFetchResult.HttpError(NewsFailureKind.UNEXPECTED), result)
    }

    private suspend fun fetchFailure(code: Int): NewsFailureKind {
        enqueue(MockResponse.Builder().code(code).build())
        return (fetcher.fetch(serverRule.server.url("/feed.xml").toString()) as FeedFetchResult.HttpError).kind
    }

    private fun expectedFailure(code: Int): NewsFailureKind = when (code) {
        404 -> NewsFailureKind.NOT_FOUND
        403 -> NewsFailureKind.FORBIDDEN
        429 -> NewsFailureKind.RATE_LIMITED
        else -> NewsFailureKind.SERVER
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/rss+xml; charset=utf-8")
        .body(body)
        .build()

    private companion object {
        const val MAX_BODY_BYTES = 5 * 1024 * 1024
        const val RSS = """<?xml version="1.0"?><rss version="2.0"><channel><title>Feed</title></channel></rss>"""
    }
}

class ApiFailureMappingTest {
    @Test
    fun mapsEveryApiFailureToItsNewsKind() {
        assertEquals(NewsFailureKind.UNAUTHORIZED, ApiFailure.Unauthorized.toNewsFailureKind())
        assertEquals(NewsFailureKind.FORBIDDEN, ApiFailure.Forbidden.toNewsFailureKind())
        assertEquals(NewsFailureKind.NOT_FOUND, ApiFailure.NotFound.toNewsFailureKind())
        assertEquals(NewsFailureKind.TIMEOUT, ApiFailure.Timeout.toNewsFailureKind())
        assertEquals(NewsFailureKind.RATE_LIMITED, ApiFailure.RateLimited(300L).toNewsFailureKind())
        assertEquals(NewsFailureKind.SERVER, ApiFailure.ServerError(503).toNewsFailureKind())
        assertEquals(NewsFailureKind.CONNECTIVITY, ApiFailure.NetworkUnavailable.toNewsFailureKind())
        assertEquals(NewsFailureKind.MALFORMED_XML, ApiFailure.MalformedResponse.toNewsFailureKind())
        assertEquals(NewsFailureKind.UNEXPECTED, ApiFailure.Unexpected(null).toNewsFailureKind())
    }
}
