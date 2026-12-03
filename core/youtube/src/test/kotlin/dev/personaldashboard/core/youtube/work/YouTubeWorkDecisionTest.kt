package dev.personaldashboard.core.youtube.work

import dev.personaldashboard.core.youtube.YouTubeFailure
import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeWorkDecisionTest {
    @Test
    fun quotaExhaustionPausesUntilTheReset() {
        assertEquals(YouTubeWorkDecision.QUOTA_PAUSE, YouTubeFailure.QuotaExceeded.workDecision())
    }

    @Test
    fun transientFailuresRetry() {
        val transient = listOf(
            YouTubeFailure.RateLimited(1_000L),
            YouTubeFailure.ServerError(500),
            YouTubeFailure.NetworkUnavailable,
        )

        transient.forEach { failure ->
            assertEquals("expected retry for $failure", YouTubeWorkDecision.RETRY, failure.workDecision())
        }
    }

    @Test
    fun userActionFailuresStop() {
        val permanent = listOf(
            YouTubeFailure.Unauthorized,
            YouTubeFailure.Forbidden,
            YouTubeFailure.NotFound,
            YouTubeFailure.MalformedResponse,
            YouTubeFailure.Unexpected(418),
        )

        permanent.forEach { failure ->
            assertEquals("expected stop for $failure", YouTubeWorkDecision.STOP, failure.workDecision())
        }
    }
}
