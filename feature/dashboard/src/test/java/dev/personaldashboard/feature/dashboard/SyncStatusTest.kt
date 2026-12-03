package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.designsystem.components.SyncStateKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncStatusTest {

    @Test
    fun idleOnlineSnapshotIsHiddenAndCalm() {
        val status = SyncStatus()

        assertFalse(status.isVisible)
        assertEquals(SyncStateKind.PENDING, status.kind)
    }

    @Test
    fun offlineIsVisibleAndCalm() {
        val status = SyncStatus(isOnline = false)

        assertTrue(status.isVisible)
        assertEquals(SyncStateKind.PENDING, status.kind)
    }

    @Test
    fun pendingIsVisibleAndCalm() {
        val status = SyncStatus(pendingCount = 2)

        assertTrue(status.isVisible)
        assertEquals(SyncStateKind.PENDING, status.kind)
    }

    @Test
    fun retryScheduledIsAVisibleWarning() {
        val status = SyncStatus(retryCount = 1)

        assertTrue(status.isVisible)
        assertEquals(SyncStateKind.RETRYING, status.kind)
    }

    @Test
    fun conflictOutranksRetry() {
        val status = SyncStatus(pendingCount = 1, retryCount = 1, conflictCount = 1)

        assertEquals(SyncStateKind.CONFLICT, status.kind)
    }

    @Test
    fun permanentFailureOutranksEverything() {
        val status = SyncStatus(
            pendingCount = 1,
            retryCount = 1,
            conflictCount = 1,
            failedCount = 1,
        )

        assertTrue(status.isVisible)
        assertEquals(SyncStateKind.FAILED, status.kind)
    }
}
