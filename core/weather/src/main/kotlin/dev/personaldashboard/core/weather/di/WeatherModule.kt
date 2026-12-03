package dev.personaldashboard.core.weather.di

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
import dev.personaldashboard.core.weather.alerts.WeatherAlertEvaluator
import dev.personaldashboard.core.weather.api.OpenMeteoApi
import dev.personaldashboard.core.weather.api.OpenMeteoMapper
import dev.personaldashboard.core.weather.repository.RoomWeatherRepository
import dev.personaldashboard.core.weather.repository.WeatherRepository
import dev.personaldashboard.core.weather.settings.DataStoreWeatherSettingsRepository
import dev.personaldashboard.core.weather.settings.WeatherDataStore
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

private const val OPEN_METEO_BASE_URL = "https://api.open-meteo.com/"
private const val WEATHER_PREFERENCES_FILE = "weather_preferences"

/**
 * Wires the Open-Meteo client, mapper, evaluator and the dedicated preferences
 * file. The weather preferences file is qualified so it never collides with the
 * UI preferences store supplied by `:core:common`.
 */
@Module
@InstallIn(SingletonComponent::class)
object WeatherApiModule {
    @Provides
    @Singleton
    fun provideOpenMeteoApi(factory: RetrofitFactory): OpenMeteoApi =
        factory.create(OPEN_METEO_BASE_URL, OpenMeteoApi::class.java)

    @Provides
    @Singleton
    fun provideOpenMeteoMapper(): OpenMeteoMapper = OpenMeteoMapper()

    @Provides
    @Singleton
    fun provideWeatherAlertEvaluator(): WeatherAlertEvaluator = WeatherAlertEvaluator()

    @Provides
    @Singleton
    @WeatherDataStore
    fun provideWeatherDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { context.preferencesDataStoreFile(WEATHER_PREFERENCES_FILE) },
        )
}

/** Binds the Room-first repository and DataStore-backed settings implementations. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class WeatherBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindWeatherRepository(repository: RoomWeatherRepository): WeatherRepository

    @Binds
    @Singleton
    internal abstract fun bindWeatherSettingsRepository(
        repository: DataStoreWeatherSettingsRepository,
    ): WeatherSettingsRepository
}
