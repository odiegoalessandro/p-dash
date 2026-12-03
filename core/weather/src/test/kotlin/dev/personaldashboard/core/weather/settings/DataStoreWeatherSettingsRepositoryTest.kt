package dev.personaldashboard.core.weather.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStoreWeatherSettingsRepositoryTest {
    private val repository = DataStoreWeatherSettingsRepository(InMemoryPreferencesDataStore())

    @Test
    fun defaultsApplyBeforeAnythingIsWritten() = runTest {
        assertEquals(WeatherAlertSettings(), repository.current())
    }

    @Test
    fun updatesArePersistedAndObserved() = runTest {
        val custom = WeatherAlertSettings(
            rainProbabilityThresholdPct = 80,
            rainWindowHours = 5,
            tempLowC = 8.0,
            tempHighC = 37.0,
            thunderstormHorizonHours = 36,
            maxForecastAgeMinutes = 120,
            refreshIntervalMinutes = 45,
        )

        repository.update(custom)

        assertEquals(custom, repository.current())
        assertEquals(custom, repository.settings.first())
    }

    @Test
    fun partiallyWrittenPreferencesFallBackToDefaults() = runTest {
        val dataStore = InMemoryPreferencesDataStore()

        dataStore.updateData { preferences ->
            preferences.toMutablePreferences().apply {
                set(androidx.datastore.preferences.core.intPreferencesKey("rain_probability_threshold_pct"), 75)
            }
        }

        val settings = DataStoreWeatherSettingsRepository(dataStore).current()

        assertEquals(75, settings.rainProbabilityThresholdPct)
        assertEquals(WeatherAlertSettings().rainWindowHours, settings.rainWindowHours)
        assertEquals(WeatherAlertSettings().tempHighC, settings.tempHighC, 0.0)
    }
}

/** In-memory DataStore so persistence logic is exercised without file IO. */
private class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}
