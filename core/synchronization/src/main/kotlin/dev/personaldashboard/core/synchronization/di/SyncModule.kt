package dev.personaldashboard.core.synchronization.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.synchronization.SyncEngine
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import dev.personaldashboard.core.synchronization.retry.SyncRetryPolicy
import java.time.Clock
import javax.inject.Singleton

/**
 * Wires the outbox processor for background work. [SyncRemotePort] is supplied
 * by the integration layer, which arrives in the next roadmap phase; this module
 * only defines the seam it plugs into.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    @Provides
    @Singleton
    fun provideRetryPolicy(): SyncRetryPolicy = SyncRetryPolicy()

    @Provides
    @Singleton
    fun provideSyncEngine(
        database: PDashDatabase,
        remote: SyncRemotePort,
        clock: Clock,
    ): SyncEngine = SyncEngine(database, remote, clock)
}
