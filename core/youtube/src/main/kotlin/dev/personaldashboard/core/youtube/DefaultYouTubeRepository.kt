package dev.personaldashboard.core.youtube

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.YouTubeDao
import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.model.YouTubeChannel
import dev.personaldashboard.core.model.YouTubeVideo
import dev.personaldashboard.core.youtube.api.SubscribedChannel
import dev.personaldashboard.core.youtube.api.YouTubeApi
import dev.personaldashboard.core.youtube.api.toSubscribedChannels
import dev.personaldashboard.core.youtube.api.toUploadsByChannelId
import dev.personaldashboard.core.youtube.api.toVideos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Room-first implementation of [YouTubeRepository]. Refresh orchestrates the
 * three cheap read endpoints in quota order, caches channel metadata for seven
 * days, merges newest uploads across every subscribed channel and prunes any
 * cached metadata older than the retention window. No audiovisual content is
 * stored, and no search/recommendation endpoint is used.
 */
internal class DefaultYouTubeRepository @Inject constructor(
    private val api: YouTubeApi,
    private val database: PDashDatabase,
    private val errorMapper: YouTubeErrorMapper,
    private val clock: Clock,
) : YouTubeRepository {

    private val dao: YouTubeDao = database.youtubeDao()

    override fun observeChannels(accountId: String): Flow<List<YouTubeChannel>> =
        dao.observeChannels(accountId).map { rows -> rows.map { it.toDomain() } }

    override fun observeRecentVideos(accountId: String, limit: Int): Flow<List<YouTubeVideo>> =
        dao.observeRecentVideos(accountId, limit).map { rows -> rows.map { it.toDomain() } }

    override suspend fun refresh(accountId: String): IntegrationsResult<YouTubeRefreshSummary> =
        try {
            performRefresh(accountId)
        } catch (failure: YouTubeRemoteFailure) {
            IntegrationsResult.Failure(failure.failure)
        }

    private suspend fun performRefresh(accountId: String): IntegrationsResult<YouTubeRefreshSummary> {
        val now = Instant.now(clock)
        val cached = dao.getChannels(accountId)
        val cacheUsable = cached.isNotEmpty() && cached.all { it.fetchedAt.isFreshCache(now) }
        val channels = if (cacheUsable) cached else fetchSubscriptions(accountId, now)
        if (channels.isEmpty() && !cacheUsable) {
            database.withTransaction {
                dao.deleteVideos(accountId)
                dao.deleteChannels(accountId)
            }
            return IntegrationsResult.Success(YouTubeRefreshSummary(0, 0, now, usedCachedChannels = false))
        }
        val resolved = resolveUploads(channels, now)
        val videos = collectVideos(accountId, resolved, now)
        persist(accountId, resolved, videos, now)
        return IntegrationsResult.Success(
            YouTubeRefreshSummary(
                channelCount = resolved.size,
                videoCount = videos.size,
                refreshedAt = now,
                usedCachedChannels = cacheUsable,
            ),
        )
    }

    private suspend fun fetchSubscriptions(
        accountId: String,
        fetchedAt: Instant,
    ): List<YouTubeChannelEntity> {
        val found = mutableListOf<SubscribedChannel>()
        var pageToken: String? = null
        var pageCount = 0
        do {
            val response = call {
                api.subscriptions(
                    part = YouTubeEndpoints.SUBSCRIPTIONS_PART,
                    mine = true,
                    maxResults = YouTubeEndpoints.SUBSCRIPTIONS_PAGE_SIZE,
                    pageToken = pageToken,
                )
            }
            found += response.toSubscribedChannels()
            pageToken = response.nextPageToken
            pageCount++
        } while (
            pageToken != null &&
            pageCount < YouTubeEndpoints.MAX_SUBSCRIPTION_PAGES &&
            found.size < YouTubeEndpoints.MAX_CHANNEL_COUNT
        )
        return found
            .distinctBy { it.channelId }
            .take(YouTubeEndpoints.MAX_CHANNEL_COUNT)
            .map { channel ->
                YouTubeChannelEntity(
                    accountId = accountId,
                    channelId = channel.channelId,
                    title = channel.title,
                    uploadsPlaylistId = null,
                    fetchedAt = fetchedAt,
                )
            }
    }

    private suspend fun resolveUploads(
        channels: List<YouTubeChannelEntity>,
        now: Instant,
    ): List<YouTubeChannelEntity> {
        val pending = channels.filter { it.uploadsPlaylistId == null || !it.fetchedAt.isFreshCache(now) }
        if (pending.isEmpty()) return channels
        val uploads = mutableMapOf<String, String>()
        pending.map { it.channelId }
            .chunked(YouTubeEndpoints.CHANNELS_BATCH_SIZE)
            .forEach { batch ->
                val response = call {
                    api.channels(
                        part = YouTubeEndpoints.CHANNELS_PART,
                        ids = batch.joinToString(separator = ","),
                    )
                }
                uploads.putAll(response.toUploadsByChannelId())
            }
        return channels.map { channel ->
            val uploadsPlaylistId = uploads[channel.channelId]
            if (uploadsPlaylistId == null) {
                channel
            } else {
                channel.copy(uploadsPlaylistId = uploadsPlaylistId, fetchedAt = now)
            }
        }
    }

    private suspend fun collectVideos(
        accountId: String,
        channels: List<YouTubeChannelEntity>,
        fetchedAt: Instant,
    ): List<YouTubeVideo> {
        val playlists = channels.mapNotNull { channel ->
            val playlistId = channel.uploadsPlaylistId ?: return@mapNotNull null
            playlistId to channel.channelId
        }
        val firstPages = playlists.map { (playlistId, channelId) ->
            fetchPage(
                accountId = accountId,
                channelId = channelId,
                playlistId = playlistId,
                pageToken = null,
                fetchedAt = fetchedAt,
            )
        }
        var merged = firstPages.flatMap { it.videos }
        if (merged.distinctBy { it.videoId }.size < YouTubeEndpoints.MAX_VIDEO_COUNT) {
            val secondPages = firstPages
                .filter { it.nextPageToken != null }
                .map { page ->
                    fetchPage(
                        accountId = accountId,
                        channelId = page.channelId,
                        playlistId = page.playlistId,
                        pageToken = page.nextPageToken,
                        fetchedAt = fetchedAt,
                    )
                }
            merged = merged + secondPages.flatMap { it.videos }
        }
        return selectVideos(merged, channels.map { it.channelId }.toSet())
    }

    private suspend fun fetchPage(
        accountId: String,
        channelId: String,
        playlistId: String,
        pageToken: String?,
        fetchedAt: Instant,
    ): FetchedPage =
        try {
            val response = call {
                api.playlistItems(
                    part = YouTubeEndpoints.PLAYLIST_ITEMS_PART,
                    playlistId = playlistId,
                    maxResults = YouTubeEndpoints.PLAYLIST_PAGE_SIZE,
                    pageToken = pageToken,
                )
            }
            FetchedPage(
                channelId = channelId,
                playlistId = playlistId,
                nextPageToken = response.nextPageToken,
                videos = response.toVideos(accountId, fetchedAt),
            )
        } catch (failure: YouTubeRemoteFailure) {
            if (failure.failure == YouTubeFailure.NotFound) {
                FetchedPage(channelId, playlistId, nextPageToken = null, videos = emptyList())
            } else {
                throw failure
            }
        }

    private suspend fun persist(
        accountId: String,
        channels: List<YouTubeChannelEntity>,
        videos: List<YouTubeVideo>,
        now: Instant,
    ) {
        database.withTransaction {
            dao.upsertChannels(channels)
            dao.upsertVideos(videos.map { it.toEntity() })
            dao.deleteExpiredVideos(accountId, now.minus(YouTubeCachePolicy.RETENTION))
        }
    }

    private suspend fun <T> call(block: suspend () -> T): T =
        try {
            block()
        } catch (error: HttpException) {
            throw YouTubeRemoteFailure(errorMapper.map(error))
        } catch (error: SerializationException) {
            throw YouTubeRemoteFailure(YouTubeFailure.MalformedResponse)
        } catch (error: IOException) {
            throw YouTubeRemoteFailure(YouTubeFailure.NetworkUnavailable)
        }

    private data class FetchedPage(
        val channelId: String,
        val playlistId: String,
        val nextPageToken: String?,
        val videos: List<YouTubeVideo>,
    )
}
