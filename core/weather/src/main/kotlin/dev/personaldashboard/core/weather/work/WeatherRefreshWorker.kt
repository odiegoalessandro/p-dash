package dev.personaldashboard.core.weather.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.weather.repository.WeatherRefreshOutcome
import dev.personaldashboard.core.weather.repository.WeatherRepository

/**
 * Thin background entry point: re-asserts the periodic schedule, delegates the
 * refresh to [WeatherRepository] and asks WorkManager to retry when no location
 * could be updated. The repository keeps cached data untouched on failure.
 */
@HiltWorker
class WeatherRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: WeatherRepository,
    private val scheduler: WeatherRefreshScheduler,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = runCatching {
        scheduler.schedule()
        repository.refresh()
    }.fold(
        onSuccess = { result ->
            if (result.outcome == WeatherRefreshOutcome.FAILED) Result.retry() else Result.success()
        },
        onFailure = { Result.retry() },
    )
}
