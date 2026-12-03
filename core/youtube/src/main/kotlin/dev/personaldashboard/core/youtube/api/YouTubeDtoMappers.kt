package dev.personaldashboard.core.youtube.api

import dev.personaldashboard.core.model.YouTubeVideo
import java.time.Instant

/** A subscribed channel as returned by subscriptions.list. */
internal data class SubscribedChannel(
    val channelId: String,
    val title: String,
)

internal fun SubscriptionListResponse.toSubscribedChannels(): List<SubscribedChannel> =
    items.mapNotNull { item ->
        val channelId = item.snippet?.resourceId?.channelId ?: return@mapNotNull null
        val title = item.snippet.title?.takeIf { it.isNotBlank() } ?: channelId
        SubscribedChannel(channelId = channelId, title = title)
    }

internal fun ChannelListResponse.toUploadsByChannelId(): Map<String, String> =
    items.mapNotNull { item ->
        val channelId = item.id ?: return@mapNotNull null
        val uploads = item.contentDetails?.relatedPlaylists?.uploads ?: return@mapNotNull null
        channelId to uploads
    }.toMap()

/**
 * Maps one playlistItems page to metadata-only rows. Uploads playlists are
 * newest-first, but sorting happens after merging every channel's page.
 */
internal fun PlaylistItemListResponse.toVideos(accountId: String, fetchedAt: Instant): List<YouTubeVideo> =
    items.mapNotNull { item ->
        val snippet = item.snippet ?: return@mapNotNull null
        val videoId = item.contentDetails?.videoId
            ?: snippet.resourceId?.videoId
            ?: return@mapNotNull null
        val channelId = snippet.channelId ?: return@mapNotNull null
        val title = snippet.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val publishedText = item.contentDetails?.videoPublishedAt ?: snippet.publishedAt
        val publishedAt = publishedText?.toInstantOrNull() ?: return@mapNotNull null
        YouTubeVideo(
            accountId = accountId,
            videoId = videoId,
            channelId = channelId,
            channelTitle = snippet.channelTitle.orEmpty(),
            title = title,
            publishedAt = publishedAt,
            fetchedAt = fetchedAt,
            thumbnailUrl = snippet.thumbnails?.bestUrl(),
        )
    }

private fun ThumbnailsDto.bestUrl(): String? =
    high?.url?.takeIf { it.isNotBlank() }
        ?: medium?.url?.takeIf { it.isNotBlank() }
        ?: defaultThumbnail?.url?.takeIf { it.isNotBlank() }

private fun String.toInstantOrNull(): Instant? =
    runCatching { Instant.parse(this) }.getOrNull()
