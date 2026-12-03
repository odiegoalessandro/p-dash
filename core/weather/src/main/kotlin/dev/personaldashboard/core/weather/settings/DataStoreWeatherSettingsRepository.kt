package dev.personaldashboard.core.weather.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private object WeatherPreferenceKeys {
    val RAIN_PROBABILITY_THRESHOLD = intPreferencesKey("rain_probability_threshold_pct")
    val RAIN_WINDOW_HOURS = intPreferencesKey("rain_window_hours")
    val TEMP_LOW_C = doublePreferencesKey("temp_low_c")
    val TEMP_HIGH_C = doublePreferencesKey("temp_high_c")
    val THUNDERSTORM_HORIZON_HOURS = intPreferencesKey("thunderstorm_horizon_hours")
    val MAX_FORECAST_AGE_MINUTES = intPreferencesKey("max_forecast_age_minutes")
    val REFRESH_INTERVAL_MINUTES = intPreferencesKey("refresh_interval_minutes")
}

internal class DataStoreWeatherSettingsRepository @Inject constructor(
    @WeatherDataStore private val dataStore: DataStore<Preferences>,
) : WeatherSettingsRepository {
    override val settings: Flow<WeatherAlertSettings> =
        dataStore.data.map { preferences -> preferences.toSettings() }

    override suspend fun current(): WeatherAlertSettings = settings.first()

    override suspend fun update(settings: WeatherAlertSettings) {
        dataStore.edit { preferences ->
            preferences[WeatherPreferenceKeys.RAIN_PROBABILITY_THRESHOLD] = settings.rainProbabilityThresholdPct
            preferences[WeatherPreferenceKeys.RAIN_WINDOW_HOURS] = settings.rainWindowHours
            preferences[WeatherPreferenceKeys.TEMP_LOW_C] = settings.tempLowC
            preferences[WeatherPreferenceKeys.TEMP_HIGH_C] = settings.tempHighC
            preferences[WeatherPreferenceKeys.THUNDERSTORM_HORIZON_HOURS] = settings.thunderstormHorizonHours
            preferences[WeatherPreferenceKeys.MAX_FORECAST_AGE_MINUTES] = settings.maxForecastAgeMinutes
            preferences[WeatherPreferenceKeys.REFRESH_INTERVAL_MINUTES] = settings.refreshIntervalMinutes
        }
    }
}

private fun Preferences.toSettings(): WeatherAlertSettings {
    val defaults = WeatherAlertSettings()
    return WeatherAlertSettings(
        rainProbabilityThresholdPct = this[WeatherPreferenceKeys.RAIN_PROBABILITY_THRESHOLD]
            ?: defaults.rainProbabilityThresholdPct,
        rainWindowHours = this[WeatherPreferenceKeys.RAIN_WINDOW_HOURS] ?: defaults.rainWindowHours,
        tempLowC = this[WeatherPreferenceKeys.TEMP_LOW_C] ?: defaults.tempLowC,
        tempHighC = this[WeatherPreferenceKeys.TEMP_HIGH_C] ?: defaults.tempHighC,
        thunderstormHorizonHours = this[WeatherPreferenceKeys.THUNDERSTORM_HORIZON_HOURS]
            ?: defaults.thunderstormHorizonHours,
        maxForecastAgeMinutes = this[WeatherPreferenceKeys.MAX_FORECAST_AGE_MINUTES]
            ?: defaults.maxForecastAgeMinutes,
        refreshIntervalMinutes = this[WeatherPreferenceKeys.REFRESH_INTERVAL_MINUTES]
            ?: defaults.refreshIntervalMinutes,
    )
}
