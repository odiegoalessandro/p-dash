package dev.personaldashboard.core.database.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.selectedCalendarEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Regression for the FK deadlock that broke calendar selection on device: the
 * `accounts` row was never written, so `selected_calendars` (FK to `accounts.id`
 * with `PRAGMA foreign_keys = ON`) rejected every insert and crashed the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountRegistrarDatabaseIntegrationTest {
    private lateinit var database: PDashDatabase
    private lateinit var registrar: AccountRegistrar

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        registrar = AccountRegistrar(database.accountDao(), Clock.fixed(NOW, ZoneOffset.UTC))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun registeringTheAccountUnblocksForeignKeyScopedSelections() = runTest {
        registrar.register(SUBJECT, "person@example.com", "Diego")

        val account = database.accountDao().getById(SUBJECT)
        assertEquals("person@example.com", account?.email)
        assertEquals("Diego", account?.displayName)
        assertEquals(NOW, account?.updatedAt)

        // The selection that previously crashed now persists.
        database.integrationSelectionDao()
            .upsertCalendar(selectedCalendarEntity(accountId = SUBJECT, calendarId = "calendar-1"))

        assertEquals(
            listOf("calendar-1"),
            database.integrationSelectionDao().getCalendars(SUBJECT).map { it.calendarId },
        )
    }

    @Test
    fun registeringAgainUpdatesWithoutDuplicatingTheRow() = runTest {
        registrar.register(SUBJECT, "person@example.com", "Diego")
        registrar.register(SUBJECT, "renamed@example.com", "Diego Martins")

        val account = database.accountDao().getById(SUBJECT)
        assertEquals("renamed@example.com", account?.email)
        assertEquals("Diego Martins", account?.displayName)
    }

    private companion object {
        const val SUBJECT = "113179540845042353249"
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
    }
}
