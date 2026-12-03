package dev.personaldashboard.core.tasks.di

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
import dev.personaldashboard.core.network.RetrofitFactory
import dev.personaldashboard.core.tasks.TasksEndpoints
import dev.personaldashboard.core.tasks.api.TasksApi
import dev.personaldashboard.core.tasks.repository.DefaultTasksIntegrationRepository
import dev.personaldashboard.core.tasks.repository.TasksIntegrationRepository
import dev.personaldashboard.core.tasks.settings.DataStoreTasksPreferences
import dev.personaldashboard.core.tasks.settings.TasksDataStore
import dev.personaldashboard.core.tasks.settings.TasksPreferences
import dev.personaldashboard.core.tasks.sync.GoogleTasksRemotePort
import dev.personaldashboard.core.tasks.sync.TasksSyncRemotePort
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

private const val TASKS_PREFERENCES_FILE = "tasks_preferences"

/**
 * Builds the Google Tasks client from the shared Retrofit factory, so the
 * Authorization header and JSON policy stay in `:core:network`. The preferences
 * file is qualified so it never collides with the UI or weather DataStores.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object TasksApiModule {
    @Provides
    @Singleton
    internal fun provideTasksApi(factory: RetrofitFactory): TasksApi =
        factory.create(TasksEndpoints.BASE_URL, TasksApi::class.java)

    @Provides
    @Singleton
    @TasksDataStore
    internal fun provideTasksDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { context.preferencesDataStoreFile(TASKS_PREFERENCES_FILE) },
        )
}

/**
 * Binds the Room-first integration repository, the DataStore preferences and the
 * Google Tasks outbox port. The port is exposed as [TasksSyncRemotePort] rather
 * than the generic `SyncRemotePort`, so the app composes one port per
 * integration instead of silently choosing a backend.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class TasksBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindTasksIntegrationRepository(
        repository: DefaultTasksIntegrationRepository,
    ): TasksIntegrationRepository

    @Binds
    @Singleton
    internal abstract fun bindTasksPreferences(preferences: DataStoreTasksPreferences): TasksPreferences

    @Binds
    @Singleton
    internal abstract fun bindTasksSyncRemotePort(remote: GoogleTasksRemotePort): TasksSyncRemotePort
}
