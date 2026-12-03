package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.NewsCategory
import java.time.Instant

/**
 * A cached headline. Ordering and retention fall back to [fetchedAt] when the
 * source publishes no parseable date; full article text is never stored.
 */
@Entity(
    tableName = "news_items",
    foreignKeys = [
        ForeignKey(
            entity = NewsSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sourceId"]),
        Index(value = ["category", "publishedAt"]),
    ],
)
data class NewsItemEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val category: NewsCategory,
    val title: String,
    val summary: String,
    val link: String,
    val publishedAt: Instant?,
    val fetchedAt: Instant,
)
