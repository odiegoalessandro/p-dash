package dev.personaldashboard.core.tasks.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test

class DataStoreTasksPreferencesTest {
    @Test
    fun theDefaultListIsScopedPerAccount() = runTest {
        val preferences = preferences()

        assertNull(preferences.defaultListId(ACCOUNT).first())

        preferences.setDefaultListId(ACCOUNT, "list-1")

        assertEqualsValue("list-1", preferences.defaultListId(ACCOUNT).first())
        assertEqualsValue("list-1", preferences.currentDefaultListId(ACCOUNT))
        assertNull(preferences.defaultListId("other-account").first())
    }

    @Test
    fun blankOrNullValuesClearTheDefault() = runTest {
        val preferences = preferences()
        preferences.setDefaultListId(ACCOUNT, "list-1")

        preferences.setDefaultListId(ACCOUNT, "  ")

        assertNull(preferences.currentDefaultListId(ACCOUNT))

        preferences.setDefaultListId(ACCOUNT, "list-2")
        preferences.setDefaultListId(ACCOUNT, null)

        assertNull(preferences.currentDefaultListId(ACCOUNT))
    }

    /**
     * An in-memory store keeps the test hermetic: [PreferenceDataStoreFactory]'s file-backed
     * store cannot replace its data file on Windows, which fails every write after the first.
     * The file-backed wiring itself is exercised by the Hilt graph on device.
     */
    private fun preferences(): DataStoreTasksPreferences =
        DataStoreTasksPreferences(InMemoryPreferencesDataStore())

    private fun assertEqualsValue(expected: String?, actual: String?) {
        org.junit.Assert.assertEquals(expected, actual)
    }

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private companion object {
        const val ACCOUNT = "account-1"
    }
}
