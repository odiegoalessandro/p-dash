package dev.personaldashboard

import dev.personaldashboard.core.authentication.ActiveAccountStore
import dev.personaldashboard.core.notifications.reminder.AccountIdsProvider
import javax.inject.Inject

/**
 * Production source of the known account ids used to reconcile reminder alarms.
 * PDash is single-account, and the persisted active account is the only one whose
 * reminders can exist, so this reports the stored subject when one is present.
 */
class ActiveAccountIdsProvider @Inject constructor(
    private val accountStore: ActiveAccountStore,
) : AccountIdsProvider {
    override suspend fun knownAccountIds(): List<String> =
        listOfNotNull(accountStore.load()?.subject)
}
