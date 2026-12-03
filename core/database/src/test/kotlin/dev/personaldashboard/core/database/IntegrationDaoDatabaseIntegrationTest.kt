package dev.personaldashboard.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.model.NewsCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntegrationDaoDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun weatherLocationsAndLatestSnapshotAreStored() = runTest {
        seedWeatherLocation()
        val dao = database.weatherDao()
        dao.upsertLocation(weatherLocationEntity(id = "santo-amaro", name = "Santo Amaro", sortOrder = 0))
        dao.upsertLocation(weatherLocationEntity(id = "sorocaba", sortOrder = 1))
        dao.upsertLocation(weatherLocationEntity(id = "disabled", sortOrder = 2, enabled = false))

        assertEquals(
            listOf("santo-amaro", "sorocaba", "disabled"),
            dao.observeLocations().first().map { it.id },
        )
        assertEquals(listOf("santo-amaro", "sorocaba"), dao.enabledLocations().map { it.id })
        assertEquals("Sorocaba", dao.getLocation("sorocaba")?.name)

        // Only one snapshot per location is retained; the newer fetch wins.
        dao.upsertSnapshot(weatherSnapshotEntity(currentTempC = 20.0))
        dao.upsertSnapshot(
            weatherSnapshotEntity(
                fetchedAt = NOW.plusSeconds(600),
                currentTempC = 25.0,
            ),
        )

        assertEquals(25.0, dao.getSnapshot("sorocaba")?.currentTempC ?: 0.0, 0.001)
        assertEquals(25.0, dao.observeSnapshot("sorocaba").first()?.currentTempC ?: 0.0, 0.001)

        dao.deleteSnapshot("sorocaba")

        assertNull(dao.getSnapshot("sorocaba"))
    }

    @Test
    fun forecastSlotsAreReplacedAndDeletedByLocation() = runTest {
        seedWeatherLocation()
        val dao = database.weatherForecastDao()
        val secondHour = NOW.plusSeconds(3_600)
        dao.insertHourly(
            listOf(
                weatherHourlyEntity(validAt = NOW, temperatureC = 20.0),
                weatherHourlyEntity(validAt = secondHour, temperatureC = 21.0),
            ),
        )
        dao.insertHourly(listOf(weatherHourlyEntity(validAt = NOW, temperatureC = 22.0)))

        assertEquals(2, dao.observeHourly("sorocaba").first().size)
        assertEquals(22.0, dao.hourlyFrom("sorocaba", NOW).first().temperatureC ?: 0.0, 0.001)

        dao.insertDaily(
            listOf(
                weatherDailyEntity(date = LocalDate.of(2026, 1, 2)),
                weatherDailyEntity(date = LocalDate.of(2026, 1, 3)),
            ),
        )

        assertEquals(
            listOf(LocalDate.of(2026, 1, 3)),
            dao.dailyFrom("sorocaba", LocalDate.of(2026, 1, 3)).map { it.date },
        )

        dao.deleteHourly("sorocaba")
        dao.deleteDaily("sorocaba")

        assertTrue(dao.observeHourly("sorocaba").first().isEmpty())
        assertTrue(dao.observeDaily("sorocaba").first().isEmpty())
    }

    @Test
    fun alertDeduplicationGateBlocksRepeatedFiring() = runTest {
        seedWeatherLocation()
        val dao = database.weatherAlertDao()

        val first = dao.insertIfNew(weatherAlertEventEntity(dedupKey = "fired-1"))
        assertTrue(first > 0)

        // Same location/type/event bucket, different dedup key: still rejected.
        val duplicate = dao.insertIfNew(weatherAlertEventEntity(dedupKey = "fired-2"))
        assertEquals(-1L, duplicate)
        assertNull(dao.getByDedupKey("fired-2"))
        assertEquals(1, dao.getByLocation("sorocaba").size)

        dao.markNotified("fired-1", NOW.plusSeconds(30), 42)
        assertEquals(42, dao.getByDedupKey("fired-1")?.notificationId)

        dao.insertIfNew(
            weatherAlertEventEntity(
                dedupKey = "stale",
                eventBucket = "stale",
                forecastFetchedAt = NOW.minusSeconds(86_400),
            ),
        )
        dao.deleteFetchedBefore(NOW.minusSeconds(3_600))

        assertEquals(listOf("fired-1"), dao.getByLocation("sorocaba").map { it.dedupKey })
    }

    @Test
    fun newsItemsDeduplicateOrderByPublishFallbackAndPrune() = runTest {
        val dao = database.newsDao()
        dao.upsertSource(newsSourceEntity())
        dao.upsertSource(newsSourceEntity(id = "source-2", enabled = false))

        assertEquals(listOf("source-1", "source-2"), dao.observeSources().first().map { it.id })
        assertEquals(listOf("source-1"), dao.enabledSources().map { it.id })
        assertEquals("Example Feed", dao.getSource("source-1")?.name)

        dao.insertItems(
            listOf(
                newsItemEntity(id = "n1", publishedAt = NOW),
                newsItemEntity(id = "n2", publishedAt = NOW.plusSeconds(60)),
                // Same id re-inserted is ignored rather than rewritten.
                newsItemEntity(id = "n1", publishedAt = NOW.plusSeconds(120)),
                // No publish date: ordering falls back to fetchedAt.
                newsItemEntity(id = "n3", publishedAt = null, fetchedAt = NOW.plusSeconds(120)),
            ),
        )

        assertEquals(listOf("n3", "n2", "n1"), dao.latest(NewsCategory.TECHNOLOGY, 10).map { it.id })
        assertEquals(listOf("n3"), dao.latest(NewsCategory.TECHNOLOGY, 1).map { it.id })

        // Retention evicts rows older than the cutoff and keeps the newest N.
        dao.deleteExpired(NOW.plusSeconds(30))
        assertEquals(listOf("n3", "n2"), dao.latest(NewsCategory.TECHNOLOGY, 10).map { it.id })

        dao.deleteBeyondCategoryLimit(NewsCategory.TECHNOLOGY, keep = 1)
        assertEquals(listOf("n3"), dao.latest(NewsCategory.TECHNOLOGY, 10).map { it.id })
    }

    @Test
    fun youtubeCacheIsAccountScopedAndExpiresOldVideos() = runTest {
        seedTwoAccounts()
        val dao = database.youtubeDao()
        dao.upsertChannels(
            listOf(
                youTubeChannelEntity(accountId = "account-1", channelId = "channel-1"),
                youTubeChannelEntity(accountId = "account-2", channelId = "channel-2"),
            ),
        )
        dao.upsertVideos(
            listOf(
                youTubeVideoEntity(accountId = "account-1", videoId = "video-1", fetchedAt = NOW),
                youTubeVideoEntity(
                    accountId = "account-1",
                    videoId = "video-2",
                    publishedAt = NOW.plusSeconds(100),
                    fetchedAt = NOW.plusSeconds(100),
                ),
                youTubeVideoEntity(accountId = "account-2", videoId = "video-3"),
            ),
        )

        assertEquals(listOf("channel-1"), dao.getChannels("account-1").map { it.channelId })
        assertEquals(
            listOf("video-2", "video-1"),
            dao.observeRecentVideos("account-1", 10).first().map { it.videoId },
        )
        assertEquals(
            listOf("video-2"),
            dao.observeRecentVideos("account-1", 1).first().map { it.videoId },
        )

        dao.deleteExpiredVideos("account-1", NOW.plusSeconds(50))

        assertEquals(listOf("video-2"), dao.observeRecentVideos("account-1", 10).first().map { it.videoId })
        assertEquals(listOf("video-3"), dao.observeRecentVideos("account-2", 10).first().map { it.videoId })

        dao.deleteVideos("account-1")
        dao.deleteChannels("account-1")

        assertTrue(dao.getChannels("account-1").isEmpty())
        assertTrue(dao.observeRecentVideos("account-1", 10).first().isEmpty())
        assertEquals(1, dao.getChannels("account-2").size)
    }

    @Test
    fun calendarEventsAreAccountScopedAndTrackRemoteIdentity() = runTest {
        seedTwoAccounts()
        val dao = database.calendarEventDao()
        dao.upsert(calendarEventEntity(id = "event-1"))
        dao.upsert(calendarEventEntity(id = "event-2", accountId = "account-2"))
        dao.upsert(calendarEventEntity(id = "event-3", startAt = NOW.plusSeconds(86_400)))
        dao.upsert(calendarEventEntity(id = "event-4", calendarId = "other"))
        dao.upsert(calendarEventEntity(id = "event-5", isDeleted = true))

        val from = NOW.minusSeconds(1)
        val until = NOW.plusSeconds(3_600)

        assertEquals(
            listOf("event-1"),
            dao.observeRange("account-1", "calendar-1", from, until).first().map { it.id },
        )

        dao.applyRemoteIdentity("account-1", "event-1", "remote-1", "etag-1")
        assertEquals("remote-1", dao.getById("account-1", "event-1")?.remoteId)

        dao.updateRemoteVersion("account-1", "event-1", "etag-2")
        assertEquals("etag-2", dao.getById("account-1", "event-1")?.remoteVersion)

        dao.clearRemoteIdentity("account-1", "event-1")
        assertNull(dao.getById("account-1", "event-1")?.remoteId)
        assertNull(dao.getById("account-1", "event-1")?.remoteVersion)

        dao.deleteById("account-1", "event-1")
        assertNull(dao.getById("account-1", "event-1"))
        assertEquals(
            listOf("event-2"),
            dao.observeRange("account-2", "calendar-1", from, until).first().map { it.id },
        )
    }

    @Test
    fun integrationSelectionsAreAccountScoped() = runTest {
        seedTwoAccounts()
        val dao = database.integrationSelectionDao()
        dao.upsertTaskList(selectedTaskListEntity(accountId = "account-1", taskListId = "list-1"))
        dao.upsertTaskList(selectedTaskListEntity(accountId = "account-2", taskListId = "list-2"))
        dao.upsertCalendar(selectedCalendarEntity(accountId = "account-1", calendarId = "calendar-1"))
        dao.upsertCalendar(selectedCalendarEntity(accountId = "account-2", calendarId = "calendar-2"))

        assertEquals(listOf("list-1"), dao.getTaskLists("account-1").map { it.taskListId })
        assertEquals(listOf("list-1"), dao.observeTaskLists("account-1").first().map { it.taskListId })
        assertEquals(listOf("calendar-1"), dao.getCalendars("account-1").map { it.calendarId })
        assertEquals(listOf("calendar-1"), dao.observeCalendars("account-1").first().map { it.calendarId })

        dao.deleteTaskList("account-1", "list-1")
        dao.deleteCalendar("account-1", "calendar-1")

        assertTrue(dao.getTaskLists("account-1").isEmpty())
        assertTrue(dao.getCalendars("account-1").isEmpty())
        assertEquals(listOf("list-2"), dao.getTaskLists("account-2").map { it.taskListId })
        assertEquals(listOf("calendar-2"), dao.getCalendars("account-2").map { it.calendarId })
    }

    @Test
    fun deletingAnAccountCascadesToIntegrationRows() = runTest {
        seedTwoAccounts()
        database.youtubeDao().upsertChannels(
            listOf(
                youTubeChannelEntity(accountId = "account-1", channelId = "channel-1"),
                youTubeChannelEntity(accountId = "account-2", channelId = "channel-2"),
            ),
        )
        database.youtubeDao().upsertVideos(
            listOf(
                youTubeVideoEntity(accountId = "account-1", videoId = "video-1"),
                youTubeVideoEntity(accountId = "account-2", videoId = "video-2"),
            ),
        )
        database.integrationSelectionDao().upsertTaskList(selectedTaskListEntity(accountId = "account-1"))
        database.integrationSelectionDao().upsertCalendar(selectedCalendarEntity(accountId = "account-1"))
        database.calendarEventDao().upsert(calendarEventEntity(accountId = "account-1"))
        database.taskListDao().upsert(taskListEntity(accountId = "account-1"))
        database.taskDao().upsert(taskEntity(accountId = "account-1"))
        database.outboxOperationDao().upsert(outboxEntity(accountId = "account-1"))

        database.accountDao().deleteById("account-1")

        assertTrue(database.youtubeDao().getChannels("account-1").isEmpty())
        assertTrue(database.youtubeDao().observeRecentVideos("account-1", 10).first().isEmpty())
        assertTrue(database.integrationSelectionDao().getTaskLists("account-1").isEmpty())
        assertTrue(database.integrationSelectionDao().getCalendars("account-1").isEmpty())
        assertNull(database.calendarEventDao().getById("account-1", "event-1"))
        assertNull(database.taskDao().getById("account-1", "task-1"))
        assertNull(database.outboxOperationDao().getById("account-1", "op-1"))

        // The other account is untouched.
        assertEquals(1, database.youtubeDao().getChannels("account-2").size)
        assertEquals(1, database.youtubeDao().observeRecentVideos("account-2", 10).first().size)
    }

    @Test
    fun retentionPruningLeavesTasksAndOutboxUntouched() = runTest {
        seedTwoAccounts()
        database.taskListDao().upsert(taskListEntity(accountId = "account-1"))
        database.taskDao().upsert(taskEntity(accountId = "account-1"))
        database.outboxOperationDao().upsert(outboxEntity(accountId = "account-1"))
        seedWeatherLocation()
        database.weatherAlertDao().insertIfNew(weatherAlertEventEntity())
        database.newsDao().upsertSource(newsSourceEntity())
        database.newsDao().insertItems(listOf(newsItemEntity(id = "n1", publishedAt = NOW)))
        database.youtubeDao().upsertVideos(
            listOf(youTubeVideoEntity(accountId = "account-1", videoId = "video-1", fetchedAt = NOW)),
        )

        val future = NOW.plusSeconds(86_400)
        database.newsDao().deleteExpired(future)
        database.newsDao().deleteBeyondCategoryLimit(NewsCategory.TECHNOLOGY, keep = 0)
        database.youtubeDao().deleteExpiredVideos("account-1", future)
        database.weatherAlertDao().deleteFetchedBefore(future)

        assertTrue(database.newsDao().latest(NewsCategory.TECHNOLOGY, 10).isEmpty())
        assertTrue(database.youtubeDao().observeRecentVideos("account-1", 10).first().isEmpty())
        assertTrue(database.weatherAlertDao().getByLocation("sorocaba").isEmpty())
        assertNotNull(database.taskDao().getById("account-1", "task-1"))
        assertNotNull(database.outboxOperationDao().getById("account-1", "op-1"))
    }

    @Test
    fun hiltModuleProvidesEveryIntegrationDao() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val provided = DatabaseModule.provideDatabase(context)
        try {
            provided.openHelper.writableDatabase
            assertNotNull(DatabaseModule.provideWeatherDao(provided))
            assertNotNull(DatabaseModule.provideWeatherForecastDao(provided))
            assertNotNull(DatabaseModule.provideWeatherAlertDao(provided))
            assertNotNull(DatabaseModule.provideNewsDao(provided))
            assertNotNull(DatabaseModule.provideYouTubeDao(provided))
            assertNotNull(DatabaseModule.provideIntegrationSelectionDao(provided))
            assertNotNull(DatabaseModule.provideCalendarEventDao(provided))
        } finally {
            provided.close()
        }
    }

    private suspend fun seedTwoAccounts() {
        database.accountDao().upsert(accountEntity(id = "account-1"))
        database.accountDao().upsert(accountEntity(id = "account-2", email = "second@example.com"))
    }

    private suspend fun seedWeatherLocation() {
        database.weatherDao().upsertLocation(weatherLocationEntity())
    }

    private companion object {
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
    }
}
