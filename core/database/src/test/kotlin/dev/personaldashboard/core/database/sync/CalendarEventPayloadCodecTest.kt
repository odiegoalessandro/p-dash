package dev.personaldashboard.core.database.sync

import dev.personaldashboard.core.database.calendarEventEntity
import dev.personaldashboard.core.database.mapper.toDomain
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarEventPayloadCodecTest {
    @Test
    fun encodeAndDecodeRoundTrip() {
        val event = calendarEventEntity()
            .toDomain()
            .copy(
                description = "Bring insurance card",
                remoteId = "remote-event-1",
                remoteVersion = "etag-7",
                isDeleted = true,
            )

        val decoded = CalendarEventPayloadCodec.decode(CalendarEventPayloadCodec.encode(event))

        assertEquals(event.id, decoded.id)
        assertEquals(event.accountId, decoded.accountId)
        assertEquals(event.calendarId, decoded.calendarId)
        assertEquals(event.summary, decoded.summary)
        assertEquals(event.startAt.toString(), decoded.startAt)
        assertEquals(event.endAt.toString(), decoded.endAt)
        assertEquals(event.timeZone, decoded.timeZone)
        assertEquals(event.updatedAt.toString(), decoded.updatedAt)
        assertEquals("Bring insurance card", decoded.description)
        assertEquals(30, decoded.reminderMinutes)
        assertEquals("remote-event-1", decoded.remoteId)
        assertEquals("etag-7", decoded.remoteVersion)
        assertEquals(true, decoded.isDeleted)
    }

    @Test
    fun decodeIgnoresUnknownFields() {
        val payload = CalendarEventPayloadCodec.decode(
            """
            {"id":"event-9","accountId":"account-1","calendarId":"calendar-1",
            "summary":"Dentist","startAt":"2026-01-02T03:04:05Z",
            "endAt":"2026-01-02T04:04:05Z","timeZone":"America/Sao_Paulo",
            "updatedAt":"2026-01-02T03:04:05Z","reminderMinutes":15,
            "addedByAFutureVersion":true}
            """.trimIndent(),
        )

        assertEquals("event-9", payload.id)
        assertEquals("Dentist", payload.summary)
        assertEquals(15, payload.reminderMinutes)
    }
}
