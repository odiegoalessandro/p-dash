package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant

/** A subscribed channel cached per account, including its uploads playlist. */
@Entity(
    tableName = "youtube_channels",
    primaryKeys = ["accountId", "channelId"],
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["accountId"])],
)
data class YouTubeChannelEntity(
    val accountId: String,
    val channelId: String,
    val title: String,
    val uploadsPlaylistId: String?,
    val fetchedAt: Instant?,
)
