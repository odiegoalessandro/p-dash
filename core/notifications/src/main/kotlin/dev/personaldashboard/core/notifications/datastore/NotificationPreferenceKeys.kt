package dev.personaldashboard.core.notifications.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/** Keys stored in the dedicated notifications preferences file. */
internal object NotificationPreferenceKeys {
    val PERMANENTLY_DENIED = booleanPreferencesKey("notification_permission_permanently_denied")
    val DELIVERED_REMINDERS = stringSetPreferencesKey("delivered_reminder_keys")
}
