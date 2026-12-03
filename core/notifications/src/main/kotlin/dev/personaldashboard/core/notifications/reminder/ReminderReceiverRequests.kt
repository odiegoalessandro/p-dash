package dev.personaldashboard.core.notifications.reminder

import android.content.Intent

/** The payload carried by a fired reminder alarm. */
internal data class ReminderRequest(
    val accountId: String,
    val eventId: String,
    val offsetMinutes: Int,
)

/** Extracts and validates the reminder payload from an Intent. */
internal object ReminderReceiverRequests {
    fun parse(intent: Intent): ReminderRequest? {
        val accountId = intent.getStringExtra(ReminderIntents.EXTRA_ACCOUNT_ID)
        val eventId = intent.getStringExtra(ReminderIntents.EXTRA_EVENT_ID)
        val offsetMinutes = intent.getIntExtra(ReminderIntents.EXTRA_OFFSET_MINUTES, ReminderIntents.NO_OFFSET)
        if (accountId == null || eventId == null || offsetMinutes == ReminderIntents.NO_OFFSET) {
            return null
        }
        return ReminderRequest(accountId, eventId, offsetMinutes)
    }
}
