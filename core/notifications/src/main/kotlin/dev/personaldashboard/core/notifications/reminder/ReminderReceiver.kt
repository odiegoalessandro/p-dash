package dev.personaldashboard.core.notifications.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Short-lived receiver that hands a fired alarm to [ReminderDelivery]. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject
    lateinit var delivery: ReminderDelivery

    override fun onReceive(context: Context, intent: Intent) {
        val request = ReminderReceiverRequests.parse(intent) ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                delivery.deliver(request.accountId, request.eventId, request.offsetMinutes)
            } catch (ignored: Exception) {
                Log.e(TAG, "Reminder delivery failed", ignored)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "ReminderReceiver"
    }
}
