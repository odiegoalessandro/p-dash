package dev.personaldashboard

import dev.personaldashboard.core.authentication.GoogleAccount
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.calendar.work.CalendarRefreshScheduler
import dev.personaldashboard.core.database.repository.AccountRegistrar
import dev.personaldashboard.core.tasks.work.TasksRefreshScheduler
import dev.personaldashboard.core.youtube.work.YouTubeRefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers the account-scoped production cadences whenever an account becomes
 * active.
 *
 * The `accounts` row is written first because every account-scoped table
 * declares a foreign key against `accounts(id)` and Room enforces it; scheduling
 * or writing account-scoped work before the row exists fails with
 * `SQLITE_CONSTRAINT_FOREIGNKEY`. Outbox draining is delegated to
 * [OutboxDrainObserver] so this class stays focused on activation.
 */
@Singleton
class IntegrationActivation @Inject constructor(
    private val authSession: GoogleAuthSession,
    private val accountRegistrar: AccountRegistrar,
    private val tasksScheduler: TasksRefreshScheduler,
    private val calendarScheduler: CalendarRefreshScheduler,
    private val youTubeScheduler: YouTubeRefreshScheduler,
    private val outboxDrainObserver: OutboxDrainObserver,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        scope.launch {
            authSession.activeAccount
                .distinctUntilChanged { previous, current -> previous?.subject == current?.subject }
                .collectLatest { account -> account?.let { activate(it) } }
        }
    }

    private suspend fun activate(account: GoogleAccount) {
        // The accounts row must exist before any FK-scoped row can be written.
        accountRegistrar.register(account.subject, account.email, account.displayName)
        tasksScheduler.schedulePeriodic()
        calendarScheduler.schedulePeriodic(account.subject)
        youTubeScheduler.schedulePeriodic(account.subject)
        outboxDrainObserver.start(account.subject)
    }
}
