package dev.personaldashboard.feature.weather

import dev.personaldashboard.core.model.WeatherLocation
import dev.personaldashboard.core.model.WeatherSnapshot
import dev.personaldashboard.core.weather.freshness.ForecastFreshness
import dev.personaldashboard.core.weather.repository.WeatherFailure
import dev.personaldashboard.core.weather.repository.WeatherLocationForecast
import dev.personaldashboard.core.weather.repository.WeatherRefreshFailure
import dev.personaldashboard.core.weather.repository.WeatherRefreshOutcome
import dev.personaldashboard.core.weather.repository.WeatherRefreshResult
import dev.personaldashboard.core.weather.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
internal class WeatherViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exposesCachedForecastsForBothLocations() {
        val repository = FakeWeatherRepository(
            forecasts = listOf(
                forecast(id = SOROCABA, name = "Sorocaba", weatherCode = 2),
                forecast(id = SANTO_AMARO, name = "Santo Amaro", weatherCode = 95),
            ),
        )

        val state = WeatherViewModel(repository, fixedClock()).uiState.value

        assertFalse(state.loading)
        assertEquals(2, state.locations.size)
        assertEquals("Sorocaba", state.locations[0].name)
        assertEquals("Parcialmente nublado", state.locations[0].condition)
        assertEquals(24.5, state.locations[0].temperatureC ?: Double.NaN, 0.0)
        assertEquals(18.0, state.locations[0].minC ?: Double.NaN, 0.0)
        assertEquals(29.0, state.locations[0].maxC ?: Double.NaN, 0.0)
        assertEquals("11:30", state.locations[0].updatedAtLabel)
        assertEquals(ForecastFreshness.FRESH, state.locations[0].freshness)
        assertEquals("Tempestade leve ou moderada", state.locations[1].condition)
    }

    @Test
    fun marksAgedCacheAsStaleOrExpired() {
        val repository = FakeWeatherRepository(
            forecasts = listOf(
                forecast(
                    id = SOROCABA,
                    name = "Sorocaba",
                    fetchedAt = NOW.minus(Duration.ofMinutes(90)),
                ),
                forecast(
                    id = SANTO_AMARO,
                    name = "Santo Amaro",
                    fetchedAt = NOW.minus(Duration.ofMinutes(200)),
                ),
            ),
        )

        val state = WeatherViewModel(repository, fixedClock()).uiState.value

        assertEquals(ForecastFreshness.STALE, state.locations[0].freshness)
        assertEquals(ForecastFreshness.EXPIRED, state.locations[1].freshness)
    }

    @Test
    fun refreshFailureKeepsCachedDataAndExposesTheFailure() {
        val repository = FakeWeatherRepository(
            forecasts = listOf(forecast(id = SOROCABA, name = "Sorocaba")),
            result = WeatherRefreshResult(
                outcome = WeatherRefreshOutcome.FAILED,
                failures = listOf(
                    WeatherRefreshFailure(locationId = SOROCABA, failure = WeatherFailure.NETWORK_UNAVAILABLE),
                ),
            ),
        )

        val state = WeatherViewModel(repository, fixedClock()).uiState.value

        assertEquals(WeatherFailure.NETWORK_UNAVAILABLE, state.failure)
        assertFalse(state.refreshing)
        assertEquals(1, state.locations.size)
        assertTrue(state.locations[0].hasData)
    }

    @Test
    fun rendersALocationWithoutCacheAsHavingNoData() {
        val repository = FakeWeatherRepository(
            forecasts = listOf(
                WeatherLocationForecast(
                    location = location(id = SOROCABA, name = "Sorocaba"),
                    snapshot = null,
                    hourly = emptyList(),
                    daily = emptyList(),
                ),
            ),
        )

        val ui = WeatherViewModel(repository, fixedClock()).uiState.value.locations.single()

        assertFalse(ui.hasData)
        assertNull(ui.temperatureC)
        assertNull(ui.freshness)
        assertNull(ui.updatedAtLabel)
    }

    @Test
    fun refreshesOnInitAndWhenAsked() {
        val repository = FakeWeatherRepository()
        val viewModel = WeatherViewModel(repository, fixedClock())

        assertEquals(1, repository.refreshCount)

        viewModel.refresh()

        assertEquals(2, repository.refreshCount)
    }

    @Test
    fun unexpectedRefreshExceptionBecomesAnUnexpectedFailure() {
        val repository = FakeWeatherRepository(throwOnRefresh = true)

        val state = WeatherViewModel(repository, fixedClock()).uiState.value

        assertEquals(WeatherFailure.UNEXPECTED, state.failure)
        assertFalse(state.refreshing)
    }

    private fun fixedClock(): Clock = Clock.fixed(NOW, ZoneOffset.UTC)

    private fun location(id: String, name: String): WeatherLocation = WeatherLocation(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0,
        timezone = TIMEZONE,
    )

    private fun forecast(
        id: String,
        name: String,
        weatherCode: Int = 0,
        fetchedAt: Instant = NOW,
    ): WeatherLocationForecast = WeatherLocationForecast(
        location = location(id = id, name = name),
        snapshot = WeatherSnapshot(
            locationId = id,
            fetchedAt = fetchedAt,
            timezone = TIMEZONE,
            utcOffsetSeconds = SAO_PAULO_OFFSET_SECONDS,
            currentTempC = 24.5,
            currentWeatherCode = weatherCode,
            todayMinC = 18.0,
            todayMaxC = 29.0,
            todayWeatherCode = weatherCode,
            attribution = "Open-Meteo",
        ),
        hourly = emptyList(),
        daily = emptyList(),
    )

    private class FakeWeatherRepository(
        forecasts: List<WeatherLocationForecast> = emptyList(),
        private val result: WeatherRefreshResult = WeatherRefreshResult(WeatherRefreshOutcome.SUCCESS),
        private val throwOnRefresh: Boolean = false,
    ) : WeatherRepository {
        private val forecasts = MutableStateFlow(forecasts)

        var refreshCount: Int = 0
            private set

        override fun observeForecasts(): Flow<List<WeatherLocationForecast>> = forecasts

        override suspend fun refresh(): WeatherRefreshResult {
            refreshCount++
            if (throwOnRefresh) error("refresh failed")
            return result
        }
    }

    private companion object {
        const val SOROCABA = "sorocaba"
        const val SANTO_AMARO = "santo_amaro"
        const val TIMEZONE = "America/Sao_Paulo"
        const val SAO_PAULO_OFFSET_SECONDS = -10_800
        val NOW: Instant = Instant.parse("2026-03-01T14:30:00Z")
    }
}
