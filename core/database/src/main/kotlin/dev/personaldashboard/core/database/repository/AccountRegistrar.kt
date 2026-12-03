package dev.personaldashboard.core.database.repository

import dev.personaldashboard.core.database.dao.AccountDao
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.model.Account
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists the signed-in account so the foreign key every account-scoped table
 * declares against `accounts(id)` can be satisfied.
 *
 * Nothing else writes `accounts`, while Room enables `PRAGMA foreign_keys`, so
 * without this the first calendar selection, task list selection or enqueued
 * mutation fails with `SQLITE_CONSTRAINT_FOREIGNKEY`. The row is deliberately
 * kept on sign-out: it anchors selections and blocked outbox work until the
 * same account (`sub` claim) authorizes again.
 */
@Singleton
class AccountRegistrar @Inject constructor(
    private val accountDao: AccountDao,
    private val clock: Clock,
) {
    suspend fun register(subject: String, email: String?, displayName: String?) {
        val account = Account(
            id = subject,
            email = email.orEmpty(),
            displayName = displayName,
            updatedAt = Instant.now(clock),
        )
        accountDao.upsert(account.toEntity())
    }
}
