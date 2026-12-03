package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.model.NewsCategory
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** News sources and their cached headlines; retention only touches this cache. */
@Dao
interface NewsDao {
    @Upsert
    suspend fun upsertSource(source: NewsSourceEntity)

    @Query("SELECT * FROM news_sources ORDER BY category, name, id")
    fun observeSources(): Flow<List<NewsSourceEntity>>

    @Query("SELECT * FROM news_sources WHERE enabled = 1 ORDER BY category, name, id")
    suspend fun enabledSources(): List<NewsSourceEntity>

    @Query("SELECT * FROM news_sources WHERE id = :sourceId")
    suspend fun getSource(sourceId: String): NewsSourceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItems(items: List<NewsItemEntity>)

    @Query(
        "SELECT * FROM news_items WHERE category = :category " +
            "ORDER BY COALESCE(publishedAt, fetchedAt) DESC, id DESC LIMIT :limit",
    )
    fun observeLatest(category: NewsCategory, limit: Int): Flow<List<NewsItemEntity>>

    @Query(
        "SELECT * FROM news_items WHERE category = :category " +
            "ORDER BY COALESCE(publishedAt, fetchedAt) DESC, id DESC LIMIT :limit",
    )
    suspend fun latest(category: NewsCategory, limit: Int): List<NewsItemEntity>

    @Query("DELETE FROM news_items WHERE COALESCE(publishedAt, fetchedAt) < :cutoff")
    suspend fun deleteExpired(cutoff: Instant)

    @Query(
        "DELETE FROM news_items WHERE category = :category AND id NOT IN (" +
            "SELECT id FROM news_items WHERE category = :category " +
            "ORDER BY COALESCE(publishedAt, fetchedAt) DESC, id DESC LIMIT :keep)",
    )
    suspend fun deleteBeyondCategoryLimit(category: NewsCategory, keep: Int)
}
