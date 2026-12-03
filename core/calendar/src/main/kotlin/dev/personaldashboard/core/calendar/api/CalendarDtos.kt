package dev.personaldashboard.core.calendar.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `calendarList.list` envelope. Fields we do not model are ignored by the decoder. */
@Serializable
data class CalendarListResponse(
    val items: List<CalendarListEntryDto> = emptyList(),
    val nextPageToken: String? = null,
)

@Serializable
data class CalendarListEntryDto(
    val id: String? = null,
    val summary: String? = null,
    val timeZone: String? = null,
    val accessRole: String? = null,
    val primary: Boolean? = null,
    val deleted: Boolean? = null,
)

/** `events.list` envelope. */
@Serializable
data class CalendarEventsResponse(
    val items: List<CalendarEventDto> = emptyList(),
    val nextPageToken: String? = null,
)

@Serializable
data class CalendarEventDto(
    val id: String? = null,
    val etag: String? = null,
    val status: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val start: EventDateTimeDto? = null,
    val end: EventDateTimeDto? = null,
    val organizer: EventOrganizerDto? = null,
    val attendees: List<EventAttendeeDto> = emptyList(),
    val recurrence: List<String> = emptyList(),
    val reminders: EventRemindersDto? = null,
    val updated: String? = null,
    val sequence: Int? = null,
) {
    /** Writes are limited to simple events we own; see the ticket's writability rule. */
    fun isWritableSimpleEvent(): Boolean =
        organizer?.self == true && attendees.isEmpty() && recurrence.isEmpty()
}

@Serializable
data class EventDateTimeDto(
    val dateTime: String? = null,
    val date: String? = null,
    val timeZone: String? = null,
)

@Serializable
data class EventOrganizerDto(
    val self: Boolean? = null,
    val email: String? = null,
)

@Serializable
data class EventAttendeeDto(
    val email: String? = null,
)

@Serializable
data class EventRemindersDto(
    val useDefault: Boolean? = null,
    val overrides: List<EventReminderOverrideDto> = emptyList(),
)

@Serializable
data class EventReminderOverrideDto(
    val method: String? = null,
    val minutes: Int? = null,
)

/** `events.insert` body. Output-only fields are deliberately absent. */
@Serializable
data class EventInsertBody(
    val id: String,
    val summary: String,
    val description: String? = null,
    val start: EventDateTimeBody,
    val end: EventDateTimeBody,
    val reminders: EventRemindersBody,
    val sequence: Int = 0,
)

/**
 * `events.patch` body. `description` is non-null so patching can clear it with an
 * empty string; omitting the field would leave the remote value untouched.
 */
@Serializable
data class EventPatchBody(
    val summary: String,
    val description: String,
    val start: EventDateTimeBody,
    val end: EventDateTimeBody,
    val reminders: EventRemindersBody,
)

@Serializable
data class EventDateTimeBody(
    val dateTime: String,
    val timeZone: String,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class EventRemindersBody(
    // Always serialised: omitting `useDefault:false` would let Google fall back
    // to the calendar's default reminders instead of the explicit override.
    @EncodeDefault
    @SerialName("useDefault")
    val useDefault: Boolean = false,
    val overrides: List<EventReminderOverrideBody> = emptyList(),
)

@Serializable
data class EventReminderOverrideBody(
    val method: String,
    val minutes: Int,
)
