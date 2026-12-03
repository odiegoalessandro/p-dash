package dev.personaldashboard.core.calendar.api

import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.CalendarFailure
import dev.personaldashboard.core.calendar.CalendarListResult
import dev.personaldashboard.core.calendar.CalendarSummary
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import javax.inject.Inject

/** Result of paging through one calendar's events for the dashboard window. */
internal data class CalendarEventsRead(
    val items: List<RemoteCalendarEvent>,
    val complete: Boolean,
    val failure: CalendarFailure? = null,
)

/** Result of paging through `calendarList.list`. */
internal data class CalendarEntriesRead(
    val entries: List<CalendarListEntryDto>,
    val failure: CalendarFailure? = null,
)

/**
 * Read-only Google Calendar access with paging and error classification. Writers
 * live in [dev.personaldashboard.core.calendar.sync.CalendarSyncRemoteAdapter];
 * this class only feeds the local cache.
 */
internal class CalendarRemoteReader @Inject constructor(
    private val api: CalendarApi,
    private val errorMapper: CalendarErrorMapper,
) {
    suspend fun listCalendars(accountId: String): CalendarListResult {
        val read = readCalendarEntries()
        val calendars = read.entries.mapNotNull { it.toSelectedCalendar(accountId) }.map {
            CalendarSummary(calendarId = it.calendarId, summary = it.summary)
        }
        return CalendarListResult(calendars = calendars, failure = read.failure)
    }

    /** Calendar id to IANA zone, used when an event omits `start.timeZone`. */
    suspend fun timeZoneMap(): Map<String, String> =
        readCalendarEntries().entries
            .mapNotNull { entry ->
                val id = entry.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val zone = entry.timeZone?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                id to zone
            }
            .toMap()

    suspend fun readEvents(
        accountId: String,
        calendarId: String,
        from: Instant,
        until: Instant,
        fallbackTimeZone: String?,
    ): CalendarEventsRead = run {
        val items = mutableListOf<RemoteCalendarEvent>()
        var pageToken: String? = null
        var pages = 0
        do {
            val body = when (
                val outcome = call {
                    api.listEvents(
                        calendarId = calendarId,
                        timeMin = from.toString(),
                        timeMax = until.toString(),
                        options = CalendarEndpoints.eventListQuery(showDeleted = true, pageToken = pageToken),
                    )
                }
            ) {
                is CallOutcome.Failed -> return@run CalendarEventsRead(
                    items,
                    complete = false,
                    failure = outcome.failure,
                )
                is CallOutcome.Ok -> outcome.body
            }
                ?: return@run CalendarEventsRead(
                    items,
                    complete = false,
                    failure = CalendarFailure.MalformedResponse(),
                )

            body.items.forEach { dto ->
                dto.toRemoteCalendarEvent(accountId, calendarId, fallbackTimeZone)?.let(items::add)
            }
            pageToken = body.nextPageToken?.takeIf { it.isNotBlank() }
            pages++
        } while (pageToken != null && pages < CalendarEndpoints.MAX_EVENT_PAGES)

        CalendarEventsRead(items = items, complete = pageToken == null)
    }

    private suspend fun readCalendarEntries(): CalendarEntriesRead = run {
        val entries = mutableListOf<CalendarListEntryDto>()
        var pageToken: String? = null
        var pages = 0
        do {
            val body = when (
                val outcome = call {
                    api.calendarList(
                        maxResults = CalendarEndpoints.CALENDAR_LIST_PAGE_SIZE,
                        minAccessRole = CalendarEndpoints.MIN_ACCESS_ROLE,
                        pageToken = pageToken,
                    )
                }
            ) {
                is CallOutcome.Failed -> return@run CalendarEntriesRead(
                    entries,
                    failure = outcome.failure,
                )
                is CallOutcome.Ok -> outcome.body
            }
                ?: return@run CalendarEntriesRead(
                    entries,
                    failure = CalendarFailure.MalformedResponse(),
                )

            entries.addAll(body.items)
            pageToken = body.nextPageToken?.takeIf { it.isNotBlank() }
            pages++
        } while (pageToken != null && pages < CalendarEndpoints.MAX_CALENDAR_PAGES)

        CalendarEntriesRead(entries)
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): CallOutcome<T> = try {
        val response = block()
        if (response.isSuccessful) {
            CallOutcome.Ok(response.body())
        } else {
            CallOutcome.Failed(errorMapper.map(HttpException(response)))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        CallOutcome.Failed(errorMapper.map(e))
    } catch (e: SerializationException) {
        CallOutcome.Failed(errorMapper.map(e))
    }

    private sealed interface CallOutcome<out T> {
        data class Ok<T>(val body: T?) : CallOutcome<T>
        data class Failed(val failure: CalendarFailure) : CallOutcome<Nothing>
    }
}
