package dev.personaldashboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.personaldashboard.widget.DashboardLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Verifies the widget's open action targets a real, resolvable dashboard activity. */
@RunWith(AndroidJUnit4::class)
class DashboardWidgetLaunchTest {
    @Test
    fun launchIntentResolvesToTheDashboardActivity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = DashboardLauncher.intent(context.packageName)

        assertEquals(DashboardLauncher.DASHBOARD_ACTIVITY_CLASS, intent.component?.className)
        assertNotNull(context.packageManager.resolveActivity(intent, 0))
    }
}
