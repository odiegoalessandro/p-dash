package dev.personaldashboard

import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.synchronization.work.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps an outbox drain queued while local mutations are pending.
 *
 * The feature repositories write entity and outbox rows in one Room transaction
 * and cannot depend on `:core:synchronization` without a cycle, so the drain is
 * triggered by observing the outbox. Consecutive drafts of the same pending
 * state are ignored (`distinctUntilChanged`) because `SyncWorker` already
 * reschedules itself through WorkManager backoff.
 */
@Singleton
class OutboxDrainObserver @Inject constructor(
    private val database: PDashDatabase,
    private val syncScheduler: SyncScheduler,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var observerJob: Job? = null

    /**
     * Queues the first drain and then one more for every transition to pending,
     * so work left over from a previous process is delivered after activation.
     * Only one account is observed at a time: switching accounts cancels the
     * previous collector so outbox rows cannot leak across accounts.
     */
    fun start(accountId: String) {
        observerJob?.cancel()
        syncScheduler.enqueue(accountId)
        observerJob = scope.launch {
            database.outboxOperationDao().observeAll(accountId)
                .map { operations -> operations.isNotEmpty() }
                .distinctUntilChanged()
                .collect { hasPending -> if (hasPending) syncScheduler.enqueue(accountId) }
        }
    }
}
