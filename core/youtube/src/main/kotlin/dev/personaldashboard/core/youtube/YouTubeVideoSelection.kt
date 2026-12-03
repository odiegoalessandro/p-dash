package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.model.YouTubeVideo

/**
 * Keeps only uploads from channels the account still subscribes to, folds
 * duplicate videos, sorts newest-first with a stable id tiebreak and caps the
 * list at [limit] so the cache never becomes an unbounded feed.
 */
internal fun selectVideos(
    videos: List<YouTubeVideo>,
    subscribedChannelIds: Set<String>,
    limit: Int = YouTubeRepository.DEFAULT_VIDEO_LIMIT,
): List<YouTubeVideo> =
    videos.asSequence()
        .filter { it.channelId in subscribedChannelIds }
        .distinctBy { it.videoId }
        .sortedWith(
            compareByDescending<YouTubeVideo> { it.publishedAt }
                .thenByDescending { it.videoId },
        )
        .take(limit)
        .toList()
