package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import java.time.Instant

/** A configurable RSS/Atom source. News is global, not account-scoped. */
@Entity(tableName = "news_sources")
data class NewsSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val category: NewsCategory,
    val format: NewsFeedFormat,
    val enabled: Boolean,
    val lastFetchedAt: Instant?,
    val lastError: String?,
)
