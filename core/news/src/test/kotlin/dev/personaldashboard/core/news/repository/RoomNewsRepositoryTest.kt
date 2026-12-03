package dev.personaldashboard.core.news.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.news.model.NewsFreshness
import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.source.DefaultNewsSources
import dev.personaldashboard.core.news.source.NewsSourceSeeder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomNewsRepositoryTest {
    private lateinit var database: PDashDatabase
    private lateinit var dao: NewsDao
    private lateinit var clock: MutableClock
    private lateinit var fetcher: FakeFeedFetcher
    private lateinit var parser: FakeFeedParser

    private val start: Instant = Instant.parse("2026-01-10T12:00:00Z")

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.newsDao()
        clock = MutableClock(start)
        fetcher = FakeFeedFetcher()
        parser = FakeFeedParser()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun ensureSeededInsertsEveryDefaultSourceOnlyOnce() = runTest {
        val repository = repository()

        repository.ensureSeeded()
        repository.ensureSeeded()

        assertEquals(DefaultNewsSources.sources.size, dao.observeSources().first().size)
    }

    @Test
    fun aFreshSeedPreservesAUserDisabledSource() = runTest {
        repository().ensureSeeded()
        repository().setSourceEnabled(TECH_SOURCE, false)

        repository(NewsSourceSeeder(dao)).ensureSeeded()

        assertFalse(dao.getSource(TECH_SOURCE)!!.enabled)
    }

    @Test
    fun categoryObservedBeforeAnyRefreshIsEmptyAndExpired() = runTest {
        val repository = repository()
        repository.ensureSeeded()

        val feed = repository.observeCategory(NewsCategory.TECHNOLOGY).first()

        assertTrue(feed.articles.isEmpty())
        assertNull(feed.lastFetchedAt)
        assertEquals(NewsFreshness.EXPIRED, feed.freshness)
        assertTrue(feed.hasEnabledSources)
    }

    @Test
    fun refreshStoresOneArticlePerCategoryAndStampsTheFetchTime() = runTest {
        parser.fallback = { successfulFeed(feedItem("a")) }
        val repository = repository()

        val summary = repository.refresh()

        assertEquals(DefaultNewsSources.sources.size, summary.successCount)
        assertTrue(summary.failures.isEmpty())
        val feed = repository.observeCategory(NewsCategory.TECHNOLOGY).first()
        assertEquals(1, feed.articles.size)
        assertEquals(start, feed.lastFetchedAt)
        assertEquals(NewsFreshness.FRESH, feed.freshness)
        assertEquals("G1 Tecnologia", feed.sourceNames[TECH_SOURCE])
    }

    @Test
    fun refreshingOneCategoryFetchesOnlyItsSources() = runTest {
        val repository = repository()

        val summary = repository.refresh(NewsCategory.ECONOMY)

        assertEquals(2, summary.successCount)
        assertEquals(
            setOf(sourceUrl("g1_economia"), sourceUrl("infomoney")),
            fetcher.fetchedUrls.toSet(),
        )
    }

    @Test
    fun refreshSkipsDisabledSources() = runTest {
        val repository = repository()
        repository.ensureSeeded()
        repository.setSourceEnabled(TECH_SOURCE, false)

        val summary = repository.refresh()

        assertEquals(DefaultNewsSources.sources.size - 1, summary.successCount)
        assertFalse(sourceUrl(TECH_SOURCE) in fetcher.fetchedUrls)
    }

    @Test
    fun repeatedRefreshesDoNotDuplicateArticles() = runTest {
        parser.fallback = { successfulFeed(feedItem("a"), feedItem("b")) }
        val repository = repository()

        repository.refresh()
        clock.current = start.plus(10, ChronoUnit.MINUTES)
        repository.refresh()

        assertEquals(2, repository.observeCategory(NewsCategory.TECHNOLOGY).first().articles.size)
    }

    @Test
    fun aCategoryKeepsAtMostTwentyArticles() = runTest {
        parser.fallback = { successfulFeed(*(1..25).map { feedItem("n$it") }.toTypedArray()) }
        val repository = repository()

        repository.refresh()

        assertEquals(NewsRepository.CATEGORY_LIMIT, dao.latest(NewsCategory.TECHNOLOGY, 100).size)
    }

    @Test
    fun articlesOlderThanSevenDaysArePruned() = runTest {
        val stale = feedItem("stale", start.minus(8, ChronoUnit.DAYS))
        parser.fallback = { successfulFeed(stale, feedItem("fresh")) }
        val repository = repository()

        repository.refresh()

        val titles = repository.observeCategory(NewsCategory.TECHNOLOGY).first().articles.map { it.title }
        assertFalse("Título stale" in titles)
        assertTrue("Título fresh" in titles)
    }

    @Test
    fun disablingEverySourceOfACategoryKeepsItsCachedArticles() = runTest {
        parser.fallback = { successfulFeed(feedItem("a")) }
        val repository = repository()
        repository.refresh()

        repository.setSourceEnabled(TECH_SOURCE, false)
        repository.setSourceEnabled("tecmundo", false)

        val feed = repository.observeCategory(NewsCategory.TECHNOLOGY).first()
        assertFalse(feed.hasEnabledSources)
        assertEquals(1, feed.articles.size)
    }

    @Test
    fun freshnessMovesFromFreshToStaleToExpired() = runTest {
        val repository = repository()
        repository.refresh()

        clock.current = start.plus(90, ChronoUnit.MINUTES)
        assertEquals(NewsFreshness.STALE, repository.observeCategory(NewsCategory.TECHNOLOGY).first().freshness)

        clock.current = start.plus(200, ChronoUnit.MINUTES)
        assertEquals(NewsFreshness.EXPIRED, repository.observeCategory(NewsCategory.TECHNOLOGY).first().freshness)
    }

    private fun repository(seeder: NewsSourceSeeder = NewsSourceSeeder(dao)): RoomNewsRepository =
        RoomNewsRepository(dao, database, fetcher, parser, clock, seeder)
}
