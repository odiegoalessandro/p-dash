package dev.personaldashboard.core.youtube.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Tolerant DTOs for the fields we consume. Every collection and nested object is
 * nullable or defaulted so unknown and missing fields never break decoding; the
 * shared Json instance also ignores unknown keys.
 */
@Serializable
internal data class SubscriptionListResponse(
    val nextPageToken: String? = null,
    val items: List<SubscriptionItemDto> = emptyList(),
)

@Serializable
internal data class SubscriptionItemDto(
    val snippet: SubscriptionSnippetDto? = null,
)

@Serializable
internal data class SubscriptionSnippetDto(
    val title: String? = null,
    val resourceId: ResourceIdDto? = null,
)

@Serializable
internal data class ResourceIdDto(
    val channelId: String? = null,
    val videoId: String? = null,
)

@Serializable
internal data class ChannelListResponse(
    val items: List<ChannelItemDto> = emptyList(),
)

@Serializable
internal data class ChannelItemDto(
    val id: String? = null,
    val contentDetails: ChannelContentDetailsDto? = null,
)

@Serializable
internal data class ChannelContentDetailsDto(
    val relatedPlaylists: RelatedPlaylistsDto? = null,
)

@Serializable
internal data class RelatedPlaylistsDto(
    val uploads: String? = null,
)

@Serializable
internal data class PlaylistItemListResponse(
    val nextPageToken: String? = null,
    val items: List<PlaylistItemDto> = emptyList(),
)

@Serializable
internal data class PlaylistItemDto(
    val snippet: PlaylistItemSnippetDto? = null,
    val contentDetails: PlaylistItemContentDetailsDto? = null,
)

@Serializable
internal data class PlaylistItemSnippetDto(
    val publishedAt: String? = null,
    val channelId: String? = null,
    val channelTitle: String? = null,
    val title: String? = null,
    val thumbnails: ThumbnailsDto? = null,
    val resourceId: ResourceIdDto? = null,
)

@Serializable
internal data class PlaylistItemContentDetailsDto(
    val videoId: String? = null,
    val videoPublishedAt: String? = null,
)

@Serializable
internal data class ThumbnailsDto(
    @SerialName("default") val defaultThumbnail: ThumbnailDto? = null,
    val medium: ThumbnailDto? = null,
    val high: ThumbnailDto? = null,
)

@Serializable
internal data class ThumbnailDto(
    val url: String? = null,
)
