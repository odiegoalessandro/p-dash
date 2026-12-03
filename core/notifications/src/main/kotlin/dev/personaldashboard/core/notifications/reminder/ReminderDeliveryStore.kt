package dev.personaldashboard.core.notifications.reminder

/**
 * Records reminders already shown to the user. Persisting the key and checking
 * it before notifying keeps a restarted process from firing the same reminder
 * twice, even when an alarm is redelivered.
 */
interface ReminderDeliveryStore {
    suspend fun wasDelivered(key: String): Boolean

    suspend fun markDelivered(key: String)
}
