package dev.personaldashboard.core.youtube

import java.time.Instant

/** What a successful refresh wrote, using the injected clock for [refreshedAt]. */
data class YouTubeRefreshSummary(
    val channelCount: Int,
    val videoCount: Int,
    val refreshedAt: Instant,
    val usedCachedChannels: Boolean,
)
