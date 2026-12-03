package dev.personaldashboard.core.youtube.api

import dev.personaldashboard.core.youtube.YouTubeEndpoints
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Read-only YouTube Data API v3 surface. Uses the shared Retrofit/OkHttp client,
 * so the Authorization header is added by the network module's interceptor.
 */
internal interface YouTubeApi {
    @GET(YouTubeEndpoints.SUBSCRIPTIONS_PATH)
    suspend fun subscriptions(
        @Query("part") part: String,
        @Query("mine") mine: Boolean,
        @Query("maxResults") maxResults: Int,
        @Query("pageToken") pageToken: String?,
    ): SubscriptionListResponse

    @GET(YouTubeEndpoints.CHANNELS_PATH)
    suspend fun channels(
        @Query("part") part: String,
        @Query("id") ids: String,
    ): ChannelListResponse

    @GET(YouTubeEndpoints.PLAYLIST_ITEMS_PATH)
    suspend fun playlistItems(
        @Query("part") part: String,
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int,
        @Query("pageToken") pageToken: String?,
    ): PlaylistItemListResponse
}
