package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.entity.YouTubeVideoEntity
import dev.personaldashboard.core.model.YouTubeChannel
import dev.personaldashboard.core.model.YouTubeVideo

fun YouTubeChannelEntity.toDomain(): YouTubeChannel = YouTubeChannel(
    accountId = accountId,
    channelId = channelId,
    title = title,
    uploadsPlaylistId = uploadsPlaylistId,
    fetchedAt = fetchedAt,
)

fun YouTubeChannel.toEntity(): YouTubeChannelEntity = YouTubeChannelEntity(
    accountId = accountId,
    channelId = channelId,
    title = title,
    uploadsPlaylistId = uploadsPlaylistId,
    fetchedAt = fetchedAt,
)

fun YouTubeVideoEntity.toDomain(): YouTubeVideo = YouTubeVideo(
    accountId = accountId,
    videoId = videoId,
    channelId = channelId,
    channelTitle = channelTitle,
    title = title,
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
    thumbnailUrl = thumbnailUrl,
)

fun YouTubeVideo.toEntity(): YouTubeVideoEntity = YouTubeVideoEntity(
    accountId = accountId,
    videoId = videoId,
    channelId = channelId,
    channelTitle = channelTitle,
    title = title,
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
    thumbnailUrl = thumbnailUrl,
)
