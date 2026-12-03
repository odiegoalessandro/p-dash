package dev.personaldashboard.core.notifications.reminder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.notifications.ACCOUNT_ID
import dev.personaldashboard.core.notifications.EVENT_ID
import dev.personaldashboard.core.notifications.FakeCalendarEventDao
import dev.personaldashboard.core.notifications.FakeReminderAlarmScheduler
import dev.personaldashboard.core.notifications.calendarEvent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val now: Instant = Instant.parse("2026-01-02T10:00:00Z")
    private val startAt: Instant = now.plus(HOURS_AHEAD, ChronoUnit.HOURS)

    @Test
    fun exactAlarmIsScheduledWhenThePlatformAllowsIt() = runTest {
        val alarms = scheduleOne()

        assertEquals(listOf(triggerAt(startAt)), alarms.exactTriggers)
        assertTrue(alarms.inexactTriggers.isEmpty())
    }

    @Test
    fun inexactAlarmIsUsedWhenExactAlarmsAreNotAllowed() = runTest {
        val alarms = scheduleOne(exactAllowed = false)

        assertEquals(listOf(triggerAt(startAt)), alarms.inexactTriggers)
        assertTrue(alarms.exactTriggers.isEmpty())
    }

    @Test
    fun securityExceptionFallsBackToAnInexactAlarm() = runTest {
        val alarms = scheduleOne(exactAllowed = true, exactFailure = SecurityException("denied"))

        assertTrue(alarms.exactTriggers.isEmpty())
        assertEquals(listOf(triggerAt(startAt)), alarms.inexactTriggers)
    }

    @Test
    fun pastTriggersAreSkipped() = runTest {
        val soon = calendarEvent(EVENT_ID, now.plus(PAST_MARGIN_MINUTES, ChronoUnit.MINUTES))
        val alarms = FakeReminderAlarmScheduler()

        ReminderScheduler(context, FakeCalendarEventDao(listOf(soon)), alarms)
            .reschedule(ACCOUNT_ID, now)

        assertTrue(alarms.exactTriggers.isEmpty())
        assertTrue(alarms.inexactTriggers.isEmpty())
    }

    @Test
    fun negativeOffsetsAreSkipped() = runTest {
        val negative = calendarEvent(EVENT_ID, startAt, reminderMinutes = -NEGATIVE_OFFSET_MINUTES)
        val alarms = FakeReminderAlarmScheduler()

        ReminderScheduler(context, FakeCalendarEventDao(listOf(negative)), alarms)
            .reschedule(ACCOUNT_ID, now)

        assertTrue(alarms.exactTriggers.isEmpty())
        assertTrue(alarms.inexactTriggers.isEmpty())
    }

    @Test
    fun onlyTheRequestedAccountIsQueried() = runTest {
        val mine = calendarEvent(EVENT_ID, startAt)
        val other = calendarEvent(OTHER_EVENT_ID, startAt, accountId = OTHER_ACCOUNT_ID)
        val dao = FakeCalendarEventDao(listOf(mine, other))
        val alarms = FakeReminderAlarmScheduler()

        ReminderScheduler(context, dao, alarms).reschedule(ACCOUNT_ID, now)

        assertEquals(listOf(ACCOUNT_ID), dao.requestedAccounts)
        assertEquals(1, alarms.exactTriggers.size)
    }

    @Test
    fun pendingIntentIdentityIsStableForTheSameReminder() {
        val first = ReminderIntents.pendingIntent(context, ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)
        val second = ReminderIntents.pendingIntent(context, ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)
        val other = ReminderIntents.pendingIntent(context, ACCOUNT_ID, OTHER_EVENT_ID, REMINDER_MINUTES)

        assertEquals(first, second)
        assertTrue(first != other)
        assertEquals(REMINDER_URI, shadowOf(first).savedIntent.data.toString())
        assertTrue(shadowOf(first).isImmutable)
    }

    private suspend fun scheduleOne(
        exactAllowed: Boolean = true,
        exactFailure: SecurityException? = null,
    ): FakeReminderAlarmScheduler {
        val alarms = FakeReminderAlarmScheduler(exactAllowed, exactFailure)
        val event = calendarEvent(EVENT_ID, startAt, reminderMinutes = REMINDER_MINUTES)
        ReminderScheduler(context, FakeCalendarEventDao(listOf(event)), alarms)
            .reschedule(ACCOUNT_ID, now)
        return alarms
    }

    private fun triggerAt(eventStart: Instant): Long =
        eventStart.minusSeconds(REMINDER_MINUTES * SECONDS_PER_MINUTE).toEpochMilli()

    private companion object {
        const val REMINDER_MINUTES = 10
        const val NEGATIVE_OFFSET_MINUTES = 5
        const val HOURS_AHEAD = 2L
        const val PAST_MARGIN_MINUTES = 5L
        const val SECONDS_PER_MINUTE = 60L
        const val OTHER_EVENT_ID = "event-2"
        const val OTHER_ACCOUNT_ID = "account-2"
        const val REMINDER_URI = "pdash://reminder/account-1/event-1/10"
    }
}
