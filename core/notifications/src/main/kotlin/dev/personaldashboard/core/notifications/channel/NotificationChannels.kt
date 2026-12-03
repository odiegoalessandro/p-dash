package dev.personaldashboard.core.notifications.channel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dev.personaldashboard.core.notifications.R

/**
 * Creates the two independent channels. Creation is idempotent: the system
 * updates an existing channel in place, so this is safe to call on every start.
 * Weather alerts are DEFAULT (no heads-up) because they are model-derived and
 * best-effort; reminders are HIGH so a due time is noticeable.
 */
class NotificationChannels(private val context: Context) {
    fun createAll() {
        val manager: NotificationManager = requireNotNull(
            context.getSystemService(NotificationManager::class.java),
        ) { "NotificationManager is unavailable" }
        manager.createNotificationChannel(weatherChannel())
        manager.createNotificationChannel(remindersChannel())
    }

    private fun weatherChannel(): NotificationChannel =
        NotificationChannel(
            WEATHER_ALERTS_CHANNEL_ID,
            context.getString(R.string.notification_channel_weather_alerts_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_weather_alerts_description)
        }

    private fun remindersChannel(): NotificationChannel =
        NotificationChannel(
            REMINDERS_CHANNEL_ID,
            context.getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_description)
        }

    companion object {
        const val WEATHER_ALERTS_CHANNEL_ID = "weather_alerts"
        const val REMINDERS_CHANNEL_ID = "reminders"
    }
}
