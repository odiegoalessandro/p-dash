package dev.personaldashboard.core.notifications.channel

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationChannelsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager = requireNotNull(
        context.getSystemService(NotificationManager::class.java),
    )

    @Test
    fun channelsAreCreatedIdempotentlyWithTheApprovedImportance() {
        val channels = NotificationChannels(context)

        channels.createAll()
        channels.createAll()

        val byId = manager.notificationChannels.associateBy { it.id }
        assertEquals(2, byId.size)
        assertEquals(
            NotificationManager.IMPORTANCE_DEFAULT,
            byId.getValue(NotificationChannels.WEATHER_ALERTS_CHANNEL_ID).importance,
        )
        assertEquals(
            NotificationManager.IMPORTANCE_HIGH,
            byId.getValue(NotificationChannels.REMINDERS_CHANNEL_ID).importance,
        )
    }

    @Test
    fun weatherDescriptionStatesItIsNotAnOfficialDefesaCivilAlert() {
        NotificationChannels(context).createAll()

        val description = manager.getNotificationChannel(
            NotificationChannels.WEATHER_ALERTS_CHANNEL_ID,
        ).description.toString()

        assertTrue(description.contains("modelo"))
        assertTrue(description.contains("Defesa Civil"))
    }
}
