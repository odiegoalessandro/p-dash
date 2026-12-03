package dev.personaldashboard.feature.youtube

import dev.personaldashboard.core.youtube.YouTubeFreshness

/**
 * Render-ready YouTube state. Videos always come from the Room cache, so a failed
 * refresh only adds [failure] and keeps the last known videos on screen.
 */
data class YouTubeUiState(
    val loading: Boolean = true,
    val hasAccount: Boolean = false,
    val videos: List<YouTubeVideoUi> = emptyList(),
    val groups: List<YouTubeChannelGroupUi> = emptyList(),
    val channels: List<YouTubeChannelOptionUi> = emptyList(),
    val selectedChannelId: String? = null,
    val refreshing: Boolean = false,
    val freshness: YouTubeFreshness? = null,
    val updatedAtLabel: String? = null,
    val failure: YouTubeUiFailure? = null,
) {
    /** True only after Room produced its first cache read and the cache is empty. */
    val isEmpty: Boolean
        get() = !loading && hasAccount && videos.isEmpty()

    /** Drives the actionable quota notice; retrying cannot help until the reset. */
    val quotaExceeded: Boolean
        get() = failure == YouTubeUiFailure.QUOTA_EXCEEDED
}

/** One cached upload, ready to render; playback always opens on YouTube. */
data class YouTubeVideoUi(
    val videoId: String,
    val channelId: String,
    val channelTitle: String,
    val title: String,
    val publishedAtLabel: String,
    val thumbnailUrl: String?,
    val watchUrl: String,
)

/** Videos grouped under their channel so the section can label the source. */
data class YouTubeChannelGroupUi(
    val channelId: String,
    val channelTitle: String,
    val videos: List<YouTubeVideoUi>,
)

/** A subscribed channel offered by the feed's channel filter. */
data class YouTubeChannelOptionUi(
    val channelId: String,
    val channelTitle: String,
)

/** Safe, user-facing classification of a failed refresh. */
enum class YouTubeUiFailure {
    OFFLINE,
    RATE_LIMITED,
    QUOTA_EXCEEDED,
    UNAUTHORIZED,
    REFRESH_FAILED,
}
