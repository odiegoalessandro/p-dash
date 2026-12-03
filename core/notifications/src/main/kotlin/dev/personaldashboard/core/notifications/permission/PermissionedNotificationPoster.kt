package dev.personaldashboard.core.notifications.permission

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Single posting point for both notification channels. The explicit permission
 * guard is required by lint before `notify` and also covers a revocation that
 * lands between the up-front [NotificationGate] check and the actual post.
 * Returns whether the notification was posted so callers only persist delivery
 * state for notifications that actually reached a channel.
 */
internal object PermissionedNotificationPoster {
    fun post(context: Context, tag: String, id: Int, notification: Notification): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        NotificationManagerCompat.from(context).notify(tag, id, notification)
        return true
    }
}
