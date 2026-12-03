package dev.personaldashboard.core.notifications.permission

import kotlinx.coroutines.flow.Flow

/**
 * Persists whether the user permanently denied the notification permission so
 * the UI can deep-link to the system settings instead of re-asking forever.
 */
interface NotificationPermissionStore {
    val permanentlyDenied: Flow<Boolean>

    suspend fun isPermanentlyDenied(): Boolean

    suspend fun setPermanentlyDenied(value: Boolean)
}
