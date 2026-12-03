package dev.personaldashboard.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val INTEGRATION_SCHEMA_VERSION = 3

/**
 * Adds the integration cache, selection and local calendar tables. Nothing from
 * v2 is dropped or rewritten; existing tasks, outbox operations and conflicts
 * survive untouched.
 */
val MIGRATION_2_3 = object : Migration(2, INTEGRATION_SCHEMA_VERSION) {
    override fun migrate(db: SupportSQLiteDatabase) {
        createWeatherTables(db)
        createWeatherAlertTable(db)
        createNewsTables(db)
        createYouTubeTables(db)
        createSelectionTables(db)
        createCalendarTables(db)
    }

    private fun createWeatherTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weather_locations` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `latitude` REAL NOT NULL, " +
                "`longitude` REAL NOT NULL, `timezone` TEXT NOT NULL, " +
                "`enabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weather_snapshots` (" +
                "`locationId` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, " +
                "`timezone` TEXT NOT NULL, `utcOffsetSeconds` INTEGER NOT NULL, " +
                "`currentTempC` REAL, `currentWeatherCode` INTEGER, `currentPrecipMm` REAL, " +
                "`todayMinC` REAL, `todayMaxC` REAL, `todayWeatherCode` INTEGER, " +
                "`validUntil` INTEGER, `attribution` TEXT NOT NULL, " +
                "PRIMARY KEY(`locationId`), " +
                "FOREIGN KEY(`locationId`) REFERENCES `weather_locations`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weather_hourly` (" +
                "`locationId` TEXT NOT NULL, `validAt` INTEGER NOT NULL, " +
                "`temperatureC` REAL, `precipitationProbabilityPct` INTEGER, " +
                "`weatherCode` INTEGER, `precipitationMm` REAL, " +
                "PRIMARY KEY(`locationId`, `validAt`), " +
                "FOREIGN KEY(`locationId`) REFERENCES `weather_locations`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weather_hourly_locationId` " +
                "ON `weather_hourly` (`locationId`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weather_daily` (" +
                "`locationId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                "`weatherCode` INTEGER, `tempMaxC` REAL, `tempMinC` REAL, " +
                "`precipProbMaxPct` INTEGER, " +
                "PRIMARY KEY(`locationId`, `date`), " +
                "FOREIGN KEY(`locationId`) REFERENCES `weather_locations`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weather_daily_locationId` " +
                "ON `weather_daily` (`locationId`)",
        )
    }

    private fun createWeatherAlertTable(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weather_alert_events` (" +
                "`dedupKey` TEXT NOT NULL, `locationId` TEXT NOT NULL, " +
                "`alertType` TEXT NOT NULL, `eventBucket` TEXT NOT NULL, " +
                "`forecastFetchedAt` INTEGER NOT NULL, `notifiedAt` INTEGER, " +
                "`notificationId` INTEGER, " +
                "PRIMARY KEY(`dedupKey`), " +
                "FOREIGN KEY(`locationId`) REFERENCES `weather_locations`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_weather_alert_events_locationId` " +
                "ON `weather_alert_events` (`locationId`)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS " +
                "`index_weather_alert_events_locationId_alertType_eventBucket` " +
                "ON `weather_alert_events` (`locationId`, `alertType`, `eventBucket`)",
        )
    }

    private fun createNewsTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `news_sources` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, `format` TEXT NOT NULL, " +
                "`enabled` INTEGER NOT NULL, `lastFetchedAt` INTEGER, " +
                "`lastError` TEXT, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `news_items` (" +
                "`id` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `summary` TEXT NOT NULL, `link` TEXT NOT NULL, " +
                "`publishedAt` INTEGER, `fetchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`sourceId`) REFERENCES `news_sources`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_news_items_sourceId` " +
                "ON `news_items` (`sourceId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_news_items_category_publishedAt` " +
                "ON `news_items` (`category`, `publishedAt`)",
        )
    }

    private fun createYouTubeTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `youtube_channels` (" +
                "`accountId` TEXT NOT NULL, `channelId` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `uploadsPlaylistId` TEXT, `fetchedAt` INTEGER, " +
                "PRIMARY KEY(`accountId`, `channelId`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_youtube_channels_accountId` " +
                "ON `youtube_channels` (`accountId`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `youtube_videos` (" +
                "`accountId` TEXT NOT NULL, `videoId` TEXT NOT NULL, " +
                "`channelId` TEXT NOT NULL, `channelTitle` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `publishedAt` INTEGER NOT NULL, " +
                "`fetchedAt` INTEGER NOT NULL, `thumbnailUrl` TEXT, " +
                "PRIMARY KEY(`accountId`, `videoId`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_youtube_videos_accountId` " +
                "ON `youtube_videos` (`accountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_youtube_videos_accountId_publishedAt` " +
                "ON `youtube_videos` (`accountId`, `publishedAt`)",
        )
    }

    private fun createSelectionTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `selected_task_lists` (" +
                "`accountId` TEXT NOT NULL, `taskListId` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "PRIMARY KEY(`accountId`, `taskListId`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_selected_task_lists_accountId` " +
                "ON `selected_task_lists` (`accountId`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `selected_calendars` (" +
                "`accountId` TEXT NOT NULL, `calendarId` TEXT NOT NULL, " +
                "`summary` TEXT NOT NULL, " +
                "PRIMARY KEY(`accountId`, `calendarId`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_selected_calendars_accountId` " +
                "ON `selected_calendars` (`accountId`)",
        )
    }

    private fun createCalendarTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `calendar_events` (" +
                "`id` TEXT NOT NULL, `accountId` TEXT NOT NULL, `calendarId` TEXT NOT NULL, " +
                "`summary` TEXT NOT NULL, `startAt` INTEGER NOT NULL, " +
                "`endAt` INTEGER NOT NULL, `timeZone` TEXT NOT NULL, `description` TEXT, " +
                "`reminderMinutes` INTEGER, `updatedAt` INTEGER NOT NULL, " +
                "`remoteId` TEXT, `remoteVersion` TEXT, `isDeleted` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_calendar_events_accountId` " +
                "ON `calendar_events` (`accountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_calendar_events_accountId_calendarId_startAt` " +
                "ON `calendar_events` (`accountId`, `calendarId`, `startAt`)",
        )
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `sync_conflicts` (" +
                "`conflictId` TEXT NOT NULL, " +
                "`accountId` TEXT NOT NULL, " +
                "`entityType` TEXT NOT NULL, " +
                "`entityLocalId` TEXT NOT NULL, " +
                "`operationId` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`localPayloadJson` TEXT NOT NULL, " +
                "`remotePayloadJson` TEXT, " +
                "`basePayloadJson` TEXT, " +
                "`remoteVersion` TEXT, " +
                "`conflictingFields` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`resolvedAt` INTEGER, " +
                "`resolution` TEXT, " +
                "PRIMARY KEY(`conflictId`), " +
                "FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sync_conflicts_accountId_resolvedAt` " +
                "ON `sync_conflicts` (`accountId`, `resolvedAt`)",
        )
    }
}
