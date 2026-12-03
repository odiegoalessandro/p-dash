package dev.personaldashboard.core.notifications.weather

import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import dev.personaldashboard.core.model.WeatherAlertType
import dev.personaldashboard.core.notifications.R
import dev.personaldashboard.core.notifications.channel.NotificationChannels
import dev.personaldashboard.core.notifications.permission.NotificationGate
import dev.personaldashboard.core.notifications.permission.PermissionedNotificationPoster
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts alerts recorded by the weather evaluator. The persisted `dedupKey` is
 * the firing gate: `unnotified()` only returns rows that never reached a
 * channel, and every handled row is marked afterwards. Forecasts older than the
 * approved 90-minute limit are consumed without notifying, so granting the
 * permission later never replays a stale alert. Posting keeps a stable
 * `(tag, id)` and `setOnlyAlertOnce(true)`; `cancelAll()` is never used because
 * it would also clear pending reminders.
 */
@Singleton
class WeatherAlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val weatherAlertDao: WeatherAlertDao,
    private val clock: Clock,
    private val gate: NotificationGate,
) {
    suspend fun notifyPending() {
        val now = clock.instant()
        weatherAlertDao.unnotified().forEach { event ->
            val notificationId = event.notificationId ?: event.dedupKey.hashCode()
            if (isStale(event.forecastFetchedAt, now)) {
                weatherAlertDao.markNotified(event.dedupKey, now, notificationId)
                return@forEach
            }
            if (!gate.canPostNotifications()) return@forEach
            if (post(event, notificationId)) {
                weatherAlertDao.markNotified(event.dedupKey, now, notificationId)
            }
        }
    }

    private fun isStale(fetchedAt: Instant, now: Instant): Boolean =
        Duration.between(fetchedAt, now).toMinutes() > MAX_FORECAST_AGE_MINUTES

    private fun post(event: WeatherAlertEventEntity, notificationId: Int): Boolean {
        val label = context.getString(labelFor(event.alertType))
        val body = context.getString(
            R.string.weather_alert_body,
            label,
            event.eventBucket,
            context.getString(R.string.weather_alert_disclaimer),
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.WEATHER_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.weather_alert_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        return PermissionedNotificationPoster.post(context, event.dedupKey, notificationId, notification)
    }

    private fun labelFor(type: WeatherAlertType): Int = when (type) {
        WeatherAlertType.RAIN -> R.string.weather_alert_type_rain
        WeatherAlertType.THUNDERSTORM -> R.string.weather_alert_type_thunderstorm
        WeatherAlertType.TEMP_LOW -> R.string.weather_alert_type_temp_low
        WeatherAlertType.TEMP_HIGH -> R.string.weather_alert_type_temp_high
    }

    private companion object {
        const val MAX_FORECAST_AGE_MINUTES = 90L
    }
}
