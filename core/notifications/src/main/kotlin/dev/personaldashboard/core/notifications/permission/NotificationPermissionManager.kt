package dev.personaldashboard.core.notifications.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Answers the notification-permission questions the UI needs. From API 33 the
 * app must hold `POST_NOTIFICATIONS`; on API 29-32 there is no runtime request,
 * but [areNotificationsEnabled] still reports a user-level block. Every check
 * is best-effort and never throws, so a denial cannot crash the app.
 */
@Singleton
class NotificationPermissionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: NotificationPermissionStore,
) : NotificationGate {
    val permanentlyDenied: Flow<Boolean> = store.permanentlyDenied

    /** True only from API 33, where the app must request the permission itself. */
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    fun isRuntimePermissionRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** On API 29-32 there is no runtime request, so the permission is effectively granted. */
    fun isRuntimePermissionGranted(): Boolean =
        !isRuntimePermissionRequired() || hasPostNotificationPermission()

    fun areNotificationsEnabled(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun canPostNotifications(): Boolean = isRuntimePermissionGranted() && areNotificationsEnabled()

    suspend fun isPermanentlyDenied(): Boolean = store.isPermanentlyDenied()

    /**
     * Call after the runtime request returns (or after the UI dismisses it).
     * A denial that can never be shown again is persisted so the UI can deep-link.
     */
    suspend fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        if (granted) {
            store.setPermanentlyDenied(false)
        } else {
            store.setPermanentlyDenied(isRuntimePermissionRequired() && !shouldShowRationale)
        }
    }

    /** Intent that opens this app's notification settings. */
    fun notificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun hasPostNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
