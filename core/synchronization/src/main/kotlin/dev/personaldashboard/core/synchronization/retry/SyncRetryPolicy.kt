package dev.personaldashboard.core.synchronization.retry

import java.time.Duration
import kotlin.math.pow

/**
 * Exponential backoff for retryable failures. The delay depends only on how
 * many attempts have been made, so it is deterministic and testable.
 */
class SyncRetryPolicy(
    private val initialDelay: Duration = Duration.ofSeconds(DEFAULT_INITIAL_DELAY_SECONDS),
    private val multiplier: Double = DEFAULT_MULTIPLIER,
    private val maxDelay: Duration = Duration.ofHours(DEFAULT_MAX_DELAY_HOURS),
) {
    init {
        require(!initialDelay.isNegative && !initialDelay.isZero) { "initialDelay must be positive" }
        require(multiplier >= MINIMUM_MULTIPLIER) { "multiplier must be at least $MINIMUM_MULTIPLIER" }
        require(maxDelay >= initialDelay) { "maxDelay must be at least initialDelay" }
    }

    /** Delay before the first retry; the base of the exponential schedule. */
    val firstRetryDelay: Duration
        get() = initialDelay

    /** Delay before the next attempt, where [attempt] is 1 for the first failure. */
    fun delayAfter(attempt: Int): Duration {
        require(attempt >= 1) { "attempt must be at least 1" }
        val initialMillis = initialDelay.toMillis().toDouble()
        val raw = initialMillis * multiplier.pow((attempt - 1).toDouble())
        val capped = raw.coerceAtMost(maxDelay.toMillis().toDouble())
        return Duration.ofMillis(capped.toLong())
    }

    private companion object {
        const val DEFAULT_INITIAL_DELAY_SECONDS = 30L
        const val DEFAULT_MULTIPLIER = 2.0

        // WorkManager caps retry backoff at WorkRequest.MAX_BACKOFF_MILLIS (5
        // hours). Matching that ceiling keeps the worker's own retry cadence
        // identical to the engine's schedule, so a deferred operation is due
        // exactly when WorkManager runs the worker again.
        const val DEFAULT_MAX_DELAY_HOURS = 5L
        const val MINIMUM_MULTIPLIER = 1.0
    }
}
