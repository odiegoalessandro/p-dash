package dev.personaldashboard.core.calendar.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.authentication.ActiveAccountStore
import dev.personaldashboard.core.calendar.CalendarRefreshResult
import dev.personaldashboard.core.calendar.CalendarRepository

/**
 * Background entry point for the calendar cache. Re-asserts the periodic
 * schedule, refreshes the account's selected calendars and retries only when
 * every failure was transient. Room keeps the cached window on failure.
 */
@HiltWorker
class CalendarRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: CalendarRepository,
    private val scheduler: CalendarRefreshScheduler,
    private val accountStore: ActiveAccountStore,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = run {
        val accountId = inputData.getString(CalendarWork.INPUT_ACCOUNT_ID)
            ?: accountStore.load()?.subject
            ?: return@run Result.success()

        scheduler.schedulePeriodic(accountId)
        val result = runCatching { repository.refresh(accountId) }.getOrNull()
            ?: return@run Result.retry()
        decision(result)
    }

    private fun decision(result: CalendarRefreshResult): Result = when {
        result.failures.isEmpty() -> Result.success()
        result.failures.all { it.isTransient() } -> Result.retry()
        else -> Result.success()
    }
}
