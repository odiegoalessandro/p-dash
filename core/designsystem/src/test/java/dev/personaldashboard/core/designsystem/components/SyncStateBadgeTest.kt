package dev.personaldashboard.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncStateBadgeTest {

    @Test
    fun pendingIsCalmAndIconless() {
        assertEquals(SyncStateTone.NEUTRAL, SyncStateKind.PENDING.tone)
        assertNull(SyncStateKind.PENDING.icon)
    }

    @Test
    fun retryingWarnsWithTheRefreshIcon() {
        assertEquals(SyncStateTone.WARNING, SyncStateKind.RETRYING.tone)
        assertEquals(Icons.Filled.Refresh, SyncStateKind.RETRYING.icon)
    }

    @Test
    fun conflictAndFailureAreErrorsWithDistinctIcons() {
        assertEquals(SyncStateTone.ERROR, SyncStateKind.CONFLICT.tone)
        assertEquals(SyncStateTone.ERROR, SyncStateKind.FAILED.tone)
        assertEquals(Icons.Filled.Warning, SyncStateKind.CONFLICT.icon)
        assertEquals(Icons.Filled.Clear, SyncStateKind.FAILED.icon)
        assertNotEquals(SyncStateKind.CONFLICT.icon, SyncStateKind.FAILED.icon)
    }
}
