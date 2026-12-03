package dev.personaldashboard.core.model

import java.time.Instant

/**
 * One channel the signed-in account subscribes to. [uploadsPlaylistId] caches
 * the channel's uploads playlist so video refreshes cost one quota unit per
 * channel instead of a search call.
 */
data class YouTubeChannel(
    val accountId: String,
    val channelId: String,
    val title: String,
    val uploadsPlaylistId: String? = null,
    val fetchedAt: Instant? = null,
)

/** A recent upload. Only metadata is stored; playback happens on YouTube. */
data class YouTubeVideo(
    val accountId: String,
    val videoId: String,
    val channelId: String,
    val channelTitle: String,
    val title: String,
    val publishedAt: Instant,
    val fetchedAt: Instant,
    val thumbnailUrl: String? = null,
)
