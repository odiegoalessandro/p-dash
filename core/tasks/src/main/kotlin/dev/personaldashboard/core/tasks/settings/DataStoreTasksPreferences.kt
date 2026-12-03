package dev.personaldashboard.core.tasks.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private const val DEFAULT_LIST_KEY_PREFIX = "default_task_list_"

/** DataStore-backed [TasksPreferences]; keys are namespaced by account subject. */
internal class DataStoreTasksPreferences @Inject constructor(
    @TasksDataStore private val dataStore: DataStore<Preferences>,
) : TasksPreferences {
    override fun defaultListId(accountId: String): Flow<String?> =
        dataStore.data.map { preferences ->
            preferences[key(accountId)]?.takeIf { it.isNotBlank() }
        }

    override suspend fun currentDefaultListId(accountId: String): String? =
        defaultListId(accountId).first()

    override suspend fun setDefaultListId(accountId: String, taskListId: String?) {
        dataStore.edit { preferences ->
            val key = key(accountId)
            if (taskListId.isNullOrBlank()) {
                preferences.remove(key)
            } else {
                preferences[key] = taskListId
            }
        }
    }

    private fun key(accountId: String) = stringPreferencesKey(DEFAULT_LIST_KEY_PREFIX + accountId)
}
