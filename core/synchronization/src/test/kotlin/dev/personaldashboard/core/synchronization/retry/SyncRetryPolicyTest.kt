package dev.personaldashboard.core.synchronization.retry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration

class SyncRetryPolicyTest {
    private val policy = SyncRetryPolicy()

    @Test
    fun producesExponentialDelays() {
        assertEquals(Duration.ofSeconds(30), policy.delayAfter(1))
        assertEquals(Duration.ofSeconds(60), policy.delayAfter(2))
        assertEquals(Duration.ofSeconds(120), policy.delayAfter(3))
    }

    @Test
    fun capsTheDelayAtWorkManagersMaximumBackoff() {
        assertEquals(Duration.ofHours(5), policy.delayAfter(20))
    }

    @Test
    fun exposesTheFirstRetryDelayForWorkManager() {
        assertEquals(Duration.ofSeconds(30), policy.firstRetryDelay)
    }

    @Test
    fun rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException::class.java) { SyncRetryPolicy(initialDelay = Duration.ZERO) }
        assertThrows(IllegalArgumentException::class.java) {
            SyncRetryPolicy(initialDelay = Duration.ofSeconds(10), maxDelay = Duration.ofSeconds(5))
        }
    }

    @Test
    fun rejectsANonPositiveAttempt() {
        assertThrows(IllegalArgumentException::class.java) { policy.delayAfter(0) }
    }
}
