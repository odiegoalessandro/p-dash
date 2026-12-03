package dev.personaldashboard.core.notifications.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.notifications.ACCOUNT_ID
import dev.personaldashboard.core.notifications.EVENT_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SystemReminderAlarmSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val alarmManager: AlarmManager = requireNotNull(
        context.getSystemService(AlarmManager::class.java),
    )

    @Test
    fun exactAlarmIsRequestedWhenThePermissionIsHeld() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val scheduler = SystemReminderAlarmScheduler(context)

        assertTrue(scheduler.canScheduleExactAlarms())
        scheduler.scheduleExact(TRIGGER_AT, operation())

        val scheduled = shadowOf(alarmManager).scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, scheduled.type)
        assertEquals(TRIGGER_AT, scheduled.triggerAtMs)
        assertTrue(scheduled.isAllowWhileIdle)
    }

    @Test
    fun exactAlarmsAreReportedUnavailableWhenThePlatformDeniesThem() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        assertFalse(SystemReminderAlarmScheduler(context).canScheduleExactAlarms())
    }

    @Test
    fun inexactAlarmUsesTheTenMinuteWindow() {
        val scheduler = SystemReminderAlarmScheduler(context)

        scheduler.scheduleInexact(TRIGGER_AT, operation())

        val scheduled = shadowOf(alarmManager).scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, scheduled.type)
        assertEquals(INEXACT_WINDOW_MILLIS, scheduled.windowLengthMs)
    }

    private fun operation(): PendingIntent =
        ReminderIntents.pendingIntent(context, ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

    private companion object {
        const val TRIGGER_AT = 1_800_000_000_000L
        const val INEXACT_WINDOW_MILLIS = 10L * 60L * 1_000L
        const val REMINDER_MINUTES = 10
    }
}
