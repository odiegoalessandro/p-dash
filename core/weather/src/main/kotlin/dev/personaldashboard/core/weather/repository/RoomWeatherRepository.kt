package dev.personaldashboard.core.weather.repository

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.mapper.toDomain
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.model.WeatherLocation
import dev.personaldashboard.core.network.ApiFailure
import dev.personaldashboard.core.network.toApiFailure
import dev.personaldashboard.core.weather.WeatherDefaults
import dev.personaldashboard.core.weather.alerts.WeatherAlertService
import dev.personaldashboard.core.weather.api.OpenMeteoApi
import dev.personaldashboard.core.weather.api.OpenMeteoMapper
import dev.personaldashboard.core.weather.api.OpenMeteoParameters
import dev.personaldashboard.core.weather.api.WeatherForecastBundle
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

private const val NONE_SUCCEEDED = 0

/**
 * Room-first weather cache. A refresh fetches Open-Meteo per enabled location,
 * writes the snapshot, hourly and daily rows for that location inside one
 * transaction, then evaluates and records alerts. A failed fetch never touches
 * the previous cache, so offline reads keep working.
 */
@Singleton
internal class RoomWeatherRepository @Inject constructor(
    private val openMeteoApi: OpenMeteoApi,
    private val mapper: OpenMeteoMapper,
    private val database: PDashDatabase,
    private val settingsRepository: WeatherSettingsRepository,
    private val alertService: WeatherAlertService,
    private val clock: Clock,
) : WeatherRepository {
    private val weatherDao = database.weatherDao()
    private val forecastDao = database.weatherForecastDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeForecasts(): Flow<List<WeatherLocationForecast>> =
        weatherDao.observeLocations()
            .onStart { seedDefaults() }
            .flatMapLatest { entities ->
                val flows = entities.filter { it.enabled }.map { observeLocation(it.toDomain()) }
                if (flows.isEmpty()) flowOf(emptyList()) else combine(flows) { it.toList() }
            }

    override suspend fun refresh(): WeatherRefreshResult {
        seedDefaults()
        val locations = weatherDao.enabledLocations().map { it.toDomain() }
        val failures = mutableListOf<WeatherRefreshFailure>()
        var succeeded = NONE_SUCCEEDED
        locations.forEach { location ->
            val failure = refreshLocation(location)
            if (failure == null) {
                succeeded++
            } else {
                failures += failure
            }
        }
        return WeatherRefreshResult(outcome = outcomeOf(succeeded, failures), failures = failures)
    }

    private fun observeLocation(location: WeatherLocation): Flow<WeatherLocationForecast> =
        combine(
            weatherDao.observeSnapshot(location.id),
            forecastDao.observeHourly(location.id),
            forecastDao.observeDaily(location.id),
        ) { snapshot, hourly, daily ->
            WeatherLocationForecast(
                location = location,
                snapshot = snapshot?.toDomain(),
                hourly = hourly.map { it.toDomain() },
                daily = daily.map { it.toDomain() },
            )
        }

    private suspend fun refreshLocation(location: WeatherLocation): WeatherRefreshFailure? {
        val fetchedAt = clock.instant()
        val response = runCatching {
            openMeteoApi.forecast(
                OpenMeteoParameters.forecastQuery(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timezone = location.timezone,
                ),
            )
        }.getOrElse { error ->
            return WeatherRefreshFailure(location.id, error.toWeatherFailure())
        }
        val bundle = mapper.toBundle(location, response, fetchedAt)
        writeBundle(bundle)
        recordAlerts(bundle)
        return null
    }

    private suspend fun writeBundle(bundle: WeatherForecastBundle) {
        val locationId = bundle.snapshot.locationId
        database.withTransaction {
            weatherDao.upsertSnapshot(bundle.snapshot.toEntity())
            forecastDao.deleteHourly(locationId)
            forecastDao.deleteDaily(locationId)
            forecastDao.insertHourly(bundle.hourly.map { it.toEntity() })
            forecastDao.insertDaily(bundle.daily.map { it.toEntity() })
        }
    }

    private suspend fun recordAlerts(bundle: WeatherForecastBundle) {
        val now = clock.instant()
        val settings = settingsRepository.current()
        alertService.record(bundle.snapshot, bundle.hourly, settings, now)
    }

    private suspend fun seedDefaults() {
        WeatherDefaults.locations.forEach { location ->
            if (weatherDao.getLocation(location.id) == null) {
                weatherDao.upsertLocation(location.toEntity())
            }
        }
    }

    private fun outcomeOf(
        succeeded: Int,
        failures: List<WeatherRefreshFailure>,
    ): WeatherRefreshOutcome = when {
        failures.isEmpty() -> WeatherRefreshOutcome.SUCCESS
        succeeded == NONE_SUCCEEDED -> WeatherRefreshOutcome.FAILED
        else -> WeatherRefreshOutcome.PARTIAL
    }
}

internal fun Throwable.toWeatherFailure(): WeatherFailure = when (toApiFailure()) {
    ApiFailure.Unauthorized, ApiFailure.Forbidden -> WeatherFailure.FORBIDDEN
    ApiFailure.NotFound -> WeatherFailure.NOT_FOUND
    is ApiFailure.RateLimited -> WeatherFailure.RATE_LIMITED
    is ApiFailure.ServerError -> WeatherFailure.SERVER_ERROR
    ApiFailure.Timeout -> WeatherFailure.TIMEOUT
    ApiFailure.NetworkUnavailable -> WeatherFailure.NETWORK_UNAVAILABLE
    ApiFailure.MalformedResponse -> WeatherFailure.MALFORMED_RESPONSE
    is ApiFailure.Unexpected -> WeatherFailure.UNEXPECTED
}
