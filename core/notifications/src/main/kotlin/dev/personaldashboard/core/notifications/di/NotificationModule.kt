package dev.personaldashboard.core.notifications.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.notifications.channel.NotificationChannels
import dev.personaldashboard.core.notifications.datastore.NotificationDataStore
import dev.personaldashboard.core.notifications.permission.DataStoreNotificationPermissionStore
import dev.personaldashboard.core.notifications.permission.NotificationGate
import dev.personaldashboard.core.notifications.permission.NotificationPermissionManager
import dev.personaldashboard.core.notifications.permission.NotificationPermissionStore
import dev.personaldashboard.core.notifications.reminder.DataStoreReminderDeliveryStore
import dev.personaldashboard.core.notifications.reminder.ReminderAlarmScheduler
import dev.personaldashboard.core.notifications.reminder.ReminderDeliveryStore
import dev.personaldashboard.core.notifications.reminder.SystemReminderAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

private const val NOTIFICATIONS_PREFERENCES_FILE = "notifications_preferences"

/**
 * Wires the dedicated notifications DataStore, channels and alarm adapter. The
 * `Clock` used by the notifiers is provided by `:core:database`, so this module
 * never installs a second one. `AccountIdsProvider` is intentionally unbound:
 * ticket 10 binds it from the account/session state.
 */
@Module
@InstallIn(SingletonComponent::class)
object NotificationModule {
    @Provides
    @Singleton
    @NotificationDataStore
    fun provideNotificationDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { context.preferencesDataStoreFile(NOTIFICATIONS_PREFERENCES_FILE) },
        )

    @Provides
    @Singleton
    fun provideNotificationChannels(@ApplicationContext context: Context): NotificationChannels =
        NotificationChannels(context)

    @Provides
    @Singleton
    fun provideReminderAlarmScheduler(@ApplicationContext context: Context): ReminderAlarmScheduler =
        SystemReminderAlarmScheduler(context)
}

/** Binds the DataStore-backed stores and the permission gate. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class NotificationBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindNotificationPermissionStore(
        store: DataStoreNotificationPermissionStore,
    ): NotificationPermissionStore

    @Binds
    @Singleton
    internal abstract fun bindReminderDeliveryStore(
        store: DataStoreReminderDeliveryStore,
    ): ReminderDeliveryStore

    @Binds
    @Singleton
    internal abstract fun bindNotificationGate(
        manager: NotificationPermissionManager,
    ): NotificationGate
}
