package dev.personaldashboard.core.authentication

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists which account is active so outbox operations survive process death
 * and never leak across accounts. Only identity fields are stored; access
 * tokens stay in memory and are renewed by Play Services.
 */
interface ActiveAccountStore {
    fun load(): GoogleAccount?

    fun save(account: GoogleAccount)

    fun clear()
}

class InMemoryActiveAccountStore : ActiveAccountStore {
    private var account: GoogleAccount? = null

    override fun load(): GoogleAccount? = account

    override fun save(account: GoogleAccount) {
        this.account = account
    }

    override fun clear() {
        account = null
    }
}

@Singleton
class SharedPreferencesActiveAccountStore @Inject constructor(
    @ApplicationContext context: Context,
) : ActiveAccountStore {

    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun load(): GoogleAccount? {
        val subject = preferences.getString(KEY_SUBJECT, null) ?: return null
        return GoogleAccount(
            subject = subject,
            email = preferences.getString(KEY_EMAIL, null),
            displayName = preferences.getString(KEY_DISPLAY_NAME, null),
        )
    }

    override fun save(account: GoogleAccount) {
        preferences.edit()
            .putString(KEY_SUBJECT, account.subject)
            .putString(KEY_EMAIL, account.email)
            .putString(KEY_DISPLAY_NAME, account.displayName)
            .apply()
    }

    override fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val FILE_NAME = "google_active_account"
        const val KEY_SUBJECT = "subject"
        const val KEY_EMAIL = "email"
        const val KEY_DISPLAY_NAME = "display_name"
    }
}
