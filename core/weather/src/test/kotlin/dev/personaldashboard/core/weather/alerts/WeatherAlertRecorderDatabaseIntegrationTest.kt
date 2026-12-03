package dev.personaldashboard.core.weather.alerts

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.entity.WeatherLocationEntity
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.model.WeatherAlertEvent
import dev.personaldashboard.core.model.WeatherAlertType
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeatherAlertRecorderDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase
    private lateinit var recorder: WeatherAlertRecorder

    @Before
    fun setUp() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        database.weatherDao().upsertLocation(
            WeatherLocationEntity(
                id = LOCATION_ID,
                name = "Sorocaba",
                latitude = -23.5015,
                longitude = -47.4526,
                timezone = TIMEZONE,
                enabled = true,
                sortOrder = 0,
            ),
        )
        recorder = WeatherAlertRecorder(database.weatherAlertDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun newEventIsPersistedAndEmitted() = runTest {
        val emitted = mutableListOf<WeatherAlertEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recorder.recordedEvents.collect { emitted += it }
        }

        val inserted = recorder.record(listOf(event()), NOW)

        assertEquals(1, inserted.size)
        assertEquals(listOf(event()), emitted)
        assertNotNull(database.weatherAlertDao().getByDedupKey(event().dedupKey))
    }

    @Test
    fun duplicateEventIsIgnoredOnSubsequentRecord() = runTest {
        val first = recorder.record(listOf(event()), NOW)
        val second = recorder.record(listOf(event()), NOW)

        assertEquals(1, first.size)
        assertTrue(second.isEmpty())
        assertEquals(1, database.weatherAlertDao().getByLocation(LOCATION_ID).size)
    }

    @Test
    fun distinctBucketsAreRecordedIndependently() = runTest {
        val inserted = recorder.record(
            listOf(
                event(bucket = "2026-01-02T13"),
                event(bucket = "2026-01-02T14"),
            ),
            NOW,
        )

        assertEquals(2, inserted.size)
        assertEquals(2, database.weatherAlertDao().getByLocation(LOCATION_ID).size)
    }

    @Test
    fun eventsOlderThanTheRetentionWindowArePruned() = runTest {
        val oldEvent = event(alertType = WeatherAlertType.TEMP_LOW, bucket = "2025-12-01")
        database.weatherAlertDao().insertIfNew(
            oldEvent.copy(forecastFetchedAt = NOW.minus(8, ChronoUnit.DAYS)).toEntity(),
        )

        recorder.record(listOf(event()), NOW)

        assertNull(database.weatherAlertDao().getByDedupKey(oldEvent.dedupKey))
        assertNotNull(database.weatherAlertDao().getByDedupKey(event().dedupKey))
    }

    @Test
    fun eventsInsideTheRetentionWindowAreKept() = runTest {
        val recent = event(alertType = WeatherAlertType.TEMP_HIGH, bucket = "2026-01-01")
        database.weatherAlertDao().insertIfNew(
            recent.copy(forecastFetchedAt = NOW.minus(6, ChronoUnit.DAYS)).toEntity(),
        )

        recorder.record(listOf(event()), NOW)

        assertNotNull(database.weatherAlertDao().getByDedupKey(recent.dedupKey))
    }

    private fun event(
        alertType: WeatherAlertType = WeatherAlertType.RAIN,
        bucket: String = "2026-01-02T13",
        fetchedAt: Instant = NOW,
    ): WeatherAlertEvent {
        val dedupKey = "${alertType.name}|$LOCATION_ID|$bucket"
        return WeatherAlertEvent(
            dedupKey = dedupKey,
            locationId = LOCATION_ID,
            alertType = alertType,
            eventBucket = bucket,
            forecastFetchedAt = fetchedAt,
            notificationId = dedupKey.hashCode(),
        )
    }

    private companion object {
        const val LOCATION_ID = "sorocaba"
        const val TIMEZONE = "America/Sao_Paulo"
        val NOW: Instant = Instant.parse("2026-01-02T15:00:00Z")
    }
}
