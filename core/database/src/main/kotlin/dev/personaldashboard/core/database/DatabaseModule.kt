package dev.personaldashboard.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.database.dao.AccountDao
import dev.personaldashboard.core.database.dao.CalendarEventDao
import dev.personaldashboard.core.database.dao.IntegrationSelectionDao
import dev.personaldashboard.core.database.dao.NewsDao
import dev.personaldashboard.core.database.dao.OutboxOperationDao
import dev.personaldashboard.core.database.dao.SyncConflictDao
import dev.personaldashboard.core.database.dao.TaskDao
import dev.personaldashboard.core.database.dao.TaskListDao
import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.database.dao.WeatherDao
import dev.personaldashboard.core.database.dao.WeatherForecastDao
import dev.personaldashboard.core.database.dao.YouTubeDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private const val DATABASE_NAME = "pdash.db"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PDashDatabase =
        Room.databaseBuilder(context, PDashDatabase::class.java, DATABASE_NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides
    fun provideAccountDao(database: PDashDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideTaskListDao(database: PDashDatabase): TaskListDao = database.taskListDao()

    @Provides
    fun provideTaskDao(database: PDashDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideOutboxOperationDao(database: PDashDatabase): OutboxOperationDao =
        database.outboxOperationDao()

    @Provides
    fun provideSyncConflictDao(database: PDashDatabase): SyncConflictDao =
        database.syncConflictDao()

    @Provides
    fun provideWeatherDao(database: PDashDatabase): WeatherDao = database.weatherDao()

    @Provides
    fun provideWeatherForecastDao(database: PDashDatabase): WeatherForecastDao =
        database.weatherForecastDao()

    @Provides
    fun provideWeatherAlertDao(database: PDashDatabase): WeatherAlertDao =
        database.weatherAlertDao()

    @Provides
    fun provideNewsDao(database: PDashDatabase): NewsDao = database.newsDao()

    @Provides
    fun provideYouTubeDao(database: PDashDatabase): YouTubeDao = database.youtubeDao()

    @Provides
    fun provideIntegrationSelectionDao(database: PDashDatabase): IntegrationSelectionDao =
        database.integrationSelectionDao()

    @Provides
    fun provideCalendarEventDao(database: PDashDatabase): CalendarEventDao =
        database.calendarEventDao()
}
