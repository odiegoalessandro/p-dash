package dev.personaldashboard.core.notifications.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.database.dao.CalendarEventDao
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.notifications.R
import dev.personaldashboard.core.notifications.channel.NotificationChannels
import dev.personaldashboard.core.notifications.permission.NotificationGate
import dev.personaldashboard.core.notifications.permission.PermissionedNotificationPoster
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Delivers one fired reminder. Room is re-read so a deleted or tombstoned event
 * never notifies, and a changed offset means the alarm is stale. The delivered
 * key is persisted before returning so a process restart cannot replay it.
 */
@Singleton
class ReminderDelivery @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calendarEventDao: CalendarEventDao,
    private val deliveryStore: ReminderDeliveryStore,
    private val gate: NotificationGate,
) {
    suspend fun deliver(accountId: String, eventId: String, offsetMinutes: Int) {
        val key = ReminderIntents.deliveryKey(accountId, eventId, offsetMinutes)
        if (!deliveryStore.wasDelivered(key)) {
            val event = calendarEventDao.getById(accountId, eventId)
                ?.takeIf { isCurrent(it, offsetMinutes) }
            if (event != null && gate.canPostNotifications() && post(event, key)) {
                deliveryStore.markDelivered(key)
            }
        }
    }

    private fun isCurrent(event: CalendarEventEntity, offsetMinutes: Int): Boolean =
        !event.isDeleted && event.reminderMinutes == offsetMinutes

    private fun post(event: CalendarEventEntity, key: String): Boolean {
        val title = event.summary.ifBlank { context.getString(R.string.reminder_notification_default_title) }
        val text = context.getString(R.string.reminder_notification_text, formatStart(event.startAt))
        val notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        return PermissionedNotificationPoster.post(context, key, key.hashCode(), notification)
    }

    private fun contentIntent(): PendingIntent {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun formatStart(startAt: Instant): String =
        START_TIME_FORMATTER.format(startAt.atZone(ZoneId.systemDefault()))

    private companion object {
        const val CONTENT_REQUEST_CODE = 1
        val START_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    }
}
