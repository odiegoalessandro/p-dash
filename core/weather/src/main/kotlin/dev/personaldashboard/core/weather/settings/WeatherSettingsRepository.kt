package dev.personaldashboard.core.weather.settings

import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import kotlinx.coroutines.flow.Flow

/**
 * Persists the configurable alert thresholds and refresh cadence. Missing
 * values fall back to the approved [WeatherAlertSettings] defaults.
 */
interface WeatherSettingsRepository {
    val settings: Flow<WeatherAlertSettings>

    suspend fun current(): WeatherAlertSettings

    suspend fun update(settings: WeatherAlertSettings)
}
