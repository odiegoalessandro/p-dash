package dev.personaldashboard.core.common.preferences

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

private const val UI_PREFERENCES_FILE = "ui_preferences"

@Module
@InstallIn(SingletonComponent::class)
internal object UiPreferencesDataStoreModule {
    @Provides
    @Singleton
    fun provideUiPreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        produceFile = { context.preferencesDataStoreFile(UI_PREFERENCES_FILE) },
    )
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class UiPreferencesRepositoryModule {
    @Binds
    internal abstract fun bindUiPreferencesRepository(
        repository: DataStoreUiPreferencesRepository,
    ): UiPreferencesRepository
}
