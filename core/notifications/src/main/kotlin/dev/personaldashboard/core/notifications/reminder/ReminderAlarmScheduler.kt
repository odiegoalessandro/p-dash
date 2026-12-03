package dev.personaldashboard.core.notifications.reminder

import android.app.PendingIntent

/** Thin seam over [android.app.AlarmManager] so scheduling policy stays testable. */
interface ReminderAlarmScheduler {
    fun canScheduleExactAlarms(): Boolean

    fun scheduleExact(triggerAtMillis: Long, operation: PendingIntent)

    fun scheduleInexact(triggerAtMillis: Long, operation: PendingIntent)
}
