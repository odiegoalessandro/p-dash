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

/**
 * Rebuilds pending alarms after boot, a package update, or a clock/timezone
 * change. Those events drop or shift alarms without any other callback, so the
 * receiver reconciles every known account.
 */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {
    @Inject
    lateinit var rescheduler: ReminderRescheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (!RescheduleActions.includes(intent.action)) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                rescheduler.rescheduleAll()
            } catch (ignored: Exception) {
                Log.e(TAG, "Reminder rescheduling failed", ignored)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "RescheduleReceiver"
    }
}
