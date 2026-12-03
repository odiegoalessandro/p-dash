package dev.personaldashboard.core.youtube.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class YouTubeDtoMappersTest {
    private val fetchedAt: Instant = Instant.parse("2026-12-02T12:00:00Z")

    @Test
    fun mapsSubscribedChannels() {
        val response = SubscriptionListResponse(
            items = listOf(
                subscription(channelId = "channel-1", title = "Channel One"),
                subscription(channelId = "channel-2", title = "  "),
                SubscriptionItemDto(snippet = SubscriptionSnippetDto(resourceId = ResourceIdDto())),
            ),
        )

        val channels = response.toSubscribedChannels()

        assertEquals(listOf("channel-1", "channel-2"), channels.map { it.channelId })
        assertEquals("Channel One", channels[0].title)
        assertEquals("channel-2", channels[1].title)
    }

    @Test
    fun mapsUploadsPlaylistsById() {
        val response = ChannelListResponse(
            items = listOf(
                channelItem(id = "channel-1", uploads = "uploads-1"),
                channelItem(id = "channel-2", uploads = null),
                ChannelItemDto(contentDetails = ChannelContentDetailsDto(RelatedPlaylistsDto("orphan"))),
            ),
        )

        val uploads = response.toUploadsByChannelId()

        assertEquals(mapOf("channel-1" to "uploads-1"), uploads)
    }

    @Test
    fun prefersVideoPublishedOverSnippetPublished() {
        val video = videoPage(
            playlistItem(
                videoId = "video-1",
                publishedAt = "2026-12-01T10:00:00Z",
                videoPublishedAt = "2026-12-02T09:30:00Z",
            ),
        ).toVideos("account", fetchedAt).single()

        assertEquals(Instant.parse("2026-12-02T09:30:00Z"), video.publishedAt)
    }

    @Test
    fun fallsBackToSnippetPublishedWhenVideoPublishedIsMissing() {
        val video = videoPage(
            playlistItem(
                videoId = "video-1",
                publishedAt = "2026-12-01T10:00:00Z",
                videoPublishedAt = null,
            ),
        ).toVideos("account", fetchedAt).single()

        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), video.publishedAt)
    }

    @Test
    fun fallsBackToSnippetResourceIdForTheVideoId() {
        val item = PlaylistItemDto(
            snippet = snippet(publishedAt = "2026-12-01T10:00:00Z", videoId = "video-from-snippet"),
            contentDetails = PlaylistItemContentDetailsDto(videoId = null),
        )

        val video = PlaylistItemListResponse(items = listOf(item))
            .toVideos("account", fetchedAt)
            .single()

        assertEquals("video-from-snippet", video.videoId)
    }

    @Test
    fun picksTheBestThumbnailAvailable() {
        val withHigh = videoPage(
            playlistItem(
                videoId = "high",
                thumbnails = ThumbnailsDto(
                    defaultThumbnail = ThumbnailDto("default"),
                    medium = ThumbnailDto("medium"),
                    high = ThumbnailDto("high"),
                ),
            ),
        ).toVideos("account", fetchedAt).single()
        val withMedium = videoPage(
            playlistItem(
                videoId = "medium",
                thumbnails = ThumbnailsDto(
                    defaultThumbnail = ThumbnailDto("default"),
                    medium = ThumbnailDto("medium"),
                ),
            ),
        ).toVideos("account", fetchedAt).single()
        val withDefault = videoPage(
            playlistItem(
                videoId = "default",
                thumbnails = ThumbnailsDto(defaultThumbnail = ThumbnailDto("default")),
            ),
        ).toVideos("account", fetchedAt).single()

        assertEquals("high", withHigh.thumbnailUrl)
        assertEquals("medium", withMedium.thumbnailUrl)
        assertEquals("default", withDefault.thumbnailUrl)
    }

    @Test
    fun dropsItemsWithMissingRequiredFields() {
        val response = PlaylistItemListResponse(
            items = listOf(
                playlistItem(videoId = "ok"),
                PlaylistItemDto(snippet = null),
                playlistItem(videoId = null),
                playlistItem(videoId = "no-title").copy(
                    snippet = snippet(publishedAt = "2026-12-01T10:00:00Z", title = " "),
                ),
                playlistItem(videoId = "bad-date").copy(
                    snippet = snippet(publishedAt = "not-a-date", videoId = "bad-date"),
                    contentDetails = PlaylistItemContentDetailsDto(videoId = "bad-date", videoPublishedAt = null),
                ),
            ),
        )

        val videos = response.toVideos("account", fetchedAt)

        assertEquals(listOf("ok"), videos.map { it.videoId })
    }

    @Test
    fun carriesAccountAndFetchTimestamps() {
        val video = videoPage(playlistItem(videoId = "video-1"))
            .toVideos("account-42", fetchedAt)
            .single()

        assertEquals("account-42", video.accountId)
        assertEquals(fetchedAt, video.fetchedAt)
        assertEquals("channel-1", video.channelId)
        assertEquals("Channel One", video.channelTitle)
        assertEquals("Title video-1", video.title)
        assertNull(video.thumbnailUrl)
        assertTrue(video.title.isNotBlank())
    }

    private fun subscription(channelId: String?, title: String?) = SubscriptionItemDto(
        snippet = SubscriptionSnippetDto(
            title = title,
            resourceId = ResourceIdDto(channelId = channelId),
        ),
    )

    private fun channelItem(id: String?, uploads: String?) = ChannelItemDto(
        id = id,
        contentDetails = ChannelContentDetailsDto(RelatedPlaylistsDto(uploads)),
    )

    private fun playlistItem(
        videoId: String?,
        publishedAt: String? = "2026-12-01T10:00:00Z",
        videoPublishedAt: String? = null,
        thumbnails: ThumbnailsDto? = null,
    ) = PlaylistItemDto(
        snippet = snippet(
            publishedAt = publishedAt,
            title = "Title $videoId",
            videoId = videoId,
            thumbnails = thumbnails,
        ),
        contentDetails = PlaylistItemContentDetailsDto(
            videoId = videoId,
            videoPublishedAt = videoPublishedAt,
        ),
    )

    private fun videoPage(vararg items: PlaylistItemDto) = PlaylistItemListResponse(items = items.toList())

    private fun snippet(
        publishedAt: String?,
        title: String = "Title",
        videoId: String? = null,
        thumbnails: ThumbnailsDto? = null,
    ) = PlaylistItemSnippetDto(
        publishedAt = publishedAt,
        channelId = "channel-1",
        channelTitle = "Channel One",
        title = title,
        thumbnails = thumbnails,
        resourceId = ResourceIdDto(videoId = videoId),
    )
}
