package dev.personaldashboard.core.tasks

/**
 * Fixed parameters for the Google Tasks v1 calls we use. Tasks IDs are
 * server-assigned, so creates are never retried blindly; see
 * [dev.personaldashboard.core.tasks.sync.GoogleTasksRemotePort].
 */
internal object TasksEndpoints {
    const val BASE_URL = "https://tasks.googleapis.com/tasks/v1/"

    const val TASK_LISTS_PATH = "users/@me/lists"
    const val TASK_LIST_PATH = "users/@me/lists/{taskListId}"
    const val TASKS_PATH = "lists/{taskListId}/tasks"
    const val TASK_PATH = "lists/{taskListId}/tasks/{taskId}"

    const val TASK_LIST_ID_PARAM = "taskListId"
    const val TASK_ID_PARAM = "taskId"

    const val QUERY_MAX_RESULTS = "maxResults"
    const val QUERY_PAGE_TOKEN = "pageToken"
    const val QUERY_SHOW_COMPLETED = "showCompleted"
    const val QUERY_SHOW_HIDDEN = "showHidden"
    const val QUERY_SHOW_DELETED = "showDeleted"
    const val QUERY_UPDATED_MIN = "updatedMin"

    const val LISTS_PAGE_SIZE = 1000
    const val TASKS_PAGE_SIZE = 100
    const val MAX_LIST_PAGES = 5
    const val MAX_TASK_PAGES = 20

    const val STATUS_COMPLETED = "completed"
    const val STATUS_NEEDS_ACTION = "needsAction"

    /** Google Tasks stores `due` at midnight UTC on the requested date. */
    const val DUE_TIME_SUFFIX = "T00:00:00.000Z"

    /** Clock-skew allowance around the local create attempt for reconciliation. */
    const val CANDIDATE_LOOKBACK_HOURS = 1L
    const val CANDIDATE_MAX_PAGES = 5

    const val RETRY_AFTER_HEADER = "Retry-After"
    const val MILLIS_PER_SECOND = 1_000L

    const val STATUS_UNAUTHORIZED = 401
    const val STATUS_FORBIDDEN = 403
    const val STATUS_NOT_FOUND = 404
    const val STATUS_TOO_MANY_REQUESTS = 429
    const val STATUS_SERVER_ERROR_MIN = 500
    const val STATUS_SERVER_ERROR_MAX = 599

    const val REASON_QUOTA_EXCEEDED = "quotaExceeded"
    const val REASON_RATE_LIMIT_EXCEEDED = "rateLimitExceeded"
    const val REASON_USER_RATE_LIMIT_EXCEEDED = "userRateLimitExceeded"

    const val ISO_DATE_LENGTH = 10
}
