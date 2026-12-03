package dev.personaldashboard.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import dev.personaldashboard.core.database.converter.ConflictConverters
import dev.personaldashboard.core.database.converter.EnumConverters
import dev.personaldashboard.core.database.converter.IntegrationEnumConverters
import dev.personaldashboard.core.database.converter.TimeConverters
import dev.personaldashboard.core.database.dao.AccountDao
import dev.personaldashboard.core.database.dao.CalendarEventDao
import dev.personaldashboard.core.database.dao.IntegrationSelectionDao
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.database.dao.OutboxOperationDao
import dev.personaldashboard.core.database.dao.OutboxProcessorDao
import dev.personaldashboard.core.database.dao.SyncConflictDao
import dev.personaldashboard.core.database.dao.TaskDao
import dev.personaldashboard.core.database.dao.TaskListDao
import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.database.dao.WeatherDao
import dev.personaldashboard.core.database.dao.WeatherForecastDao
import dev.personaldashboard.core.database.dao.YouTubeDao
import dev.personaldashboard.core.database.entity.AccountEntity
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.database.entity.OutboxOperationEntity
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.database.entity.SyncConflictEntity
import dev.personaldashboard.core.database.entity.TaskEntity
import dev.personaldashboard.core.database.entity.TaskListEntity
import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import dev.personaldashboard.core.database.entity.WeatherDailyEntity
import dev.personaldashboard.core.database.entity.WeatherHourlyEntity
import dev.personaldashboard.core.database.entity.WeatherLocationEntity
import dev.personaldashboard.core.database.entity.WeatherSnapshotEntity
import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.entity.YouTubeVideoEntity

@Database(
    entities = [
        AccountEntity::class,
        TaskListEntity::class,
        TaskEntity::class,
        OutboxOperationEntity::class,
        SyncConflictEntity::class,
        WeatherLocationEntity::class,
        WeatherSnapshotEntity::class,
        WeatherHourlyEntity::class,
        WeatherDailyEntity::class,
        WeatherAlertEventEntity::class,
        NewsSourceEntity::class,
        NewsItemEntity::class,
        YouTubeChannelEntity::class,
        YouTubeVideoEntity::class,
        SelectedTaskListEntity::class,
        SelectedCalendarEntity::class,
        CalendarEventEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(
    TimeConverters::class,
    EnumConverters::class,
    ConflictConverters::class,
    IntegrationEnumConverters::class,
)
abstract class PDashDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    abstract fun taskListDao(): TaskListDao

    abstract fun taskDao(): TaskDao

    abstract fun outboxOperationDao(): OutboxOperationDao

    abstract fun outboxProcessorDao(): OutboxProcessorDao

    abstract fun syncConflictDao(): SyncConflictDao

    abstract fun weatherDao(): WeatherDao

    abstract fun weatherForecastDao(): WeatherForecastDao

    abstract fun weatherAlertDao(): WeatherAlertDao

    abstract fun newsDao(): NewsDao

    abstract fun youtubeDao(): YouTubeDao

    abstract fun integrationSelectionDao(): IntegrationSelectionDao

    abstract fun calendarEventDao(): CalendarEventDao
}
