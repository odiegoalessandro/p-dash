package dev.personaldashboard.core.synchronization.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.synchronization.retry.SyncRetryPolicy
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules one outbox drain per account.
 *
 * Work is unique by account, so two enqueues can never start two processors for
 * the same outbox, and it requires connectivity because every operation is a
 * remote mutation. The retry cadence is derived from [SyncRetryPolicy], the same
 * policy the engine applies to each operation, so WorkManager and the engine
 * agree on when a deferred operation becomes due.
 */
@Singleton
class SyncScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val retryPolicy: SyncRetryPolicy,
) {
    /** Enqueues a drain, keeping any run already pending for the same account. */
    fun enqueue(accountId: String): UUID {
        val request = buildRequest(accountId)
        workManager().enqueueUniqueWork(uniqueWorkName(accountId), ExistingWorkPolicy.KEEP, request)
        return request.id
    }

    internal fun buildRequest(accountId: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, backoffDelayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(INPUT_ACCOUNT_ID to accountId))
            .addTag(SYNC_TAG)
            .build()

    /** The exponential backoff base, taken from the engine's own retry policy. */
    internal val backoffDelayMillis: Long
        get() = retryPolicy.firstRetryDelay.toMillis()

    private fun workManager(): WorkManager = WorkManager.getInstance(context)

    companion object {
        const val INPUT_ACCOUNT_ID = "accountId"
        const val SYNC_TAG = "pdash-sync"

        fun uniqueWorkName(accountId: String): String = "$SYNC_TAG:$accountId"
    }
}
