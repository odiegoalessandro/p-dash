package dev.personaldashboard

import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.database.PDashDatabase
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
 * Read-only sync snapshot for the dashboard header (D10). It counts the pending
 * outbox mutations of the active account and combines them with connectivity. It
 * observes existing state only and never enqueues or performs synchronization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ActiveAccountSyncStatusProvider @Inject constructor(
    private val authSession: GoogleAuthSession,
    private val connectivityObserver: ConnectivityObserver,
    database: PDashDatabase,
) : SyncStatusProvider {
    private val pendingCount: Flow<Int> = authSession.activeAccount
        .flatMapLatest { account ->
            if (account == null) {
                flowOf(0)
            } else {
                database.outboxOperationDao().observeUnsyncedCount(account.subject)
            }
        }

    override val status: Flow<SyncStatus> = combine(
        pendingCount,
        connectivityObserver.isOnline,
    ) { pending, isOnline ->
        SyncStatus(pendingCount = pending, isOnline = isOnline)
    }
}
