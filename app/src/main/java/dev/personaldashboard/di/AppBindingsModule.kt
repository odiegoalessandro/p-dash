package dev.personaldashboard.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.ActiveAccountIdsProvider
import dev.personaldashboard.ActiveAccountSyncStatusProvider
import dev.personaldashboard.core.notifications.reminder.AccountIdsProvider
import dev.personaldashboard.core.synchronization.remote.SyncRemotePort
import dev.personaldashboard.feature.dashboard.SyncStatusProvider
import dev.personaldashboard.sync.CompositeSyncRemotePort
import javax.inject.Singleton

/**
 * Supplies the two seams the core modules intentionally leave unbound: the
 * integration dispatcher behind [SyncRemotePort] and the account enumerator the
 * reminder reconciler uses. Both are composed here so the feature/core modules
 * stay free of cross-integration wiring.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class AppBindingsModule {
    @Binds
    @Singleton
    abstract fun bindSyncRemotePort(impl: CompositeSyncRemotePort): SyncRemotePort

    @Binds
    @Singleton
    abstract fun bindAccountIdsProvider(impl: ActiveAccountIdsProvider): AccountIdsProvider

    @Binds
    @Singleton
    abstract fun bindSyncStatusProvider(impl: ActiveAccountSyncStatusProvider): SyncStatusProvider
}
