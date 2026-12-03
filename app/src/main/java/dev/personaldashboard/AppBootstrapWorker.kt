package dev.personaldashboard

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Runs the one-time startup sequence on a background thread and asks WorkManager
 * to retry if any step fails, so a transient failure is not lost on relaunch.
 */
@HiltWorker
class AppBootstrapWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val bootstrapTasks: BootstrapTasks,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = runCatching { bootstrapTasks.run() }.fold(
        onSuccess = { Result.success() },
        onFailure = { Result.retry() },
    )
}
