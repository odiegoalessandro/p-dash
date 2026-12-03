package dev.personaldashboard.core.authentication

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SharedPreferencesActiveAccountStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store = SharedPreferencesActiveAccountStore(context)
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    @Test
    fun loadReturnsNullWhenNothingWasSaved() {
        assertNull(store.load())
    }

    @Test
    fun saveAndLoadRoundTripsTheAccount() {
        val account = GoogleAccount(TEST_SUBJECT, TEST_EMAIL, "Person")

        store.save(account)

        assertEquals(account, store.load())
    }

    @Test
    fun saveWithoutOptionalFieldsKeepsOnlyTheSubject() {
        store.save(GoogleAccount(subject = TEST_SUBJECT))

        assertEquals(GoogleAccount(TEST_SUBJECT), store.load())
        assertEquals(setOf(KEY_SUBJECT), preferences.all.keys)
    }

    @Test
    fun clearRemovesTheStoredAccount() {
        store.save(GoogleAccount(TEST_SUBJECT, TEST_EMAIL, "Person"))

        store.clear()

        assertNull(store.load())
        assertTrue(preferences.all.isEmpty())
    }

    private companion object {
        const val FILE_NAME = "google_active_account"
        const val KEY_SUBJECT = "subject"
    }
}
