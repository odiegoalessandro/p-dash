package dev.personaldashboard.core.news.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.news.model.NewsRepository

/**
 * Re-asserts the periodic schedule and refreshes every enabled source. A run
 * where at least one source succeeded keeps its cache and reports success; only
 * a total failure asks WorkManager to retry. The repository never deletes cached
 * headlines on failure.
 */
@HiltWorker
class NewsRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: NewsRepository,
    private val scheduler: NewsRefreshScheduler,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = runCatching {
        scheduler.schedule()
        repository.refresh()
    }.fold(
        onSuccess = { summary ->
            if (summary.successCount == 0 && summary.failureCount > 0) Result.retry() else Result.success()
        },
        onFailure = { Result.retry() },
    )
}
