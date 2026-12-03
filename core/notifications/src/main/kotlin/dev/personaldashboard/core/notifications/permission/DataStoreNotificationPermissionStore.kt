package dev.personaldashboard.core.notifications.permission

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import dev.personaldashboard.core.notifications.datastore.NotificationDataStore
import dev.personaldashboard.core.notifications.datastore.NotificationPreferenceKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** DataStore-backed "permanently denied" flag in the notifications file. */
internal class DataStoreNotificationPermissionStore @Inject constructor(
    @NotificationDataStore private val dataStore: DataStore<Preferences>,
) : NotificationPermissionStore {
    override val permanentlyDenied: Flow<Boolean> =
        dataStore.data.map { preferences -> preferences[NotificationPreferenceKeys.PERMANENTLY_DENIED] ?: false }

    override suspend fun isPermanentlyDenied(): Boolean = permanentlyDenied.first()

    override suspend fun setPermanentlyDenied(value: Boolean) {
        dataStore.edit { preferences ->
            preferences[NotificationPreferenceKeys.PERMANENTLY_DENIED] = value
        }
    }
}
