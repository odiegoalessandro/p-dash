package dev.personaldashboard.core.tasks.settings

import kotlinx.coroutines.flow.Flow

/**
 * Small local settings surface for Google Tasks. The default list is stored per
 * account, mirroring every other account-scoped value in the app.
 */
interface TasksPreferences {
    fun defaultListId(accountId: String): Flow<String?>

    suspend fun currentDefaultListId(accountId: String): String?

    suspend fun setDefaultListId(accountId: String, taskListId: String?)
}
