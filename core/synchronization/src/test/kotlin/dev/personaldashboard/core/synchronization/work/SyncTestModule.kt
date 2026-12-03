package dev.personaldashboard.core.synchronization.work

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.synchronization.FakeSyncRemote
import dev.personaldashboard.core.synchronization.MutableClock
import dev.personaldashboard.core.synchronization.NOW
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import java.time.Clock
import javax.inject.Singleton

/** Replaces the file-backed production bindings with in-memory test doubles. */
@Module
@InstallIn(SingletonComponent::class)
internal object SyncTestModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PDashDatabase =
        Room.inMemoryDatabaseBuilder(context, PDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Provides
    @Singleton
    fun provideClock(): Clock = MutableClock(NOW)

    @Provides
    @Singleton
    fun provideRemote(): SyncRemotePort = FakeSyncRemote()
}
