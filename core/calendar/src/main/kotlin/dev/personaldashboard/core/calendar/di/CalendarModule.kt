package dev.personaldashboard.core.calendar.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.calendar.CalendarEndpoints
import dev.personaldashboard.core.calendar.CalendarErrorMapper
import dev.personaldashboard.core.calendar.CalendarRepository
import dev.personaldashboard.core.calendar.RoomCalendarRepository
import dev.personaldashboard.core.calendar.api.CalendarApi
import dev.personaldashboard.core.network.RetrofitFactory
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/** Builds the Calendar Retrofit service on the app's shared client and JSON policy. */
@Module
@InstallIn(SingletonComponent::class)
object CalendarApiModule {
    @Provides
    @Singleton
    fun provideCalendarApi(factory: RetrofitFactory): CalendarApi =
        factory.create(CalendarEndpoints.BASE_URL, CalendarApi::class.java)

    @Provides
    @Singleton
    fun provideCalendarErrorMapper(json: Json): CalendarErrorMapper = CalendarErrorMapper(json)
}

/** Binds the Room-first repository implementation. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class CalendarBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindCalendarRepository(
        repository: RoomCalendarRepository,
    ): CalendarRepository
}
