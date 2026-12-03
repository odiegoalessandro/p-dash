package dev.personaldashboard.core.notifications.datastore

import javax.inject.Qualifier

/**
 * Marks the dedicated notifications preferences file. Keeping it qualified and
 * separate from the UI and weather stores guarantees notification bookkeeping
 * never collides with another module's DataStore.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NotificationDataStore
