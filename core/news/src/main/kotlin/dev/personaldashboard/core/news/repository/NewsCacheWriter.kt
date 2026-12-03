package dev.personaldashboard.core.news.repository

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.parser.ParsedFeedItem
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Writes one source's parsed items and fetch outcome atomically, and applies
 * the 7-day retention plus the per-category cap afterwards.
 */
internal class NewsCacheWriter(
    private val newsDao: NewsDao,
    private val database: PDashDatabase,
) {
    suspend fun store(source: NewsSourceEntity, items: List<ParsedFeedItem>, fetchedAt: Instant) {
        val entities = items
            .mapNotNull { it.toEntity(source, fetchedAt) }
            .distinctBy(NewsItemEntity::id)
        database.withTransaction {
            newsDao.insertItems(entities)
            newsDao.upsertSource(source.copy(lastFetchedAt = fetchedAt, lastError = null))
        }
    }

    suspend fun markFailure(source: NewsSourceEntity, kind: NewsFailureKind) {
        newsDao.upsertSource(source.copy(lastError = kind.name))
    }

    suspend fun prune(category: NewsCategory?, now: Instant) {
        newsDao.deleteExpired(now.minus(RETENTION_DAYS, ChronoUnit.DAYS))
        val categories = category?.let { listOf(it) } ?: NewsCategory.entries
        categories.forEach { newsDao.deleteBeyondCategoryLimit(it, NewsRepository.CATEGORY_LIMIT) }
    }
}

private const val RETENTION_DAYS = 7L

private fun ParsedFeedItem.toEntity(source: NewsSourceEntity, fetchedAt: Instant): NewsItemEntity? {
    val missingVisibility = title.isBlank() && link.isBlank()
    return if (missingVisibility) {
        null
    } else {
        NewsItemEntity(
            id = StableIds.forArticle(source.category, identity),
            sourceId = source.id,
            category = source.category,
            title = title,
            summary = summary,
            link = link,
            publishedAt = publishedAt,
            fetchedAt = fetchedAt,
        )
    }
}
