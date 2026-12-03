package dev.personaldashboard.core.youtube.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.youtube.IntegrationsResult
import dev.personaldashboard.core.youtube.YouTubeRepository

/**
 * Background entry point for the YouTube cache. Re-asserts the periodic
 * schedule, refreshes one account and translates the classified failure into a
 * WorkManager outcome: transient failures retry, quota exhaustion pauses until
 * the reset, and 401/403 wait for the user. Room keeps the last cache intact.
 */
@HiltWorker
class YouTubeRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: YouTubeRepository,
    private val scheduler: YouTubeRefreshScheduler,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val accountId = inputData.getString(YouTubeWork.INPUT_ACCOUNT_ID) ?: return Result.failure()
        scheduler.schedulePeriodic(accountId)
        val decision = runCatching { repository.refresh(accountId) }.fold(
            onSuccess = { result -> result.toDecision() },
            onFailure = { YouTubeWorkDecision.RETRY },
        )
        return when (decision) {
            YouTubeWorkDecision.SUCCESS -> Result.success()
            YouTubeWorkDecision.RETRY -> Result.retry()
            YouTubeWorkDecision.STOP -> Result.failure()
            YouTubeWorkDecision.QUOTA_PAUSE -> {
                scheduler.scheduleAfterQuotaReset(accountId)
                Result.failure()
            }
        }
    }

    private fun IntegrationsResult<*>.toDecision(): YouTubeWorkDecision =
        when (this) {
            is IntegrationsResult.Success -> YouTubeWorkDecision.SUCCESS
            is IntegrationsResult.Failure -> failure.workDecision()
        }
}
