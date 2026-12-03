package dev.personaldashboard.core.news.parser

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

/**
 * Parses the date shapes real feeds use: RFC 822/1123 `pubDate` values
 * (optional weekday, `-0000`/`+HHMM` offsets) and ISO-8601 `dc:date`/Atom
 * timestamps. An unparseable value returns null so the caller can order the
 * item by its fetch time instead of dropping it.
 */
object FeedDateParser {
    fun parse(raw: String?): Instant? {
        val text = raw?.trim()?.replace(WHITESPACE_REGEX, " ")
        if (text.isNullOrEmpty()) return null
        return parseIso(text) ?: parseRfc822(text)
    }

    private fun parseIso(text: String): Instant? =
        listOfNotNull(
            runCatching { OffsetDateTime.parse(text).toInstant() }.getOrNull(),
            runCatching { ZonedDateTime.parse(text).toInstant() }.getOrNull(),
            runCatching { Instant.parse(text) }.getOrNull(),
            runCatching { LocalDateTime.parse(text).toInstant(ZoneOffset.UTC) }.getOrNull(),
            runCatching { LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant() }.getOrNull(),
        ).firstOrNull()

    private fun parseRfc822(text: String): Instant? =
        parseRfc822Candidate(text)
            ?: parseRfc822Candidate(WEEKDAY_PREFIX_REGEX.replace(text, ""))

    private fun parseRfc822Candidate(text: String): Instant? =
        RFC822_FORMATTERS.firstNotNullOfOrNull { formatter ->
            runCatching { OffsetDateTime.parse(text, formatter).toInstant() }.getOrNull()
                ?: runCatching { ZonedDateTime.parse(text, formatter).toInstant() }.getOrNull()
        }
}

private val WHITESPACE_REGEX = Regex("\\s+")

/*
 * Real feeds publish weekdays that contradict the date. The weekday is
 * redundant, so the second attempt strips it and parses the remaining fields.
 */
private val WEEKDAY_PREFIX_REGEX = Regex("^[A-Za-z]{3},?\\s+")

private val RFC822_FORMATTERS: List<DateTimeFormatter> = listOf(
    DateTimeFormatter.RFC_1123_DATE_TIME,
    rfc822Pattern("EEE, dd MMM yyyy HH:mm:ss Z"),
    rfc822Pattern("dd MMM yyyy HH:mm:ss Z"),
    rfc822Pattern("EEE, dd MMM yyyy HH:mm Z"),
    rfc822Pattern("dd MMM yyyy HH:mm Z"),
    rfc822Pattern("dd MMM yyyy HH:mm:ss z"),
    rfc822Pattern("dd MMM yyyy HH:mm z"),
)

private fun rfc822Pattern(pattern: String): DateTimeFormatter =
    DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern(pattern)
        .toFormatter(Locale.ENGLISH)
