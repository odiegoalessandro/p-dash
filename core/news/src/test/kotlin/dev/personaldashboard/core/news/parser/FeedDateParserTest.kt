package dev.personaldashboard.core.news.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class FeedDateParserTest {
    @Test
    fun parsesIsoOffsetDateTime() {
        val parsed = FeedDateParser.parse("2026-01-02T12:00:00-03:00")

        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), parsed)
    }

    @Test
    fun parsesIsoZonedDateTime() {
        val parsed = FeedDateParser.parse("2026-01-02T12:00:00-03:00[America/Sao_Paulo]")

        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), parsed)
    }

    @Test
    fun parsesIsoInstant() {
        val parsed = FeedDateParser.parse("2026-01-02T15:00:00Z")

        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), parsed)
    }

    @Test
    fun parsesIsoLocalDateTimeAsUtc() {
        val parsed = FeedDateParser.parse("2026-01-02T15:00:00")

        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), parsed)
    }

    @Test
    fun parsesIsoLocalDateAsStartOfDayUtc() {
        val parsed = FeedDateParser.parse("2026-01-02")

        assertEquals(Instant.parse("2026-01-02T00:00:00Z"), parsed)
    }

    @Test
    fun parsesRfc1123WithGmt() {
        val parsed = FeedDateParser.parse("Mon, 02 Jan 2006 15:04:05 GMT")

        assertEquals(Instant.parse("2006-01-02T15:04:05Z"), parsed)
    }

    @Test
    fun parsesRfc822NumericOffset() {
        val parsed = FeedDateParser.parse("Mon, 02 Jan 2006 15:04:05 -0300")

        assertEquals(Instant.parse("2006-01-02T18:04:05Z"), parsed)
    }

    @Test
    fun parsesRfc822WithoutWeekday() {
        val parsed = FeedDateParser.parse("02 Jan 2006 15:04:05 +0000")

        assertEquals(Instant.parse("2006-01-02T15:04:05Z"), parsed)
    }

    @Test
    fun parsesShortRfc822WithoutSeconds() {
        val parsed = FeedDateParser.parse("Mon, 02 Jan 2006 15:04 -0300")

        assertEquals(Instant.parse("2006-01-02T18:04:00Z"), parsed)
    }

    @Test
    fun parsesMonthNamesCaseInsensitively() {
        val parsed = FeedDateParser.parse("mon, 02 JAN 2006 15:04:05 -0300")

        assertEquals(Instant.parse("2006-01-02T18:04:05Z"), parsed)
    }

    @Test
    fun normalizesInternalWhitespace() {
        val parsed = FeedDateParser.parse("  Sun,   02   Jan 2006 15:04:05   GMT ")

        assertEquals(Instant.parse("2006-01-02T15:04:05Z"), parsed)
    }

    @Test
    fun returnsNullForNullBlankOrUnparseableInput() {
        assertNull(FeedDateParser.parse(null))
        assertNull(FeedDateParser.parse("   "))
        assertNull(FeedDateParser.parse("tomorrow"))
    }
}
