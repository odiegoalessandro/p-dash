package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.designsystem.components.SyncStateKind
import kotlinx.coroutines.flow.Flow

/**
 * UI-only snapshot of sync health (D10): how many local mutations are still
 * waiting in the outbox, split by severity, and whether the device currently has
 * connectivity. It never triggers synchronization; it only describes what
 * already exists.
 */
data class SyncStatus(
    val pendingCount: Int = 0,
    val isOnline: Boolean = true,
    val retryCount: Int = 0,
    val conflictCount: Int = 0,
    val failedCount: Int = 0,
) {
    /** The most severe state present, driving the chip's colour and icon. */
    val kind: SyncStateKind
        get() = when {
            failedCount > 0 -> SyncStateKind.FAILED
            conflictCount > 0 -> SyncStateKind.CONFLICT
            retryCount > 0 -> SyncStateKind.RETRYING
            else -> SyncStateKind.PENDING
        }

    /** Whether the header should show the chip at all. */
    val isVisible: Boolean
        get() = !isOnline || pendingCount > 0 || retryCount > 0 ||
            conflictCount > 0 || failedCount > 0
}

/**
 * Supplies [SyncStatus] to the dashboard chrome. The implementation lives in the
 * app module, which owns the outbox and the connectivity manager; features only
 * read the snapshot.
 */
interface SyncStatusProvider {
    val status: Flow<SyncStatus>
}
