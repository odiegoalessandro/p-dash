package dev.personaldashboard.core.weather.freshness

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ForecastFreshnessTest {
    private val now = Instant.parse("2026-01-02T15:00:00Z")

    @Test
    fun justFetchedForecastIsFresh() {
        assertEquals(ForecastFreshness.FRESH, calculateMinutesAgo(0))
    }

    @Test
    fun sixtyMinutesOldIsStillFresh() {
        assertEquals(ForecastFreshness.FRESH, calculateMinutesAgo(60))
    }

    @Test
    fun sixtyOneMinutesOldIsStale() {
        assertEquals(ForecastFreshness.STALE, calculateMinutesAgo(61))
    }

    @Test
    fun oneHundredEightyMinutesOldIsStillStale() {
        assertEquals(ForecastFreshness.STALE, calculateMinutesAgo(180))
    }

    @Test
    fun beyondOneHundredEightyMinutesIsExpired() {
        assertEquals(ForecastFreshness.EXPIRED, calculateMinutesAgo(181))
    }

    @Test
    fun subMinuteAgeIsTruncatedToFresh() {
        val fetchedAt = now.minusSeconds(59)

        assertEquals(ForecastFreshness.FRESH, ForecastFreshnessCalculator.calculate(fetchedAt, now))
    }

    private fun calculateMinutesAgo(minutes: Long): ForecastFreshness =
        ForecastFreshnessCalculator.calculate(now.minusSeconds(minutes * 60L), now)
}
