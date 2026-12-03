package dev.personaldashboard.core.calendar

/**
 * Fixed parameters for the Google Calendar v3 calls we use. The read window and
 * refresh cadence come from the approved spec; every write is sent with
 * `sendUpdates=none` so the dashboard never emails attendees.
 */
internal object CalendarEndpoints {
    const val BASE_URL = "https://www.googleapis.com/calendar/v3/"

    const val CALENDAR_LIST_PATH = "users/me/calendarList"
    const val EVENTS_PATH = "calendars/{calendarId}/events"
    const val EVENT_PATH = "calendars/{calendarId}/events/{eventId}"

    const val CALENDAR_ID_PARAM = "calendarId"
    const val EVENT_ID_PARAM = "eventId"

    const val CALENDAR_LIST_PAGE_SIZE = 250
    const val EVENTS_PAGE_SIZE = 250
    const val MAX_CALENDAR_PAGES = 5
    const val MAX_EVENT_PAGES = 10

    const val MIN_ACCESS_ROLE = "reader"
    const val ORDER_BY_START = "startTime"
    const val SEND_UPDATES = "none"

    const val WINDOW_DAYS_PAST = 7L
    const val WINDOW_DAYS_FUTURE = 30L
    const val REFRESH_INTERVAL_MINUTES = 15L

    /** How far around a created event's bounds a reconciliation query looks. */
    const val CANDIDATE_LOOKBACK_MINUTES = 10L

    const val STATUS_CANCELLED = "cancelled"
    const val REMINDER_METHOD_POPUP = "popup"

    const val IF_MATCH_HEADER = "If-Match"
    const val RETRY_AFTER_HEADER = "Retry-After"
    const val MILLIS_PER_SECOND = 1_000L

    const val DEFAULT_TIME_ZONE = "UTC"

    const val BASE32HEX_MIN_LENGTH = 5
    const val BASE32HEX_MAX_LENGTH = 1024

    const val STATUS_UNAUTHORIZED = 401
    const val STATUS_FORBIDDEN = 403
    const val STATUS_NOT_FOUND = 404
    const val STATUS_CONFLICT = 409
    const val STATUS_GONE = 410
    const val STATUS_PRECONDITION_FAILED = 412
    const val STATUS_UNPROCESSABLE_ENTITY = 422
    const val STATUS_TOO_MANY_REQUESTS = 429
    const val STATUS_SERVER_ERROR_MIN = 500
    const val STATUS_SERVER_ERROR_MAX = 599

    const val REASON_QUOTA_EXCEEDED = "quotaExceeded"
    const val REASON_RATE_LIMIT_EXCEEDED = "rateLimitExceeded"
    const val REASON_USER_RATE_LIMIT_EXCEEDED = "userRateLimitExceeded"

    /** Wide bounds used only for local lookups; never sent to the API. */
    const val LOCAL_RANGE_START = "1970-01-01T00:00:00Z"
    const val LOCAL_RANGE_END = "2100-01-01T00:00:00Z"

    const val QUERY_SINGLE_EVENTS = "singleEvents"
    const val QUERY_ORDER_BY = "orderBy"
    const val QUERY_SHOW_DELETED = "showDeleted"
    const val QUERY_MAX_RESULTS = "maxResults"
    const val QUERY_PAGE_TOKEN = "pageToken"

    /** Query parameters shared by every `events.list` paging call. */
    fun eventListQuery(showDeleted: Boolean, pageToken: String?): Map<String, String> = buildMap {
        put(QUERY_SINGLE_EVENTS, "true")
        put(QUERY_ORDER_BY, ORDER_BY_START)
        put(QUERY_SHOW_DELETED, showDeleted.toString())
        put(QUERY_MAX_RESULTS, EVENTS_PAGE_SIZE.toString())
        pageToken?.let { put(QUERY_PAGE_TOKEN, it) }
    }
}
