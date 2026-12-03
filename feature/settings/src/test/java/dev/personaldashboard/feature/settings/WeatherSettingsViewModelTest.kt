package dev.personaldashboard.feature.settings

import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherSettingsViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsThePersistedThresholds() {
        val repository = FakeWeatherSettingsRepository(
            WeatherAlertSettings(
                rainProbabilityThresholdPct = 40,
                rainWindowHours = 6,
                tempLowC = 5.0,
                tempHighC = 30.0,
            ),
        )
        val viewModel = WeatherSettingsViewModel(repository = repository)

        assertEquals(
            WeatherSettingsUiState(rainThreshold = 40, rainWindow = 6, tempLow = 5.0, tempHigh = 30.0),
            viewModel.uiState.value,
        )
    }

    @Test
    fun steppingTheRainThresholdPersistsTheStep() {
        val repository = FakeWeatherSettingsRepository()
        val viewModel = WeatherSettingsViewModel(repository = repository)

        viewModel.onRainThresholdStep(delta = 1)

        assertEquals(75, viewModel.uiState.value.rainThreshold)
        assertEquals(75, repository.persisted.value.rainProbabilityThresholdPct)
    }

    @Test
    fun steppingClampsAtTheUpperBound() {
        val repository = FakeWeatherSettingsRepository(
            WeatherAlertSettings(rainProbabilityThresholdPct = 100),
        )
        val viewModel = WeatherSettingsViewModel(repository = repository)

        viewModel.onRainThresholdStep(delta = 1)

        assertEquals(100, viewModel.uiState.value.rainThreshold)
        assertEquals(100, repository.persisted.value.rainProbabilityThresholdPct)
    }

    @Test
    fun steppingTheRainWindowPersistsTheHours() {
        val repository = FakeWeatherSettingsRepository()
        val viewModel = WeatherSettingsViewModel(repository = repository)

        viewModel.onRainWindowStep(delta = 1)

        assertEquals(4, viewModel.uiState.value.rainWindow)
        assertEquals(4, repository.persisted.value.rainWindowHours)
    }

    @Test
    fun steppingTheTemperaturesPersistsDegrees() {
        val repository = FakeWeatherSettingsRepository()
        val viewModel = WeatherSettingsViewModel(repository = repository)

        viewModel.onTempLowStep(delta = -1)
        viewModel.onTempHighStep(delta = 1)

        assertEquals(9.0, viewModel.uiState.value.tempLow, 0.0)
        assertEquals(9.0, repository.persisted.value.tempLowC, 0.0)
        assertEquals(36.0, viewModel.uiState.value.tempHigh, 0.0)
        assertEquals(36.0, repository.persisted.value.tempHighC, 0.0)
    }

    private class FakeWeatherSettingsRepository(
        initial: WeatherAlertSettings = WeatherAlertSettings(),
    ) : WeatherSettingsRepository {
        val persisted = MutableStateFlow(initial)
        override val settings: Flow<WeatherAlertSettings> = persisted

        override suspend fun current(): WeatherAlertSettings = persisted.value

        override suspend fun update(settings: WeatherAlertSettings) {
            persisted.value = settings
        }
    }
}
