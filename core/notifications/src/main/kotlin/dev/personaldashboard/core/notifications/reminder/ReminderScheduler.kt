package dev.personaldashboard.core.notifications.reminder

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.personaldashboard.core.database.dao.CalendarEventDao
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reconciles the alarms for one account against Room. Every run is idempotent:
 * the Intent data URI determines the PendingIntent identity, so setting the
 * same reminder twice replaces the alarm rather than duplicating it. Triggers
 * that already passed are skipped, and exact alarms fall back to an inexact
 * window whenever the platform withholds the permission.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calendarEventDao: CalendarEventDao,
    private val alarmScheduler: ReminderAlarmScheduler,
) {
    suspend fun reschedule(accountId: String, now: Instant) {
        val until = now.plus(REMINDER_WINDOW_DAYS, ChronoUnit.DAYS)
        calendarEventDao.upcomingReminders(accountId, now, until).forEach { event ->
            val offsetMinutes = event.reminderMinutes ?: return@forEach
            if (offsetMinutes < 0) return@forEach
            val triggerAt = event.startAt.minusSeconds(offsetMinutes * SECONDS_PER_MINUTE)
            if (!triggerAt.isAfter(now)) return@forEach
            schedule(accountId, event.id, offsetMinutes, triggerAt)
        }
    }

    private fun schedule(accountId: String, eventId: String, offsetMinutes: Int, triggerAt: Instant) {
        val operation = ReminderIntents.pendingIntent(context, accountId, eventId, offsetMinutes)
        val triggerAtMillis = triggerAt.toEpochMilli()
        if (alarmScheduler.canScheduleExactAlarms()) {
            try {
                alarmScheduler.scheduleExact(triggerAtMillis, operation)
            } catch (security: SecurityException) {
                // The permission can be revoked between the check and the call.
                Log.w(TAG, "Exact alarm denied; falling back to an inexact window", security)
                alarmScheduler.scheduleInexact(triggerAtMillis, operation)
            }
        } else {
            alarmScheduler.scheduleInexact(triggerAtMillis, operation)
        }
    }

    private companion object {
        const val REMINDER_WINDOW_DAYS = 30L
        const val SECONDS_PER_MINUTE = 60L
        const val TAG = "ReminderScheduler"
    }
}
