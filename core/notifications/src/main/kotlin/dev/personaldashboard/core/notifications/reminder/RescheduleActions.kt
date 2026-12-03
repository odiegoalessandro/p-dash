package dev.personaldashboard.core.notifications.reminder

import android.content.Intent

/** System broadcasts after which pending alarms must be reconciled. */
object RescheduleActions {
    fun includes(action: String?): Boolean = when (action) {
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_TIME_CHANGED -> true
        else -> false
    }
}
