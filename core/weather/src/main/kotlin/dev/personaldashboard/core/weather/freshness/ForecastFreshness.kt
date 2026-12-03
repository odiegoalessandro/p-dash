package dev.personaldashboard.core.weather.freshness

import java.time.Duration
import java.time.Instant

/** How old the cached forecast is, relative to the injected clock. */
enum class ForecastFreshness {
    FRESH,
    STALE,
    EXPIRED,
}

/**
 * Freshness thresholds: FRESH up to 60 minutes, STALE from 60 to 180 minutes,
 * EXPIRED beyond 180 minutes. Freshness never deletes the cache; the UI shows
 * the badge and the alert evaluator applies its own stricter age limit.
 */
object ForecastFreshnessCalculator {
    const val FRESH_MAX_MINUTES = 60L
    const val STALE_MAX_MINUTES = 180L

    fun calculate(fetchedAt: Instant, now: Instant): ForecastFreshness {
        val ageMinutes = Duration.between(fetchedAt, now).toMinutes()
        return when {
            ageMinutes <= FRESH_MAX_MINUTES -> ForecastFreshness.FRESH
            ageMinutes <= STALE_MAX_MINUTES -> ForecastFreshness.STALE
            else -> ForecastFreshness.EXPIRED
        }
    }
}
