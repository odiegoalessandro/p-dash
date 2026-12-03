package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant

/** Cached upload metadata only; playback always happens on YouTube. */
@Entity(
    tableName = "youtube_videos",
    primaryKeys = ["accountId", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["accountId", "publishedAt"]),
    ],
)
data class YouTubeVideoEntity(
    val accountId: String,
    val videoId: String,
    val channelId: String,
    val channelTitle: String,
    val title: String,
    val publishedAt: Instant,
    val fetchedAt: Instant,
    val thumbnailUrl: String?,
)
