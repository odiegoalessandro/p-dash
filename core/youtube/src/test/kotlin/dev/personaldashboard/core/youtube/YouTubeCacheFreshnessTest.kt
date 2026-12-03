package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.model.YouTubeVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class YouTubeCacheFreshnessTest {
    private val now: Instant = Instant.parse("2026-12-02T12:00:00Z")

    @Test
    fun emptyListIsEmpty() {
        assertEquals(YouTubeFreshness.EMPTY, emptyList<YouTubeVideo>().freshness(now))
    }

    @Test
    fun recentFetchIsFresh() {
        val videos = listOf(video(fetchedAt = now.minus(Duration.ofHours(1))))

        assertEquals(YouTubeFreshness.FRESH, videos.freshness(now))
    }

    @Test
    fun fetchOlderThanSixHoursIsStale() {
        val videos = listOf(video(fetchedAt = now.minus(Duration.ofHours(7))))

        assertEquals(YouTubeFreshness.STALE, videos.freshness(now))
    }

    @Test
    fun fetchOlderThanRetentionIsExpired() {
        val videos = listOf(video(fetchedAt = now.minus(Duration.ofDays(8))))

        assertEquals(YouTubeFreshness.EXPIRED, videos.freshness(now))
    }

    @Test
    fun newestFetchedAtDecidesTheBucket() {
        val videos = listOf(
            video(fetchedAt = now.minus(Duration.ofDays(8)), videoId = "old"),
            video(fetchedAt = now.minus(Duration.ofMinutes(5)), videoId = "new"),
        )

        assertEquals(YouTubeFreshness.FRESH, videos.freshness(now))
    }

    @Test
    fun missingTimestampIsNeverFresh() {
        val missing: Instant? = null

        assertFalse(missing.isFreshCache(now))
    }

    @Test
    fun timestampJustInsideTheWindowIsFresh() {
        assertTrue(now.minus(Duration.ofHours(6)).plusSeconds(1).isFreshCache(now))
    }

    @Test
    fun timestampAtTheWindowBoundaryIsNotFresh() {
        assertFalse(now.minus(Duration.ofHours(6)).isFreshCache(now))
    }

    private fun video(
        fetchedAt: Instant,
        videoId: String = "video",
    ): YouTubeVideo = YouTubeVideo(
        accountId = "account",
        videoId = videoId,
        channelId = "channel",
        channelTitle = "Channel",
        title = "Title",
        publishedAt = fetchedAt,
        fetchedAt = fetchedAt,
    )
}
