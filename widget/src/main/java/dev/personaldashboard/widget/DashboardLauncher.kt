package dev.personaldashboard.widget

import android.content.Intent

/**
 * Opens the dashboard activity from the widget.
 *
 * The widget module cannot depend on `:app`, so the target activity is referenced by its fully
 * qualified class name. `dev.personaldashboard.MainActivity` lives at that stable location and is
 * the app's launcher entry point.
 */
object DashboardLauncher {
    const val DASHBOARD_ACTIVITY_CLASS: String = "dev.personaldashboard.MainActivity"

    fun target(packageName: String): DashboardLaunchTarget =
        DashboardLaunchTarget(packageName = packageName, className = DASHBOARD_ACTIVITY_CLASS)

    fun intent(packageName: String): Intent {
        val target = target(packageName)
        return Intent()
            .setClassName(target.packageName, target.className)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
