package dev.personaldashboard.core.weather.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

internal object WeatherWork {
    const val UNIQUE_PERIODIC_NAME = "weather-refresh"
    const val UNIQUE_MANUAL_NAME = "weather-refresh-manual"
    const val TAG = "weather"
    const val MIN_PERIODIC_MINUTES = 15L
}

/**
 * Owns the weather WorkManager entries. The periodic worker is unique with
 * [ExistingPeriodicWorkPolicy.KEEP], so repeated scheduling never resets the
 * cadence or stacks duplicates. Manual refresh enqueues a one-time unique job.
 */
@Singleton
class WeatherRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: WeatherSettingsRepository,
) {
    suspend fun schedule() {
        val intervalMinutes = settingsRepository.current().refreshIntervalMinutes
        schedulePeriodic(intervalMinutes)
    }

    fun schedulePeriodic(intervalMinutes: Int) {
        val interval = intervalMinutes.toLong().coerceAtLeast(WeatherWork.MIN_PERIODIC_MINUTES)
        val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(networkConstraints())
            .addTag(WeatherWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WeatherWork.UNIQUE_PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
            .setConstraints(networkConstraints())
            .addTag(WeatherWork.TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WeatherWork.UNIQUE_MANUAL_NAME, ExistingWorkPolicy.KEEP, request)
    }

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
}
