package dev.personaldashboard.core.database.converter

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TimeConvertersTest {
    private val converters = TimeConverters()

    @Test
    fun instantRoundTripsThroughEpochMilli() {
        val instant = Instant.parse("2026-01-02T03:04:05.678Z")

        val restored = converters.epochMilliToInstant(converters.instantToEpochMilli(instant))

        assertEquals(instant, restored)
    }

    @Test
    fun localDateRoundTripsThroughIsoString() {
        val date = LocalDate.of(2026, 2, 10)

        val restored = converters.isoToLocalDate(converters.localDateToIso(date))

        assertEquals(date, restored)
        assertEquals("2026-02-10", converters.localDateToIso(date))
    }
}
