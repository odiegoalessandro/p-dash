package dev.personaldashboard.core.notifications.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

/**
 * [AlarmManager] implementation. Exact alarms are only advertised when the
 * platform allows them; on API 31+ that depends on the user-grantable
 * `SCHEDULE_EXACT_ALARM` permission. Inexact alarms use a bounded window, so a
 * denied permission degrades precision instead of dropping the reminder.
 */
internal class SystemReminderAlarmScheduler(context: Context) : ReminderAlarmScheduler {
    private val alarmManager: AlarmManager = requireNotNull(
        context.getSystemService(AlarmManager::class.java),
    ) { "AlarmManager is unavailable" }

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun scheduleExact(triggerAtMillis: Long, operation: PendingIntent) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
    }

    override fun scheduleInexact(triggerAtMillis: Long, operation: PendingIntent) {
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, INEXACT_WINDOW_MILLIS, operation)
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
        const val INEXACT_WINDOW_MILLIS = 10L * 60L * MILLIS_PER_SECOND
    }
}
