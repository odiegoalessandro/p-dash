package dev.personaldashboard.core.youtube.work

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
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** WorkManager identifiers and cadence for the per-account YouTube refresh. */
internal object YouTubeWork {
    const val INPUT_ACCOUNT_ID = "accountId"
    const val TAG = "youtube"
    const val REFRESH_INTERVAL_HOURS = 6L

    /** YouTube quota resets at midnight Pacific time. */
    val QUOTA_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

    /** Backoff floor accepted by WorkManager for one-time work. */
    const val BACKOFF_SECONDS = 30L

    fun periodicName(accountId: String): String = "$TAG-refresh:$accountId"

    fun manualName(accountId: String): String = "$TAG-refresh-manual:$accountId"

    fun quotaName(accountId: String): String = "$TAG-refresh-quota:$accountId"
}

/**
 * Owns the per-account YouTube WorkManager entries. Periodic work is unique with
 * [ExistingPeriodicWorkPolicy.KEEP], so background re-registration never resets
 * the cadence or stacks duplicates. A quota-exhausted refresh cancels the
 * periodic entry and schedules a single run after the daily quota resets.
 */
@Singleton
class YouTubeRefreshScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    /** Registers (or keeps) the six-hour periodic refresh for [accountId]. */
    fun schedulePeriodic(accountId: String) {
        workManager().enqueueUniquePeriodicWork(
            YouTubeWork.periodicName(accountId),
            ExistingPeriodicWorkPolicy.KEEP,
            buildPeriodicRequest(accountId),
        )
    }

    /** Enqueues an immediate unique refresh; an already-pending run is kept. */
    fun refreshNow(accountId: String) {
        workManager().enqueueUniqueWork(
            YouTubeWork.manualName(accountId),
            ExistingWorkPolicy.KEEP,
            buildManualRequest(accountId),
        )
    }

    /**
     * Stops the periodic refresh and pauses until the next quota reset, replacing
     * any earlier pause so the delay always reflects the current clock.
     */
    fun scheduleAfterQuotaReset(accountId: String) {
        workManager().cancelUniqueWork(YouTubeWork.periodicName(accountId))
        workManager().enqueueUniqueWork(
            YouTubeWork.quotaName(accountId),
            ExistingWorkPolicy.REPLACE,
            buildQuotaRequest(accountId),
        )
    }

    internal fun buildPeriodicRequest(accountId: String): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<YouTubeRefreshWorker>(
            YouTubeWork.REFRESH_INTERVAL_HOURS,
            TimeUnit.HOURS,
        )
            .setConstraints(networkConstraints())
            .setInputData(accountInput(accountId))
            .addTag(YouTubeWork.TAG)
            .build()

    internal fun buildManualRequest(accountId: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<YouTubeRefreshWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, YouTubeWork.BACKOFF_SECONDS, TimeUnit.SECONDS)
            .setInputData(accountInput(accountId))
            .addTag(YouTubeWork.TAG)
            .build()

    internal fun buildQuotaRequest(accountId: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<YouTubeRefreshWorker>()
            .setConstraints(networkConstraints())
            .setInitialDelay(millisUntilQuotaReset(), TimeUnit.MILLISECONDS)
            .setInputData(accountInput(accountId))
            .addTag(YouTubeWork.TAG)
            .build()

    /** Milliseconds from now until the next midnight in Pacific time. */
    internal fun millisUntilQuotaReset(): Long {
        val now = Instant.now(clock)
        val nextMidnight = now.atZone(YouTubeWork.QUOTA_ZONE)
            .toLocalDate()
            .plusDays(1)
            .atStartOfDay(YouTubeWork.QUOTA_ZONE)
            .toInstant()
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(0L)
    }

    private fun accountInput(accountId: String) =
        workDataOf(YouTubeWork.INPUT_ACCOUNT_ID to accountId)

    private fun networkConstraints(): Constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun workManager(): WorkManager = WorkManager.getInstance(context)
}
