package dev.personaldashboard.core.notifications.di

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.notifications.channel.NotificationChannels
import dev.personaldashboard.core.notifications.reminder.SystemReminderAlarmScheduler
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationModuleTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun providersCreateTheRuntimeCollaborators() {
        val dataStore = NotificationModule.provideNotificationDataStore(context)
        val channels = NotificationModule.provideNotificationChannels(context)
        val scheduler = NotificationModule.provideReminderAlarmScheduler(context)

        assertNotNull(dataStore)
        assertTrue(scheduler is SystemReminderAlarmScheduler)

        channels.createAll()
        val manager: NotificationManager = requireNotNull(
            context.getSystemService(NotificationManager::class.java),
        )
        val ids = shadowOf(manager).notificationChannels.map { it.id }
        assertTrue(NotificationChannels.WEATHER_ALERTS_CHANNEL_ID in ids)
        assertTrue(NotificationChannels.REMINDERS_CHANNEL_ID in ids)
    }
}
