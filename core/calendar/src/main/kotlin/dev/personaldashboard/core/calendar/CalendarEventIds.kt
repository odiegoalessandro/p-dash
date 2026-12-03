package dev.personaldashboard.core.calendar

import java.util.UUID

/**
 * Client-generated calendar event identifiers.
 *
 * Google accepts a client-supplied event id on insert: base32hex `[a-v0-9]`,
 * 5–1024 characters. A UUID stripped of its hyphens satisfies that alphabet.
 * The repository uses the same value as the local event id, so a remote id and
 * its local row always match and an outbox delete can still resolve the
 * calendar after the row is tombstoned.
 */
internal object CalendarEventIds {
    private val ALLOWED = Regex(
        "[a-v0-9]{${CalendarEndpoints.BASE32HEX_MIN_LENGTH}," +
            "${CalendarEndpoints.BASE32HEX_MAX_LENGTH}}",
    )

    fun newEventId(): String = UUID.randomUUID().toString().replace("-", "").lowercase()

    /** Normalises a UUID-like value to a valid client event id, or null when it cannot be one. */
    fun normalize(raw: String?): String? {
        val compact = raw?.trim()?.lowercase()?.replace("-", "") ?: return null
        return compact.takeIf { ALLOWED.matches(it) }
    }
}
