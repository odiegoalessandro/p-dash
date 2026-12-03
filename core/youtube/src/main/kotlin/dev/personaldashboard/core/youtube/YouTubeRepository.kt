package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.model.YouTubeChannel
import dev.personaldashboard.core.model.YouTubeVideo
import kotlinx.coroutines.flow.Flow

/**
 * Room-first, account-scoped YouTube metadata cache. Observers always read the
 * local cache; only [refresh] touches the network, and a failed refresh leaves
 * the previous cache intact.
 */
interface YouTubeRepository {
    fun observeChannels(accountId: String): Flow<List<YouTubeChannel>>

    fun observeRecentVideos(
        accountId: String,
        limit: Int = DEFAULT_VIDEO_LIMIT,
    ): Flow<List<YouTubeVideo>>

    suspend fun refresh(accountId: String): IntegrationsResult<YouTubeRefreshSummary>

    companion object {
        const val DEFAULT_VIDEO_LIMIT = 30
    }
}
