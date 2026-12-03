package dev.personaldashboard.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardLauncherTest {
    @Test
    fun targetUsesTheGivenPackageAndTheDashboardActivity() {
        assertEquals(
            DashboardLaunchTarget(
                packageName = "dev.personaldashboard",
                className = "dev.personaldashboard.MainActivity",
            ),
            DashboardLauncher.target("dev.personaldashboard"),
        )
    }

    @Test
    fun targetKeepsThePackageItWasGiven() {
        assertEquals(
            "other.package",
            DashboardLauncher.target("other.package").packageName,
        )
    }
}
