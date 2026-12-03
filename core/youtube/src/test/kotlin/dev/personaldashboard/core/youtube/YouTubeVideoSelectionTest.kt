package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.model.YouTubeVideo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class YouTubeVideoSelectionTest {
    private val now: Instant = Instant.parse("2026-12-02T12:00:00Z")

    @Test
    fun keepsOnlyVideosFromSubscribedChannels() {
        val videos = listOf(
            video(id = "a", channelId = "subscribed"),
            video(id = "b", channelId = "unknown"),
        )

        val selected = selectVideos(videos, setOf("subscribed"))

        assertEquals(listOf("a"), selected.map { it.videoId })
    }

    @Test
    fun foldsDuplicateVideos() {
        val videos = listOf(
            video(id = "dup", channelId = "channel", minutesAgo = 10),
            video(id = "dup", channelId = "channel", minutesAgo = 20),
        )

        val selected = selectVideos(videos, setOf("channel"))

        assertEquals(1, selected.size)
        assertEquals("dup", selected.single().videoId)
    }

    @Test
    fun sortsNewestFirst() {
        val videos = listOf(
            video(id = "older", channelId = "channel", minutesAgo = 60),
            video(id = "newer", channelId = "channel", minutesAgo = 5),
        )

        val selected = selectVideos(videos, setOf("channel"))

        assertEquals(listOf("newer", "older"), selected.map { it.videoId })
    }

    @Test
    fun breaksTiesByVideoIdDescending() {
        val videos = listOf(
            video(id = "aaa", channelId = "channel", minutesAgo = 30),
            video(id = "bbb", channelId = "channel", minutesAgo = 30),
        )

        val selected = selectVideos(videos, setOf("channel"))

        assertEquals(listOf("bbb", "aaa"), selected.map { it.videoId })
    }

    @Test
    fun capsTheFeedAtTheRequestedLimit() {
        val videos = (1..5).map { index ->
            video(id = "video-$index", channelId = "channel", minutesAgo = index.toLong())
        }

        val selected = selectVideos(videos, setOf("channel"), limit = 3)

        assertEquals(3, selected.size)
        assertEquals(listOf("video-1", "video-2", "video-3"), selected.map { it.videoId })
    }

    @Test
    fun defaultsToThirtyVideos() {
        val videos = (1..35).map { index ->
            video(id = "video-$index", channelId = "channel", minutesAgo = index.toLong())
        }

        val selected = selectVideos(videos, setOf("channel"))

        assertEquals(YouTubeRepository.DEFAULT_VIDEO_LIMIT, selected.size)
    }

    private fun video(
        id: String,
        channelId: String,
        minutesAgo: Long = 0,
    ): YouTubeVideo = YouTubeVideo(
        accountId = "account",
        videoId = id,
        channelId = channelId,
        channelTitle = "Channel",
        title = "Title $id",
        publishedAt = now.minusSeconds(minutesAgo * 60),
        fetchedAt = now,
    )
}
