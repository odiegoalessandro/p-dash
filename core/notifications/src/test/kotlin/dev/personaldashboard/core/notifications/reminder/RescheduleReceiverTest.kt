package dev.personaldashboard.core.notifications.reminder

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.notifications.ACCOUNT_ID
import dev.personaldashboard.core.notifications.EVENT_ID
import dev.personaldashboard.core.notifications.FakeAccountIdsProvider
import dev.personaldashboard.core.notifications.FakeCalendarEventDao
import dev.personaldashboard.core.notifications.FakeReminderAlarmScheduler
import dev.personaldashboard.core.notifications.calendarEvent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RescheduleReceiverTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val now: Instant = Instant.parse("2026-01-02T10:00:00Z")
    private val startAt: Instant = now.plus(HOURS_AHEAD, ChronoUnit.HOURS)

    @Test
    fun allKnownAccountsAreRescheduled() = runTest {
        val dao = FakeCalendarEventDao(
            listOf(
                calendarEvent(EVENT_ID, startAt),
                calendarEvent(OTHER_EVENT_ID, startAt, accountId = OTHER_ACCOUNT_ID),
            ),
        )
        val alarms = FakeReminderAlarmScheduler()
        val rescheduler = ReminderRescheduler(
            FakeAccountIdsProvider(listOf(ACCOUNT_ID, OTHER_ACCOUNT_ID)),
            ReminderScheduler(context, dao, alarms),
            Clock.fixed(now, ZoneOffset.UTC),
        )

        rescheduler.rescheduleAll()

        assertEquals(listOf(ACCOUNT_ID, OTHER_ACCOUNT_ID), dao.requestedAccounts)
        assertEquals(2, alarms.exactTriggers.size)
    }

    @Test
    fun bootAndClockChangesAreReconciled() {
        assertTrue(RescheduleActions.includes(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(RescheduleActions.includes(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(RescheduleActions.includes(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(RescheduleActions.includes(Intent.ACTION_TIME_CHANGED))
        assertFalse(RescheduleActions.includes(Intent.ACTION_SCREEN_ON))
        assertFalse(RescheduleActions.includes(null))
    }

    @Test
    fun validReminderIntentIsParsed() {
        val intent = ReminderIntents.createIntent(context, ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        val request = ReminderReceiverRequests.parse(intent)

        assertEquals(ReminderRequest(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES), request)
    }

    @Test
    fun malformedReminderIntentIsRejected() {
        assertNull(ReminderReceiverRequests.parse(Intent(ReminderIntents.ACTION_REMINDER)))

        val missingOffset = ReminderIntents
            .createIntent(context, ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)
            .apply { removeExtra(ReminderIntents.EXTRA_OFFSET_MINUTES) }
        assertNull(ReminderReceiverRequests.parse(missingOffset))
    }

    private companion object {
        const val REMINDER_MINUTES = 10
        const val HOURS_AHEAD = 2L
        const val OTHER_EVENT_ID = "event-2"
        const val OTHER_ACCOUNT_ID = "account-2"
    }
}
