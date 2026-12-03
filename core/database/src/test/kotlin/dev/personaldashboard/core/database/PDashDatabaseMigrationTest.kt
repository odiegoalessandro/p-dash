package dev.personaldashboard.core.database

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PDashDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PDashDatabase::class.java,
    )

    // androidx.sqlite's SupportSQLiteDriver compares the open helper's configured
    // name with the requested file path using '/' as the separator. On Windows the
    // path uses '\\', so the tail comparison fails and the bare name is rejected.
    // Passing the absolute path to both keeps the two strings byte-identical.
    private val databasePath: String
        get() = ApplicationProvider.getApplicationContext<Context>()
            .getDatabasePath(TEST_DB)
            .absolutePath

    @Test
    fun migration2To3KeepsExistingRowsAndAddsIntegrationTables() {
        seedVersion2()

        val migrated = helper.runMigrationsAndValidate(databasePath, 3, true, MIGRATION_2_3)

        assertEquals(1, migrated.count("accounts"))
        assertEquals(1, migrated.count("task_lists"))
        assertEquals(1, migrated.count("tasks"))
        assertEquals(1, migrated.count("outbox_operations"))
        assertEquals("Buy milk", migrated.singleString("SELECT title FROM tasks"))
        assertEquals("PENDING", migrated.singleString("SELECT state FROM outbox_operations"))
    }

    @Test
    fun migration2To3CreatesEveryIntegrationTable() {
        seedVersion2()

        val migrated = helper.runMigrationsAndValidate(databasePath, 3, true, MIGRATION_2_3)
        val tables = migrated.tableNames()

        assertTrue(
            tables.containsAll(
                listOf(
                    "weather_locations",
                    "weather_snapshots",
                    "weather_hourly",
                    "weather_daily",
                    "weather_alert_events",
                    "news_sources",
                    "news_items",
                    "youtube_channels",
                    "youtube_videos",
                    "selected_task_lists",
                    "selected_calendars",
                    "calendar_events",
                ),
            ),
        )
    }

    @Test
    fun migration2To3EnforcesForeignKeysOnNewTables() {
        seedVersion2()
        val migrated = helper.runMigrationsAndValidate(databasePath, 3, true, MIGRATION_2_3)
        // The migration-test open helper does not run Room's configured callbacks,
        // so foreign keys are off by default on its connection.
        migrated.execSQL("PRAGMA foreign_keys = ON")

        migrated.execSQL(
            "INSERT INTO weather_locations (id, name, latitude, longitude, timezone, enabled, sortOrder) " +
                "VALUES ('sorocaba', 'Sorocaba', -23.5, -47.4, 'America/Sao_Paulo', 1, 0)",
        )
        migrated.execSQL(
            "INSERT INTO weather_snapshots (locationId, fetchedAt, timezone, utcOffsetSeconds, " +
                "currentTempC, currentWeatherCode, currentPrecipMm, todayMinC, todayMaxC, " +
                "todayWeatherCode, validUntil, attribution) " +
                "VALUES ('sorocaba', 1000, 'America/Sao_Paulo', -10800, " +
                "24.5, 2, 0.0, 18.0, 27.0, 3, NULL, 'Open-Meteo')",
        )
        assertEquals(1, migrated.count("weather_snapshots"))

        migrated.execSQL("DELETE FROM weather_locations WHERE id = 'sorocaba'")

        assertEquals(0, migrated.count("weather_snapshots"))
        assertNull(migrated.singleStringOrNull("SELECT id FROM weather_locations"))
    }

    private fun seedVersion2() {
        val version2 = helper.createDatabase(databasePath, 2)
        version2.execSQL(
            "INSERT INTO accounts (id, email, displayName, updatedAt) " +
                "VALUES ('account-1', 'person@example.com', 'Diego', 1000)",
        )
        version2.execSQL(
            "INSERT INTO task_lists (id, accountId, title, updatedAt, remoteId, remoteVersion, isDeleted) " +
                "VALUES ('list-1', 'account-1', 'Inbox', 1000, NULL, NULL, 0)",
        )
        version2.execSQL(
            "INSERT INTO tasks (id, accountId, taskListId, title, updatedAt, notes, dueDate, status, " +
                "position, remoteId, remoteVersion, isDeleted) " +
                "VALUES ('task-1', 'account-1', 'list-1', 'Buy milk', 1000, NULL, NULL, " +
                "'NEEDS_ACTION', 0, NULL, NULL, 0)",
        )
        version2.execSQL(
            "INSERT INTO outbox_operations (operationId, sequence, accountId, entityType, " +
                "entityLocalId, operationType, payloadJson, basePayloadJson, remoteVersion, state, " +
                "attemptCount, nextAttemptAt, lastError, createdAt, updatedAt) " +
                "VALUES ('op-1', 1000, 'account-1', 'TASK', 'task-1', 'CREATE', '{}', NULL, NULL, " +
                "'PENDING', 0, 1000, NULL, 1000, 1000)",
        )
        version2.close()
    }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.count(table: String): Int =
        query("SELECT COUNT(*) FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.singleString(sql: String): String =
        query(sql).use { cursor ->
            check(cursor.moveToFirst()) { "Expected one row from: $sql" }
            cursor.getString(0)
        }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.singleStringOrNull(sql: String): String? =
        query(sql).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    private fun androidx.sqlite.db.SupportSQLiteDatabase.tableNames(): List<String> =
        query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
