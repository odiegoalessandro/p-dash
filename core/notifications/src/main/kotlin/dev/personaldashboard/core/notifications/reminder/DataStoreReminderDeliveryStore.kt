package dev.personaldashboard.core.notifications.reminder

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import dev.personaldashboard.core.notifications.datastore.NotificationDataStore
import dev.personaldashboard.core.notifications.datastore.NotificationPreferenceKeys
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Persists delivered reminder keys in the dedicated notifications file. */
internal class DataStoreReminderDeliveryStore @Inject constructor(
    @NotificationDataStore private val dataStore: DataStore<Preferences>,
) : ReminderDeliveryStore {
    override suspend fun wasDelivered(key: String): Boolean =
        dataStore.data.first()[NotificationPreferenceKeys.DELIVERED_REMINDERS]?.contains(key) == true

    override suspend fun markDelivered(key: String) {
        dataStore.edit { preferences ->
            val delivered = preferences[NotificationPreferenceKeys.DELIVERED_REMINDERS] ?: emptySet()
            preferences[NotificationPreferenceKeys.DELIVERED_REMINDERS] = delivered + key
        }
    }
}
