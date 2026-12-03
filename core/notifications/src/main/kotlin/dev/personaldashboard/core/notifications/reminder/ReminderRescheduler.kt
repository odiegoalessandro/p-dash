package dev.personaldashboard.core.notifications.reminder

import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reconciles every account's reminders. Called on app start/sync and by the
 * boot/package/time receivers, because force-stop, updates and timezone changes
 * silently drop or shift pending alarms.
 */
@Singleton
class ReminderRescheduler @Inject constructor(
    private val accountIdsProvider: AccountIdsProvider,
    private val reminderScheduler: ReminderScheduler,
    private val clock: Clock,
) {
    suspend fun rescheduleAll() {
        val now = clock.instant()
        accountIdsProvider.knownAccountIds().forEach { accountId ->
            reminderScheduler.reschedule(accountId, now)
        }
    }
}
