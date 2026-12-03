package dev.personaldashboard

import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.feature.dashboard.SyncStatus
import dev.personaldashboard.feature.dashboard.SyncStatusProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Read-only sync snapshot for the dashboard header (D10). It counts the outbox
 * mutations of the active account by severity and combines them with
 * connectivity. It observes existing state only and never enqueues or performs
 * synchronization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ActiveAccountSyncStatusProvider @Inject constructor(
    private val authSession: GoogleAuthSession,
    private val connectivityObserver: ConnectivityObserver,
    private val database: PDashDatabase,
) : SyncStatusProvider {
    private val counts: Flow<SyncStatus> = authSession.activeAccount
        .flatMapLatest { account ->
            if (account == null) {
                flowOf(SyncStatus())
            } else {
                val dao = database.outboxOperationDao()
                combine(
                    dao.observeUnsyncedCount(account.subject),
                    dao.observeCount(accountId = account.subject, state = OutboxOperationState.RETRY_WAIT),
                    dao.observeCount(accountId = account.subject, state = OutboxOperationState.CONFLICT),
                    dao.observeCount(accountId = account.subject, state = OutboxOperationState.PERMANENT_FAILURE),
                ) { pending, retry, conflict, failed ->
                    SyncStatus(
                        pendingCount = pending,
                        retryCount = retry,
                        conflictCount = conflict,
                        failedCount = failed,
                    )
                }
            }
        }

    override val status: Flow<SyncStatus> = combine(
        counts,
        connectivityObserver.isOnline,
    ) { snapshot, isOnline ->
        snapshot.copy(isOnline = isOnline)
    }
}
