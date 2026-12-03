package dev.personaldashboard.feature.dashboard

import kotlinx.coroutines.flow.Flow

/**
 * UI-only snapshot of sync health (D10): how many local mutations are still
 * waiting in the outbox and whether the device currently has connectivity. It
 * never triggers synchronization; it only describes what already exists.
 */
data class SyncStatus(
    val pendingCount: Int = 0,
    val isOnline: Boolean = true,
) {
    /** Whether the header should show the chip at all. */
    val isVisible: Boolean get() = !isOnline || pendingCount > 0
}

/**
 * Supplies [SyncStatus] to the dashboard chrome. The implementation lives in the
 * app module, which owns the outbox and the connectivity manager; features only
 * read the snapshot.
 */
interface SyncStatusProvider {
    val status: Flow<SyncStatus>
}
