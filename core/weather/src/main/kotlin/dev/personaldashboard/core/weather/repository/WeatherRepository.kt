package dev.personaldashboard.core.weather.repository

import dev.personaldashboard.core.model.WeatherDaily
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherLocation
import dev.personaldashboard.core.model.WeatherSnapshot
import kotlinx.coroutines.flow.Flow

/** Everything cached for one enabled location; [snapshot] is null before the first fetch. */
data class WeatherLocationForecast(
    val location: WeatherLocation,
    val snapshot: WeatherSnapshot?,
    val hourly: List<WeatherHourly>,
    val daily: List<WeatherDaily>,
)

/** Why a single location could not be refreshed; cache is always preserved. */
enum class WeatherFailure {
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    RATE_LIMITED,
    SERVER_ERROR,
    MALFORMED_RESPONSE,
    NOT_FOUND,
    FORBIDDEN,
    UNEXPECTED,
}

data class WeatherRefreshFailure(
    val locationId: String,
    val failure: WeatherFailure,
)

enum class WeatherRefreshOutcome {
    /** Every enabled location refreshed. */
    SUCCESS,

    /** At least one refreshed and at least one failed. */
    PARTIAL,

    /** No location refreshed; cached data (if any) is untouched. */
    FAILED,
}

data class WeatherRefreshResult(
    val outcome: WeatherRefreshOutcome,
    val failures: List<WeatherRefreshFailure> = emptyList(),
)

/**
 * Room-first weather access. [observeForecasts] never touches the network; it
 * emits the seeded, enabled locations and their cached forecast so the UI can
 * render offline. [refresh] updates the cache atomically per location and
 * leaves a failed location's cache intact.
 */
interface WeatherRepository {
    fun observeForecasts(): Flow<List<WeatherLocationForecast>>

    suspend fun refresh(): WeatherRefreshResult
}
