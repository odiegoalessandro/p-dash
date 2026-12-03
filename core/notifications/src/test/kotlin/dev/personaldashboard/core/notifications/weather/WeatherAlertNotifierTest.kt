package dev.personaldashboard.core.notifications.weather

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.model.WeatherAlertType
import dev.personaldashboard.core.notifications.FakeWeatherAlertDao
import dev.personaldashboard.core.notifications.R
import dev.personaldashboard.core.notifications.permission.NotificationGate
import dev.personaldashboard.core.notifications.weatherAlert
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeatherAlertNotifierTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager: NotificationManager = requireNotNull(
        context.getSystemService(NotificationManager::class.java),
    )
    private val now: Instant = Instant.parse("2026-01-02T12:00:00Z")
    private val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

    @Before
    fun grantNotifications() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun freshAlertIsPostedAndMarked() = runTest {
        val dao = FakeWeatherAlertDao(listOf(alert(FRESH_KEY, FRESH_MINUTES)))

        notifier(dao).notifyPending()

        assertEquals(1, shadowOf(notificationManager).size())
        assertEquals(listOf(FRESH_KEY), dao.markedKeys)
    }

    @Test
    fun staleAlertIsConsumedWithoutPosting() = runTest {
        val dao = FakeWeatherAlertDao(listOf(alert(STALE_KEY, STALE_MINUTES)))

        notifier(dao).notifyPending()

        assertEquals(0, shadowOf(notificationManager).size())
        assertEquals(listOf(STALE_KEY), dao.markedKeys)
    }

    @Test
    fun alertAtTheAgeLimitIsStillPosted() = runTest {
        val dao = FakeWeatherAlertDao(listOf(alert(BOUNDARY_KEY, MAX_AGE_MINUTES)))

        notifier(dao).notifyPending()

        assertEquals(1, shadowOf(notificationManager).size())
    }

    @Test
    fun blockedPermissionLeavesTheAlertUnmarked() = runTest {
        val dao = FakeWeatherAlertDao(listOf(alert(FRESH_KEY, FRESH_MINUTES)))

        notifier(dao, NotificationGate { false }).notifyPending()

        assertEquals(0, shadowOf(notificationManager).size())
        assertTrue(dao.markedKeys.isEmpty())
    }

    @Test
    fun alreadyNotifiedAlertsAreNotReposted() = runTest {
        val notified = alert(FRESH_KEY, FRESH_MINUTES).copy(notifiedAt = now)
        val dao = FakeWeatherAlertDao(listOf(notified))

        notifier(dao).notifyPending()

        assertEquals(0, shadowOf(notificationManager).size())
        assertTrue(dao.markedKeys.isEmpty())
    }

    @Test
    fun everyAlertTypeIsRenderedWithItsLabel() = runTest {
        val events = WeatherAlertType.entries.mapIndexed { index, type ->
            alert("key-$index", FRESH_MINUTES, type)
        }
        val dao = FakeWeatherAlertDao(events)

        notifier(dao).notifyPending()

        val texts = shadowOf(notificationManager).allNotifications
            .map { it.extras.getCharSequence(Notification.EXTRA_TEXT).toString() }
        assertTrue(texts.any { it.contains(context.getString(R.string.weather_alert_type_rain)) })
        assertTrue(texts.any { it.contains(context.getString(R.string.weather_alert_type_thunderstorm)) })
        assertTrue(texts.any { it.contains(context.getString(R.string.weather_alert_type_temp_low)) })
        assertTrue(texts.any { it.contains(context.getString(R.string.weather_alert_type_temp_high)) })
    }

    @Test
    fun onlyAlertOnceIsSet() = runTest {
        val dao = FakeWeatherAlertDao(listOf(alert(FRESH_KEY, FRESH_MINUTES)))

        notifier(dao).notifyPending()

        val notification = shadowOf(notificationManager).allNotifications.single()
        assertTrue((notification.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0)
    }

    private fun alert(
        dedupKey: String,
        ageMinutes: Long,
        type: WeatherAlertType = WeatherAlertType.RAIN,
    ) = weatherAlert(dedupKey, now.minus(ageMinutes, ChronoUnit.MINUTES), type)

    private fun notifier(
        dao: WeatherAlertDao,
        gate: NotificationGate = NotificationGate { true },
    ): WeatherAlertNotifier = WeatherAlertNotifier(context, dao, clock, gate)

    private companion object {
        const val FRESH_KEY = "rain|location-1|2026-01-02T12"
        const val STALE_KEY = "rain|location-1|2026-01-02T13"
        const val BOUNDARY_KEY = "rain|location-1|2026-01-02T14"
        const val FRESH_MINUTES = 30L
        const val STALE_MINUTES = 91L
        const val MAX_AGE_MINUTES = 90L
    }
}
