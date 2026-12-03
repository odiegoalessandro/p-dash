package dev.personaldashboard.core.youtube.api

import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.youtube.YouTubeErrorMapper
import dev.personaldashboard.core.youtube.YouTubeFailure
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class YouTubeApiContractTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val mapper = YouTubeErrorMapper(NetworkModule.provideJson())

    @Test
    fun subscriptionsSendsTheDocumentedParameters() {
        enqueue(okBody("""{"items":[]}"""))

        runBlocking { api().subscriptions(part = PART_SNIPPET, mine = true, maxResults = 50, pageToken = null) }

        val url = serverRule.server.takeRequest().url
        assertEquals("/youtube/v3/subscriptions", url.encodedPath)
        assertEquals(PART_SNIPPET, url.queryParameter("part"))
        assertEquals("true", url.queryParameter("mine"))
        assertEquals("50", url.queryParameter("maxResults"))
        assertNull(url.queryParameter("pageToken"))
    }

    @Test
    fun subscriptionsDecodesPaginationAndChannelIdentity() {
        enqueue(
            okBody(
                """
                {
                  "nextPageToken": "page-2",
                  "items": [
                    {"snippet": {"title": "Channel One", "resourceId": {"channelId": "channel-1"}}}
                  ]
                }
                """.trimIndent(),
            ),
        )

        val response = runBlocking {
            api().subscriptions(part = PART_SNIPPET, mine = true, maxResults = 50, pageToken = null)
        }

        assertEquals("page-2", response.nextPageToken)
        assertEquals(listOf("channel-1"), response.toSubscribedChannels().map { it.channelId })
    }

    @Test
    fun channelsSendsTheCommaSeparatedIds() {
        enqueue(okBody("""{"items":[]}"""))

        runBlocking { api().channels(part = PART_CONTENT_DETAILS, ids = "channel-1,channel-2") }

        val url = serverRule.server.takeRequest().url
        assertEquals("/youtube/v3/channels", url.encodedPath)
        assertEquals(PART_CONTENT_DETAILS, url.queryParameter("part"))
        assertEquals("channel-1,channel-2", url.queryParameter("id"))
    }

    @Test
    fun channelsDecodesTheUploadsPlaylist() {
        enqueue(
            okBody(
                """
                {"items": [{"id": "channel-1", "contentDetails": {"relatedPlaylists": {"uploads": "uploads-1"}}}]}
                """.trimIndent(),
            ),
        )

        val response = runBlocking {
            api().channels(part = PART_CONTENT_DETAILS, ids = "channel-1")
        }

        assertEquals(mapOf("channel-1" to "uploads-1"), response.toUploadsByChannelId())
    }

    @Test
    fun playlistItemsSendsTheDocumentedParameters() {
        enqueue(okBody("""{"items":[]}"""))

        runBlocking {
            api().playlistItems(
                part = PART_PLAYLIST_ITEMS,
                playlistId = "uploads-1",
                maxResults = 10,
                pageToken = "page-2",
            )
        }

        val url = serverRule.server.takeRequest().url
        assertEquals("/youtube/v3/playlistItems", url.encodedPath)
        assertEquals(PART_PLAYLIST_ITEMS, url.queryParameter("part"))
        assertEquals("uploads-1", url.queryParameter("playlistId"))
        assertEquals("10", url.queryParameter("maxResults"))
        assertEquals("page-2", url.queryParameter("pageToken"))
    }

    @Test
    fun playlistItemsDecodesMetadataOnlyVideos() {
        enqueue(
            okBody(
                """
                {
                  "items": [
                    {
                      "snippet": {
                        "publishedAt": "2026-12-01T10:00:00Z",
                        "channelId": "channel-1",
                        "channelTitle": "Channel One",
                        "title": "Video One",
                        "thumbnails": {"high": {"url": "https://i.ytimg.com/high.jpg"}},
                        "resourceId": {"videoId": "video-1"}
                      },
                      "contentDetails": {
                        "videoId": "video-1",
                        "videoPublishedAt": "2026-12-02T09:00:00Z"
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )

        val response = runBlocking {
            api().playlistItems(
                part = PART_PLAYLIST_ITEMS,
                playlistId = "uploads-1",
                maxResults = 10,
                pageToken = null,
            )
        }
        val video = response.toVideos("account", FETCHED_AT).single()

        assertEquals("video-1", video.videoId)
        assertEquals("Video One", video.title)
        assertEquals("Channel One", video.channelTitle)
        assertEquals(Instant.parse("2026-12-02T09:00:00Z"), video.publishedAt)
        assertEquals("https://i.ytimg.com/high.jpg", video.thumbnailUrl)
    }

    @Test
    fun quotaExceededIsClassifiedWithoutRetrying() {
        enqueue(
            statusBody(
                code = 403,
                body = """{"error":{"code":403,"errors":[{"domain":"youtube.quota","reason":"quotaExceeded"}]}}""",
            ),
        )

        assertEquals(YouTubeFailure.QuotaExceeded, failure())
    }

    @Test
    fun unauthorizedIsClassified() {
        enqueue(statusBody(code = 401))

        assertEquals(YouTubeFailure.Unauthorized, failure())
    }

    @Test
    fun tooManyRequestsCarriesRetryAfter() {
        enqueue(statusBody(code = 429, headers = mapOf("Retry-After" to "3")))

        assertEquals(YouTubeFailure.RateLimited(3_000L), failure())
    }

    @Test
    fun serverErrorIsClassified() {
        enqueue(statusBody(code = 503))

        assertEquals(YouTubeFailure.ServerError(503), failure())
    }

    @Test
    fun malformedPayloadIsClassified() {
        enqueue(okBody("not-json"))

        assertEquals(YouTubeFailure.MalformedResponse, failure())
    }

    private fun failure(): YouTubeFailure {
        val thrown = runCatching {
            runBlocking {
                api().subscriptions(part = PART_SNIPPET, mine = true, maxResults = 50, pageToken = null)
            }
        }.exceptionOrNull()
        return mapper.map(checkNotNull(thrown) { "expected the call to fail" })
    }

    private fun api(): YouTubeApi =
        NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), YouTubeApi::class.java)

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = statusBody(code = 200, body = body)

    private fun statusBody(
        code: Int,
        body: String = "",
        headers: Map<String, String> = emptyMap(),
    ): MockResponse = MockResponse.Builder()
        .code(code)
        .apply {
            headers.forEach { (name, value) -> addHeader(name, value) }
            if (code == 200) addHeader("Content-Type", "application/json; charset=utf-8")
        }
        .body(body)
        .build()

    private companion object {
        const val PART_SNIPPET = "snippet"
        const val PART_CONTENT_DETAILS = "contentDetails"
        const val PART_PLAYLIST_ITEMS = "snippet,contentDetails"
        val FETCHED_AT: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}
