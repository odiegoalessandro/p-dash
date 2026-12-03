package dev.personaldashboard.core.notifications.permission

/** A small seam so notifiers can be tested without touching Android permission state. */
fun interface NotificationGate {
    fun canPostNotifications(): Boolean
}
