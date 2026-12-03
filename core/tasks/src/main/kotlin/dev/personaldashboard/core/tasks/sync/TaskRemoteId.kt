package dev.personaldashboard.core.tasks.sync

/**
 * Google Tasks addresses a task by both its list ID and its task ID, while the
 * synchronization engine carries a single opaque remote ID. The adapter therefore
 * stores `"<taskListId>|<taskId>"` and decodes it before every call. Google list
 * IDs never contain a pipe, so splitting on the first occurrence is unambiguous.
 *
 * The encoded value is only ever produced and consumed inside this module; it is
 * never shown to the user and never sent to the API as-is.
 */
internal object TaskRemoteId {
    private const val SEPARATOR = '|'

    fun encode(taskListId: String, taskId: String): String = "$taskListId$SEPARATOR$taskId"

    fun decode(remoteId: String): Pair<String, String>? {
        val index = remoteId.indexOf(SEPARATOR)
        if (index <= 0 || index == remoteId.lastIndex) return null
        return remoteId.substring(0, index) to remoteId.substring(index + 1)
    }
}
