package dev.personaldashboard.core.notifications.permission

import android.Manifest
import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.notifications.FakeNotificationPermissionStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationPermissionManagerTest {
    private val application: Application = ApplicationProvider.getApplicationContext()
    private val context: Context = application
    private val store = FakeNotificationPermissionStore()
    private val manager = NotificationPermissionManager(context, store)

    @Test
    fun api33RequiresAndChecksTheRuntimePermission() {
        assertTrue(manager.isRuntimePermissionRequired())

        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(manager.isRuntimePermissionGranted())
        assertTrue(manager.canPostNotifications())

        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(manager.isRuntimePermissionGranted())
        assertFalse(manager.canPostNotifications())
    }

    @Test
    @Config(sdk = [29])
    fun api29NeedsNoRuntimeRequestButStillReportsTheSystemToggle() {
        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertFalse(manager.isRuntimePermissionRequired())
        assertTrue(manager.isRuntimePermissionGranted())
        assertTrue(manager.canPostNotifications())
    }

    @Test
    fun aDenialThatCanNoLongerBeShownIsPersisted() = runTest {
        manager.recordPermissionResult(granted = false, shouldShowRationale = false)
        assertTrue(store.value)
        assertTrue(manager.isPermanentlyDenied())

        manager.recordPermissionResult(granted = false, shouldShowRationale = true)
        assertFalse(store.value)

        manager.recordPermissionResult(granted = true, shouldShowRationale = false)
        assertFalse(store.value)
    }

    @Test
    fun settingsIntentOpensTheAppNotificationSettings() {
        val intent = manager.notificationSettingsIntent()

        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals(context.packageName, intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }
}
