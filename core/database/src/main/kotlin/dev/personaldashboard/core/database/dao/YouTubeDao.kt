package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.entity.YouTubeVideoEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Account-scoped YouTube metadata cache. */
@Dao
interface YouTubeDao {
    @Upsert
    suspend fun upsertChannels(channels: List<YouTubeChannelEntity>)

    @Query("SELECT * FROM youtube_channels WHERE accountId = :accountId ORDER BY title, channelId")
    fun observeChannels(accountId: String): Flow<List<YouTubeChannelEntity>>

    @Query("SELECT * FROM youtube_channels WHERE accountId = :accountId ORDER BY title, channelId")
    suspend fun getChannels(accountId: String): List<YouTubeChannelEntity>

    @Query("DELETE FROM youtube_channels WHERE accountId = :accountId")
    suspend fun deleteChannels(accountId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<YouTubeVideoEntity>)

    @Query(
        "SELECT * FROM youtube_videos WHERE accountId = :accountId " +
            "ORDER BY publishedAt DESC, videoId DESC LIMIT :limit",
    )
    fun observeRecentVideos(accountId: String, limit: Int): Flow<List<YouTubeVideoEntity>>

    @Query("DELETE FROM youtube_videos WHERE accountId = :accountId AND fetchedAt < :cutoff")
    suspend fun deleteExpiredVideos(accountId: String, cutoff: Instant)

    @Query("DELETE FROM youtube_videos WHERE accountId = :accountId")
    suspend fun deleteVideos(accountId: String)
}
