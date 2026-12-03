package dev.personaldashboard.core.youtube

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.entity.YouTubeVideoEntity
import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.youtube.api.YouTubeApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultYouTubeRepositoryDatabaseIntegrationTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var clock: MutableClock
    private lateinit var repository: DefaultYouTubeRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        clock = MutableClock(NOW)
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), YouTubeApi::class.java)
        repository = DefaultYouTubeRepository(
            api = api,
            database = database,
            errorMapper = YouTubeErrorMapper(NetworkModule.provideJson()),
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun refreshStoresChannelsAndVideosSortedNewestFirst() = runTest {
        seedAccount()
        enqueue(okBody(TWO_SUBSCRIPTIONS))
        enqueue(okBody(TWO_UPLOAD_PLAYLISTS))
        enqueue(okBody(uploadedVideo("video-1", "channel-1", "2026-12-01T10:00:00Z")))
        enqueue(okBody(uploadedVideo("video-2", "channel-2", "2026-12-02T09:00:00Z")))

        val summary = success(repository.refresh(ACCOUNT))

        assertEquals(2, summary.channelCount)
        assertEquals(2, summary.videoCount)
        assertEquals(NOW, summary.refreshedAt)
        assertEquals(false, summary.usedCachedChannels)
        assertEquals(
            listOf("video-2", "video-1"),
            repository.observeRecentVideos(ACCOUNT).first().map { it.videoId },
        )
        val channels = repository.observeChannels(ACCOUNT).first()
        assertEquals(listOf("Channel One", "Channel Two"), channels.map { it.title })
        assertEquals(listOf("uploads-1", "uploads-2"), channels.map { it.uploadsPlaylistId })
        assertEquals(NOW, channels.first().fetchedAt)
        assertEquals(4, serverRule.server.requestCount)
    }

    @Test
    fun subscriptionsFollowTheNextPageTokenAndStopAtTheLastPage() = runTest {
        seedAccount()
        enqueue(okBody(subscriptionsBody(channels = listOf("channel-1" to "Channel One"), nextPageToken = "page-2")))
        enqueue(okBody(subscriptionsBody(channels = listOf("channel-2" to "Channel Two"), nextPageToken = null)))
        enqueue(okBody(TWO_UPLOAD_PLAYLISTS))
        enqueue(okBody("""{"items":[]}"""))
        enqueue(okBody("""{"items":[]}"""))

        val summary = success(repository.refresh(ACCOUNT))

        assertEquals(2, summary.channelCount)
        assertEquals(0, summary.videoCount)
        assertEquals(5, serverRule.server.requestCount)
        assertNull(serverRule.server.takeRequest().url.queryParameter("pageToken"))
        assertEquals("page-2", serverRule.server.takeRequest().url.queryParameter("pageToken"))
    }

    @Test
    fun quotaExhaustionKeepsThePreviousCacheIntact() = runTest {
        seedStaleChannelWithVideo()
        enqueue(
            statusBody(
                code = 403,
                body = """{"error":{"code":403,"errors":[{"domain":"youtube.quota","reason":"quotaExceeded"}]}}""",
            ),
        )

        assertEquals(IntegrationsResult.Failure(YouTubeFailure.QuotaExceeded), repository.refresh(ACCOUNT))

        assertEquals(listOf("cached-video"), repository.observeRecentVideos(ACCOUNT).first().map { it.videoId })
        assertEquals(listOf("cached-channel"), repository.observeChannels(ACCOUNT).first().map { it.channelId })
        assertEquals(1, serverRule.server.requestCount)
    }

    @Test
    fun freshCachedChannelsSkipSubscriptionsAndChannelsRequests() = runTest {
        seedAccount()
        database.youtubeDao().upsertChannels(
            listOf(
                channel(
                    channelId = "channel-1",
                    title = "Channel One",
                    uploadsPlaylistId = "uploads-1",
                    fetchedAt = NOW.minus(Duration.ofHours(1)),
                ),
            ),
        )
        enqueue(okBody(uploadedVideo("video-1", "channel-1", "2026-12-02T09:00:00Z")))

        val summary = success(repository.refresh(ACCOUNT))

        assertEquals(1, summary.channelCount)
        assertEquals(1, summary.videoCount)
        assertTrue(summary.usedCachedChannels)
        assertEquals(1, serverRule.server.requestCount)
        assertEquals("/youtube/v3/playlistItems", serverRule.server.takeRequest().url.encodedPath)
    }

    @Test
    fun missingUploadsPlaylistDropsOnlyThatChannelsVideos() = runTest {
        seedAccount()
        enqueue(okBody(TWO_SUBSCRIPTIONS))
        enqueue(okBody(TWO_UPLOAD_PLAYLISTS))
        enqueue(statusBody(code = 404))
        enqueue(okBody(uploadedVideo("video-2", "channel-2", "2026-12-02T09:00:00Z")))

        val summary = success(repository.refresh(ACCOUNT))

        assertEquals(2, summary.channelCount)
        assertEquals(1, summary.videoCount)
        assertEquals(listOf("video-2"), repository.observeRecentVideos(ACCOUNT).first().map { it.videoId })
        assertEquals(2, database.youtubeDao().getChannels(ACCOUNT).size)
    }

    @Test
    fun videosOlderThanTheRetentionWindowArePruned() = runTest {
        seedAccount()
        database.youtubeDao().upsertChannels(
            listOf(
                channel(
                    channelId = "channel-1",
                    title = "Channel One",
                    uploadsPlaylistId = "uploads-1",
                    fetchedAt = NOW.minus(Duration.ofHours(1)),
                ),
            ),
        )
        database.youtubeDao().upsertVideos(
            listOf(video(fetchedAt = NOW.minus(Duration.ofDays(8)), videoId = "expired-video")),
        )
        enqueue(okBody(uploadedVideo("fresh-video", "channel-1", "2026-12-02T09:00:00Z")))

        success(repository.refresh(ACCOUNT))

        assertEquals(listOf("fresh-video"), repository.observeRecentVideos(ACCOUNT).first().map { it.videoId })
    }

    @Test
    fun emptySubscriptionsClearThePreviousCache() = runTest {
        seedStaleChannelWithVideo()
        enqueue(okBody("""{"items":[]}"""))

        val summary = success(repository.refresh(ACCOUNT))

        assertEquals(0, summary.channelCount)
        assertEquals(0, summary.videoCount)
        assertTrue(database.youtubeDao().getChannels(ACCOUNT).isEmpty())
        assertTrue(repository.observeRecentVideos(ACCOUNT).first().isEmpty())
    }

    @Test
    fun unauthorizedSurfacesTheTypedFailure() = runTest {
        seedAccount()
        enqueue(statusBody(code = 401))

        assertEquals(IntegrationsResult.Failure(YouTubeFailure.Unauthorized), repository.refresh(ACCOUNT))
    }

    private suspend fun seedAccount() {
        database.accountDao().upsert(AccountEntity(id = ACCOUNT, email = EMAIL, displayName = null, updatedAt = NOW))
    }

    private suspend fun seedStaleChannelWithVideo() {
        seedAccount()
        database.youtubeDao().upsertChannels(
            listOf(
                channel(
                    channelId = "cached-channel",
                    title = "Cached Channel",
                    uploadsPlaylistId = "cached-uploads",
                    fetchedAt = NOW.minus(Duration.ofDays(8)),
                ),
            ),
        )
        database.youtubeDao().upsertVideos(
            listOf(video(fetchedAt = NOW.minus(Duration.ofDays(1)), videoId = "cached-video")),
        )
    }

    private fun channel(
        channelId: String,
        title: String,
        uploadsPlaylistId: String?,
        fetchedAt: Instant?,
    ) = YouTubeChannelEntity(
        accountId = ACCOUNT,
        channelId = channelId,
        title = title,
        uploadsPlaylistId = uploadsPlaylistId,
        fetchedAt = fetchedAt,
    )

    private fun video(
        videoId: String,
        channelId: String = "cached-channel",
        publishedAt: String = "2026-12-01T10:00:00Z",
        fetchedAt: Instant = NOW,
    ) = YouTubeVideoEntity(
        accountId = ACCOUNT,
        videoId = videoId,
        channelId = channelId,
        channelTitle = "Channel",
        title = "Title $videoId",
        publishedAt = Instant.parse(publishedAt),
        fetchedAt = fetchedAt,
        thumbnailUrl = null,
    )

    private fun success(result: IntegrationsResult<YouTubeRefreshSummary>): YouTubeRefreshSummary =
        (result as IntegrationsResult.Success).value

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = statusBody(code = 200, body = body)

    private fun statusBody(code: Int, body: String = ""): MockResponse = MockResponse.Builder()
        .code(code)
        .apply { if (code == 200) addHeader("Content-Type", "application/json; charset=utf-8") }
        .body(body)
        .build()

    private companion object {
        const val ACCOUNT = "account-1"
        const val EMAIL = "owner@example.com"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")

        fun subscriptionsBody(
            channels: List<Pair<String, String>>,
            nextPageToken: String?,
        ): String {
            val items = channels.joinToString(separator = ",") { (channelId, title) ->
                """{"snippet":{"title":"$title","resourceId":{"channelId":"$channelId"}}}"""
            }
            val token = nextPageToken?.let { """"nextPageToken":"$it",""" } ?: ""
            return """{$token"items":[$items]}"""
        }

        const val TWO_SUBSCRIPTIONS = """
            {
              "items": [
                {"snippet": {"title": "Channel One", "resourceId": {"channelId": "channel-1"}}},
                {"snippet": {"title": "Channel Two", "resourceId": {"channelId": "channel-2"}}}
              ]
            }
        """

        const val TWO_UPLOAD_PLAYLISTS = """
            {
              "items": [
                {"id": "channel-1", "contentDetails": {"relatedPlaylists": {"uploads": "uploads-1"}}},
                {"id": "channel-2", "contentDetails": {"relatedPlaylists": {"uploads": "uploads-2"}}}
              ]
            }
        """

        fun videosBody(vararg items: String): String =
            """{"items":[${items.joinToString(separator = ",")}]}"""

        fun uploadedVideo(id: String, channelId: String, publishedAt: String): String =
            videosBody(video(id = id, channelId = channelId, publishedAt = publishedAt))

        fun video(id: String, channelId: String, publishedAt: String): String = """
            {
              "snippet": {
                "publishedAt": "$publishedAt",
                "channelId": "$channelId",
                "channelTitle": "Channel",
                "title": "Title $id",
                "resourceId": {"videoId": "$id"}
              },
              "contentDetails": {"videoId": "$id"}
            }
        """
    }
}

private class MutableClock(var current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current
}
