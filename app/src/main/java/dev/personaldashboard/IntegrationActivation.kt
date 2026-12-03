package dev.personaldashboard

import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.calendar.work.CalendarRefreshScheduler
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.synchronization.work.SyncScheduler
import dev.personaldashboard.core.tasks.work.TasksRefreshScheduler
import dev.personaldashboard.core.youtube.work.YouTubeRefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers the account-scoped production cadences whenever an account becomes
 * active, and keeps an outbox drain queued while local mutations are pending.
 *
 * The feature repositories write entity and outbox rows in one Room transaction
 * and cannot depend on `:core:synchronization` without a cycle, so the drain is
 * triggered here by observing the outbox. Consecutive drafts of the same pending
 * state are ignored (`distinctUntilChanged`) because `SyncWorker` already reschedules
 * itself through WorkManager backoff.
 */
@Singleton
class IntegrationActivation @Inject constructor(
    private val authSession: GoogleAuthSession,
    private val tasksScheduler: TasksRefreshScheduler,
    private val calendarScheduler: CalendarRefreshScheduler,
    private val youTubeScheduler: YouTubeRefreshScheduler,
    private val syncScheduler: SyncScheduler,
    private val database: PDashDatabase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        scope.launch {
            authSession.activeAccount
                .map { account -> account?.subject }
                .distinctUntilChanged()
                .collectLatest { accountId -> accountId?.let { activate(it) } }
        }
    }

    private suspend fun activate(accountId: String) {
        tasksScheduler.schedulePeriodic()
        calendarScheduler.schedulePeriodic(accountId)
        youTubeScheduler.schedulePeriodic(accountId)
        syncScheduler.enqueue(accountId)
        observeOutbox(accountId)
    }

    private suspend fun observeOutbox(accountId: String) {
        database.outboxOperationDao().observeAll(accountId)
            .map { operations -> operations.isNotEmpty() }
            .distinctUntilChanged()
            .collect { hasPending -> if (hasPending) syncScheduler.enqueue(accountId) }
    }
}
