package dev.personaldashboard.core.notifications.reminder

/**
 * Seam for enumerating locally known accounts. `AccountDao` intentionally has no
 * list-all query, so ticket 10 binds a production implementation backed by the
 * account/session state; tests provide their own fake.
 */
interface AccountIdsProvider {
    suspend fun knownAccountIds(): List<String>
}
