package dev.personaldashboard.core.notifications.reminder

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.notifications.ACCOUNT_ID
import dev.personaldashboard.core.notifications.EVENT_ID
import dev.personaldashboard.core.notifications.FakeCalendarEventDao
import dev.personaldashboard.core.notifications.FakeReminderDeliveryStore
import dev.personaldashboard.core.notifications.R
import dev.personaldashboard.core.notifications.calendarEvent
import dev.personaldashboard.core.notifications.permission.NotificationGate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderDeliveryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager: NotificationManager = requireNotNull(
        context.getSystemService(NotificationManager::class.java),
    )
    private val store = FakeReminderDeliveryStore()
    private val startAt: Instant = Instant.parse("2026-01-02T12:00:00Z")

    @Before
    fun grantNotifications() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun firstDeliveryPostsAndLaterDeliveriesAreSuppressed() = runTest {
        val delivery = delivery(calendarEvent(EVENT_ID, startAt))

        delivery.deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)
        delivery.deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        assertEquals(1, shadowOf(notificationManager).size())
        assertTrue(store.wasDelivered(deliveryKey()))
    }

    @Test
    fun missingEventIsIgnored() = runTest {
        delivery(null).deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        assertEquals(0, shadowOf(notificationManager).size())
        assertFalse(store.wasDelivered(deliveryKey()))
    }

    @Test
    fun deletedTombstoneIsIgnored() = runTest {
        delivery(calendarEvent(EVENT_ID, startAt, isDeleted = true))
            .deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        assertEquals(0, shadowOf(notificationManager).size())
        assertFalse(store.wasDelivered(deliveryKey()))
    }

    @Test
    fun changedOffsetIsIgnored() = runTest {
        delivery(calendarEvent(EVENT_ID, startAt, reminderMinutes = OTHER_OFFSET_MINUTES))
            .deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        assertEquals(0, shadowOf(notificationManager).size())
        assertFalse(store.wasDelivered(deliveryKey()))
    }

    @Test
    fun blockedPermissionDoesNotMarkTheReminderDelivered() = runTest {
        delivery(calendarEvent(EVENT_ID, startAt), NotificationGate { false })
            .deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        assertEquals(0, shadowOf(notificationManager).size())
        assertFalse(store.wasDelivered(deliveryKey()))
    }

    @Test
    fun blankSummaryFallsBackToTheDefaultTitle() = runTest {
        delivery(calendarEvent(EVENT_ID, startAt).copy(summary = ""))
            .deliver(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

        val notification = shadowOf(notificationManager).allNotifications.single()
        val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)

        assertEquals(context.getString(R.string.reminder_notification_default_title), title.toString())
    }

    private fun delivery(
        event: CalendarEventEntity?,
        gate: NotificationGate = NotificationGate { true },
    ): ReminderDelivery = ReminderDelivery(
        context,
        FakeCalendarEventDao(listOfNotNull(event)),
        store,
        gate,
    )

    private fun deliveryKey(): String =
        ReminderIntents.deliveryKey(ACCOUNT_ID, EVENT_ID, REMINDER_MINUTES)

    private companion object {
        const val REMINDER_MINUTES = 10
        const val OTHER_OFFSET_MINUTES = 15
    }
}
