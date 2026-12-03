package dev.personaldashboard.core.notifications.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Builds the Intent/PendingIntent identity for one reminder. The dedup key lives
 * in the data URI rather than the extras, so re-scheduling the same reminder
 * reuses the same PendingIntent and replaces the existing alarm instead of
 * accumulating duplicates. Extras are only used to read the payload back.
 */
object ReminderIntents {
    const val ACTION_REMINDER = "dev.personaldashboard.core.notifications.action.REMINDER"
    const val EXTRA_ACCOUNT_ID = "dev.personaldashboard.core.notifications.extra.ACCOUNT_ID"
    const val EXTRA_EVENT_ID = "dev.personaldashboard.core.notifications.extra.EVENT_ID"
    const val EXTRA_OFFSET_MINUTES = "dev.personaldashboard.core.notifications.extra.OFFSET_MINUTES"
    const val NO_OFFSET = -1

    private const val REQUEST_CODE = 0
    private const val URI_SCHEME = "pdash"
    private const val URI_AUTHORITY = "reminder"

    fun dataUri(accountId: String, eventId: String, offsetMinutes: Int): Uri =
        Uri.Builder()
            .scheme(URI_SCHEME)
            .authority(URI_AUTHORITY)
            .appendPath(accountId)
            .appendPath(eventId)
            .appendPath(offsetMinutes.toString())
            .build()

    fun createIntent(
        context: Context,
        accountId: String,
        eventId: String,
        offsetMinutes: Int,
    ): Intent = Intent(context, ReminderReceiver::class.java)
        .setAction(ACTION_REMINDER)
        .setData(dataUri(accountId, eventId, offsetMinutes))
        .putExtra(EXTRA_ACCOUNT_ID, accountId)
        .putExtra(EXTRA_EVENT_ID, eventId)
        .putExtra(EXTRA_OFFSET_MINUTES, offsetMinutes)

    fun pendingIntent(
        context: Context,
        accountId: String,
        eventId: String,
        offsetMinutes: Int,
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        createIntent(context, accountId, eventId, offsetMinutes),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun deliveryKey(accountId: String, eventId: String, offsetMinutes: Int): String =
        "$accountId/$eventId/$offsetMinutes"
}
