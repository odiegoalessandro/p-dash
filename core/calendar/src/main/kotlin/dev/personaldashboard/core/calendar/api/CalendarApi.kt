package dev.personaldashboard.core.calendar.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * Google Calendar v3 endpoints used by the dashboard. Writes always pass
 * `sendUpdates=none` at the call site so attendees are never emailed.
 */
interface CalendarApi {
    @GET("users/me/calendarList")
    suspend fun calendarList(
        @Query("maxResults") maxResults: Int,
        @Query("minAccessRole") minAccessRole: String,
        @Query("pageToken") pageToken: String?,
    ): Response<CalendarListResponse>

    @GET("calendars/{calendarId}/events")
    suspend fun listEvents(
        @Path("calendarId") calendarId: String,
        @Query("timeMin") timeMin: String,
        @Query("timeMax") timeMax: String,
        @QueryMap options: Map<String, String>,
    ): Response<CalendarEventsResponse>

    @GET("calendars/{calendarId}/events/{eventId}")
    suspend fun getEvent(
        @Path("calendarId") calendarId: String,
        @Path("eventId") eventId: String,
        @Query("timeZone") timeZone: String?,
    ): Response<CalendarEventDto>

    @POST("calendars/{calendarId}/events")
    suspend fun insertEvent(
        @Path("calendarId") calendarId: String,
        @Query("sendUpdates") sendUpdates: String,
        @Body body: EventInsertBody,
    ): Response<CalendarEventDto>

    @PATCH("calendars/{calendarId}/events/{eventId}")
    suspend fun patchEvent(
        @Path("calendarId") calendarId: String,
        @Path("eventId") eventId: String,
        @Query("sendUpdates") sendUpdates: String,
        @Header("If-Match") ifMatch: String,
        @Body body: EventPatchBody,
    ): Response<CalendarEventDto>

    @DELETE("calendars/{calendarId}/events/{eventId}")
    suspend fun deleteEvent(
        @Path("calendarId") calendarId: String,
        @Path("eventId") eventId: String,
        @Query("sendUpdates") sendUpdates: String,
        @Header("If-Match") ifMatch: String,
    ): Response<Unit>
}
