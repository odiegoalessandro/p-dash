package dev.personaldashboard.core.calendar.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.calendar.CalendarEndpoints
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** WorkManager identifiers for the per-account calendar refresh. */
internal object CalendarWork {
    const val INPUT_ACCOUNT_ID = "accountId"
    const val TAG = "calendar"
    const val BACKOFF_SECONDS = 30L

    fun periodicName(accountId: String): String = "$TAG-refresh:$accountId"

    fun manualName(accountId: String): String = "$TAG-refresh-manual:$accountId"
}

/**
 * Owns the per-account calendar WorkManager entries. The periodic entry is
 * unique with [ExistingPeriodicWorkPolicy.KEEP], so re-registration never resets
 * the 15-minute cadence or stacks duplicates.
 */
@Singleton
class CalendarRefreshScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun schedulePeriodic(accountId: String) {
        workManager().enqueueUniquePeriodicWork(
            CalendarWork.periodicName(accountId),
            ExistingPeriodicWorkPolicy.KEEP,
            buildPeriodicRequest(accountId),
        )
    }

    fun refreshNow(accountId: String) {
        workManager().enqueueUniqueWork(
            CalendarWork.manualName(accountId),
            ExistingWorkPolicy.KEEP,
            buildManualRequest(accountId),
        )
    }

    internal fun buildPeriodicRequest(accountId: String): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<CalendarRefreshWorker>(
            CalendarEndpoints.REFRESH_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints())
            .setInputData(accountInput(accountId))
            .addTag(CalendarWork.TAG)
            .build()

    internal fun buildManualRequest(accountId: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<CalendarRefreshWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                CalendarWork.BACKOFF_SECONDS,
                TimeUnit.SECONDS,
            )
            .setInputData(accountInput(accountId))
            .addTag(CalendarWork.TAG)
            .build()

    private fun accountInput(accountId: String) =
        workDataOf(CalendarWork.INPUT_ACCOUNT_ID to accountId)

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun workManager(): WorkManager = WorkManager.getInstance(context)
}
