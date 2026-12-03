package dev.personaldashboard.core.news.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.news.fetch.FeedFetchResult
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.parser.FeedParseResult
import dev.personaldashboard.core.news.source.DefaultNewsSources
import dev.personaldashboard.core.news.source.NewsSourceSeeder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
class RoomNewsRepositoryFailureTest {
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
    fun aFailedSourceKeepsItsCacheAndRecordsTheError() = runTest {
        parser.fallback = { successfulFeed(feedItem("a")) }
        val repository = repository()
        repository.refresh()
        clock.current = start.plus(1, ChronoUnit.HOURS)
        fetcher.results[sourceUrl(TECH_SOURCE)] = FeedFetchResult.HttpError(NewsFailureKind.NOT_FOUND)

        val summary = repository.refresh()

        assertEquals(DefaultNewsSources.sources.size - 1, summary.successCount)
        assertEquals(1, summary.failureCount)
        val failure = summary.failures.single()
        assertEquals(TECH_SOURCE, failure.sourceId)
        assertEquals(NewsFailureKind.NOT_FOUND, failure.kind)
        assertEquals("NOT_FOUND", dao.getSource(TECH_SOURCE)!!.lastError)
        assertEquals(1, repository.observeCategory(NewsCategory.TECHNOLOGY).first().articles.size)
    }

    @Test
    fun aConnectivityFailureIsFlaggedInTheSummary() = runTest {
        val repository = repository()
        seedOnlyTechnology(repository)
        fetcher.results[sourceUrl(TECH_SOURCE)] = FeedFetchResult.HttpError(NewsFailureKind.CONNECTIVITY)

        val summary = repository.refresh()

        assertEquals(NewsFailureKind.CONNECTIVITY, summary.failures.single().kind)
        assertTrue(summary.hasConnectivityFailure)
    }

    @Test
    fun aPayloadTooLargeFetchMapsToItsKind() = runTest {
        val kind = failureKindForFetch(FeedFetchResult.PayloadTooLarge)

        assertEquals(NewsFailureKind.PAYLOAD_TOO_LARGE, kind)
    }

    @Test
    fun aDoctypeRejectedFetchMapsToUnsafeDocument() = runTest {
        val kind = failureKindForFetch(FeedFetchResult.DoctypeRejected)

        assertEquals(NewsFailureKind.UNSAFE_DOCUMENT, kind)
    }

    @Test
    fun anEmptyBodyFetchMapsToEmptyBody() = runTest {
        val kind = failureKindForFetch(FeedFetchResult.EmptyBody)

        assertEquals(NewsFailureKind.EMPTY_BODY, kind)
    }

    @Test
    fun invalidXmlMapsToMalformedXml() = runTest {
        val kind = failureKindForParse(FeedParseResult.InvalidXml)

        assertEquals(NewsFailureKind.MALFORMED_XML, kind)
    }

    @Test
    fun anUnsupportedFormatMapsToItsKind() = runTest {
        val kind = failureKindForParse(FeedParseResult.UnsupportedFormat)

        assertEquals(NewsFailureKind.UNSUPPORTED_FORMAT, kind)
    }

    @Test
    fun aDoctypeRejectedParseMapsToUnsafeDocument() = runTest {
        val kind = failureKindForParse(FeedParseResult.DoctypeRejected)

        assertEquals(NewsFailureKind.UNSAFE_DOCUMENT, kind)
    }

    private suspend fun failureKindForFetch(result: FeedFetchResult): NewsFailureKind {
        val repository = repository()
        seedOnlyTechnology(repository)
        fetcher.results[sourceUrl(TECH_SOURCE)] = result
        return repository.refresh().failures.single().kind
    }

    private suspend fun failureKindForParse(result: FeedParseResult): NewsFailureKind {
        val repository = repository()
        seedOnlyTechnology(repository)
        parser.results[sourceUrl(TECH_SOURCE)] = result
        return repository.refresh().failures.single().kind
    }

    private suspend fun seedOnlyTechnology(repository: NewsRepository) {
        repository.ensureSeeded()
        DefaultNewsSources.sources
            .filter { it.id != TECH_SOURCE }
            .forEach { repository.setSourceEnabled(it.id, false) }
    }

    private fun repository(seeder: NewsSourceSeeder = NewsSourceSeeder(dao)): RoomNewsRepository =
        RoomNewsRepository(dao, database, fetcher, parser, clock, seeder)
}
