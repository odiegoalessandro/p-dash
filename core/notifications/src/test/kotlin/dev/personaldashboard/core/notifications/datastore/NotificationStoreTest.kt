package dev.personaldashboard.core.notifications.datastore

import dev.personaldashboard.core.notifications.InMemoryPreferencesDataStore
import dev.personaldashboard.core.notifications.permission.DataStoreNotificationPermissionStore
import dev.personaldashboard.core.notifications.reminder.DataStoreReminderDeliveryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationStoreTest {
    private val dataStore = InMemoryPreferencesDataStore()

    @Test
    fun permanentlyDeniedFlagIsPersistedAndObserved() = runTest {
        val store = DataStoreNotificationPermissionStore(dataStore)

        assertFalse(store.isPermanentlyDenied())

        store.setPermanentlyDenied(true)

        assertTrue(store.isPermanentlyDenied())
        assertTrue(store.permanentlyDenied.first())
    }

    @Test
    fun deliveredKeysArePersistedOnce() = runTest {
        val store = DataStoreReminderDeliveryStore(dataStore)

        assertFalse(store.wasDelivered("key"))
        store.markDelivered("key")

        assertTrue(store.wasDelivered("key"))
        assertFalse(store.wasDelivered("other"))
    }

    @Test
    fun notificationStoresShareTheDedicatedFileWithoutClashing() = runTest {
        val permission = DataStoreNotificationPermissionStore(dataStore)
        val delivery = DataStoreReminderDeliveryStore(dataStore)

        permission.setPermanentlyDenied(true)
        delivery.markDelivered("reminder-key")

        assertTrue(permission.isPermanentlyDenied())
        assertTrue(delivery.wasDelivered("reminder-key"))
    }
}
