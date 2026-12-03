package dev.personaldashboard.core.weather.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.weather.alerts.WeatherAlertEvaluator
import dev.personaldashboard.core.weather.alerts.WeatherAlertRecorder
import dev.personaldashboard.core.weather.alerts.WeatherAlertService
import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import dev.personaldashboard.core.weather.api.OpenMeteoApi
import dev.personaldashboard.core.weather.api.OpenMeteoMapper
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomWeatherRepositoryDatabaseIntegrationTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private lateinit var database: PDashDatabase
    private lateinit var settings: FakeWeatherSettingsRepository
    private lateinit var clock: MutableClock
    private lateinit var repository: RoomWeatherRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = FakeWeatherSettingsRepository()
        clock = MutableClock(NOW)
        val api = NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), OpenMeteoApi::class.java)
        repository = RoomWeatherRepository(
            openMeteoApi = api,
            mapper = OpenMeteoMapper(),
            database = database,
            settingsRepository = settings,
            alertService = WeatherAlertService(
                WeatherAlertEvaluator(),
                WeatherAlertRecorder(database.weatherAlertDao()),
            ),
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeForecastsSeedsBothLocationsBeforeAnyRefresh() = runTest {
        val forecasts = repository.observeForecasts().first()

        assertEquals(listOf("sorocaba", "santo_amaro"), forecasts.map { it.location.id })
        assertTrue(forecasts.all { it.snapshot == null })
        assertTrue(forecasts.all { it.hourly.isEmpty() })
    }

    @Test
    fun successfulRefreshWritesEveryLocationAtomically() = runTest {
        enqueueSuccess()
        enqueueSuccess()

        val result = repository.refresh()

        assertEquals(WeatherRefreshOutcome.SUCCESS, result.outcome)
        assertTrue(result.failures.isEmpty())

        val sorocaba = database.weatherDao().getSnapshot("sorocaba")
        assertNotNull(sorocaba)
        assertEquals(24.5, sorocaba?.currentTempC ?: 0.0, 0.001)
        assertEquals(2, database.weatherForecastDao().observeHourly("sorocaba").first().size)
        assertEquals(1, database.weatherForecastDao().observeDaily("sorocaba").first().size)

        val forecasts = repository.observeForecasts().first()
        assertTrue(forecasts.all { it.snapshot != null })
    }

    @Test
    fun failedRefreshKeepsThePreviousCache() = runTest {
        enqueueSuccess()
        enqueueSuccess()
        repository.refresh()

        enqueue(MockResponse.Builder().code(503).build())
        enqueue(MockResponse.Builder().code(503).build())
        val result = repository.refresh()

        assertEquals(WeatherRefreshOutcome.FAILED, result.outcome)
        assertEquals(2, result.failures.size)
        assertTrue(result.failures.all { it.failure == WeatherFailure.SERVER_ERROR })
        assertNotNull(database.weatherDao().getSnapshot("sorocaba"))
        assertEquals(NOW, database.weatherDao().getSnapshot("sorocaba")?.fetchedAt)
    }

    @Test
    fun partialRefreshUpdatesSucceededLocationsOnly() = runTest {
        enqueueSuccess()
        enqueueSuccess()
        repository.refresh()
        val untouched = database.weatherDao().getSnapshot("santo_amaro")?.fetchedAt

        clock.current = NOW.plusSeconds(1_800)
        enqueueSuccess()
        enqueue(MockResponse.Builder().code(500).build())
        val result = repository.refresh()

        assertEquals(WeatherRefreshOutcome.PARTIAL, result.outcome)
        assertEquals(listOf("santo_amaro"), result.failures.map { it.locationId })
        assertEquals(NOW.plusSeconds(1_800), database.weatherDao().getSnapshot("sorocaba")?.fetchedAt)
        assertEquals(untouched, database.weatherDao().getSnapshot("santo_amaro")?.fetchedAt)
    }

    @Test
    fun httpStatusCodesMapToSpecificFailures() = runTest {
        enqueue(MockResponse.Builder().code(404).build())
        enqueue(MockResponse.Builder().code(429).build())

        val result = repository.refresh()

        assertEquals(WeatherRefreshOutcome.FAILED, result.outcome)
        assertEquals(
            setOf(WeatherFailure.NOT_FOUND, WeatherFailure.RATE_LIMITED),
            result.failures.map { it.failure }.toSet(),
        )
        assertNull(database.weatherDao().getSnapshot("sorocaba"))
    }

    @Test
    fun alertsAreEvaluatedAndRecordedOnRefresh() = runTest {
        enqueue(okBody(HEAVY_RAIN_BODY))
        enqueue(okBody(HEAVY_RAIN_BODY))

        repository.refresh()

        assertEquals(
            2,
            database.weatherAlertDao().getByLocation("sorocaba").size +
                database.weatherAlertDao().getByLocation("santo_amaro").size,
        )
    }

    private fun enqueueSuccess() {
        enqueue(okBody(FORECAST_BODY))
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()

    private companion object {
        /** 15:00 UTC == 12:00 in São Paulo; hourly slots line up with the clock. */
        val NOW: Instant = Instant.parse("2026-01-02T15:00:00Z")

        const val FORECAST_BODY = """
            {
              "timezone": "America/Sao_Paulo",
              "utc_offset_seconds": -10800,
              "current": {"time": "2026-01-02T12:00", "temperature_2m": 24.5, "weather_code": 2, "precipitation": 0.0},
              "hourly": {
                "time": ["2026-01-02T12:00", "2026-01-02T13:00"],
                "temperature_2m": [24.0, 25.0],
                "precipitation_probability": [10, 20],
                "weather_code": [2, 3],
                "precipitation": [0.0, 0.1]
              },
              "daily": {
                "time": ["2026-01-02"],
                "weather_code": [3],
                "temperature_2m_max": [28.0],
                "temperature_2m_min": [17.0],
                "precipitation_probability_max": [40]
              }
            }
        """

        /** Rain at 85% from the current local hour triggers the R2.02 rain rule. */
        const val HEAVY_RAIN_BODY = """
            {
              "timezone": "America/Sao_Paulo",
              "utc_offset_seconds": -10800,
              "hourly": {
                "time": ["2026-01-02T12:00"],
                "temperature_2m": [22.0],
                "precipitation_probability": [85],
                "weather_code": [61],
                "precipitation": [2.0]
              }
            }
        """
    }
}

private class FakeWeatherSettingsRepository(
    initial: WeatherAlertSettings = WeatherAlertSettings(),
) : WeatherSettingsRepository {
    private val state = MutableStateFlow(initial)

    override val settings: Flow<WeatherAlertSettings> = state

    override suspend fun current(): WeatherAlertSettings = state.value

    override suspend fun update(settings: WeatherAlertSettings) {
        state.value = settings
    }
}

private class MutableClock(var current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current
}
