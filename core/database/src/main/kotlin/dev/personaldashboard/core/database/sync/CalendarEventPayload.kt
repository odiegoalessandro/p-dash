package dev.personaldashboard.core.database.sync

import dev.personaldashboard.core.model.CalendarEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The JSON persisted in a calendar event's outbox operation. Instant values are
 * ISO-8601 strings so the stored payload stays stable across processes and can
 * be compared field by field with the remote copy during a merge.
 */
@Serializable
data class CalendarEventPayload(
    val id: String,
    val accountId: String,
    val calendarId: String,
    val summary: String,
    val startAt: String,
    val endAt: String,
    val timeZone: String,
    val updatedAt: String,
    val description: String? = null,
    val reminderMinutes: Int? = null,
    val remoteId: String? = null,
    val remoteVersion: String? = null,
    val isDeleted: Boolean = false,
) {
    companion object {
        fun from(event: CalendarEvent): CalendarEventPayload = CalendarEventPayload(
            id = event.id,
            accountId = event.accountId,
            calendarId = event.calendarId,
            summary = event.summary,
            startAt = event.startAt.toString(),
            endAt = event.endAt.toString(),
            timeZone = event.timeZone,
            updatedAt = event.updatedAt.toString(),
            description = event.description,
            reminderMinutes = event.reminderMinutes,
            remoteId = event.remoteId,
            remoteVersion = event.remoteVersion,
            isDeleted = event.isDeleted,
        )
    }
}

object CalendarEventPayloadCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(event: CalendarEvent): String = json.encodeToString(CalendarEventPayload.from(event))

    fun decode(payload: String): CalendarEventPayload = json.decodeFromString(payload)
}
