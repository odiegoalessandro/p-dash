package dev.personaldashboard.core.weather.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeatherRefreshSchedulerTest {
    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var settings: FakeWeatherSettingsRepository
    private lateinit var scheduler: WeatherRefreshScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        settings = FakeWeatherSettingsRepository()
        scheduler = WeatherRefreshScheduler(context, settings)
    }

    @After
    fun tearDown() {
        workManager.cancelAllWork().result.get()
    }

    @Test
    fun periodicWorkIsEnqueuedOnceWithTheWeatherTag() {
        scheduler.schedulePeriodic(30)
        scheduler.schedulePeriodic(30)

        val infos = workManager.getWorkInfosForUniqueWork(WeatherWork.UNIQUE_PERIODIC_NAME).get()

        assertEquals(1, infos.size)
        assertTrue(WeatherWork.TAG in infos.single().tags)
        assertEquals(WorkInfo.State.ENQUEUED, infos.single().state)
    }

    @Test
    fun manualRefreshUsesTheManualUniqueName() {
        scheduler.refreshNow()

        val infos = workManager.getWorkInfosForUniqueWork(WeatherWork.UNIQUE_MANUAL_NAME).get()

        assertEquals(1, infos.size)
        assertTrue(WeatherWork.TAG in infos.single().tags)
    }

    @Test
    fun scheduleUsesThePersistedInterval() = runTest {
        settings.currentSettings = WeatherAlertSettings(refreshIntervalMinutes = 45)

        scheduler.schedule()

        val infos = workManager.getWorkInfosForUniqueWork(WeatherWork.UNIQUE_PERIODIC_NAME).get()
        assertEquals(1, infos.size)
    }

    @Test
    fun intervalsBelowTheWorkManagerMinimumStillEnqueue() {
        scheduler.schedulePeriodic(1)

        val infos = workManager.getWorkInfosForUniqueWork(WeatherWork.UNIQUE_PERIODIC_NAME).get()
        assertEquals(1, infos.size)
    }
}

private class FakeWeatherSettingsRepository : WeatherSettingsRepository {
    private val state = MutableStateFlow(WeatherAlertSettings())

    var currentSettings: WeatherAlertSettings
        get() = state.value
        set(value) {
            state.value = value
        }

    override val settings: Flow<WeatherAlertSettings> = state

    override suspend fun current(): WeatherAlertSettings = state.value

    override suspend fun update(settings: WeatherAlertSettings) {
        state.value = settings
    }
}
