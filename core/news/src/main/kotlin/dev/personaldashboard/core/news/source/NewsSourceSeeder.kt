package dev.personaldashboard.core.news.source

import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.database.mapper.toEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Inserts the verified defaults only when their stable id is still absent, so a
 * seed never overwrites a user edit and running it twice is harmless.
 */
@Singleton
class NewsSourceSeeder @Inject constructor(private val newsDao: NewsDao) {
    private val mutex = Mutex()
    private var seeded = false

    suspend fun seed() {
        mutex.withLock {
            if (!seeded) {
                DefaultNewsSources.sources.forEach { source ->
                    if (newsDao.getSource(source.id) == null) {
                        newsDao.upsertSource(source.toEntity())
                    }
                }
                seeded = true
            }
        }
    }
}
