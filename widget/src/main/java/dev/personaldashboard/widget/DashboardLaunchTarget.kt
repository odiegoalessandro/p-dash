package dev.personaldashboard.widget

/** Component that the widget opens when tapped, expressed without a compile-time app dependency. */
data class DashboardLaunchTarget(
    val packageName: String,
    val className: String,
)
