package dev.personaldashboard.core.synchronization.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.personaldashboard.core.synchronization.SyncEngine
import java.time.Clock
import java.time.Instant

/**
 * Drains one account's outbox while connectivity is available.
 *
 * A deferred (transiently failed) operation asks WorkManager for another run;
 * its delay comes from the same exponential policy the engine used to schedule
 * the operation. Permanent failures and conflicts do not retry: they wait for
 * the user, so this work finishes successfully and leaves them visible.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parameters: WorkerParameters,
    private val engine: SyncEngine,
    private val clock: Clock,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val accountId = inputData.getString(SyncScheduler.INPUT_ACCOUNT_ID) ?: return Result.failure()
        val summary = engine.processAccount(accountId)
        val nextDue = engine.nextDueAt(accountId)
        val shouldRetry = summary.deferred > 0 || nextDue?.isAfter(Instant.now(clock)) == true
        return if (shouldRetry) Result.retry() else Result.success()
    }
}
