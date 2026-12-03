package dev.personaldashboard.core.weather.settings

import javax.inject.Qualifier

/** Separates the weather preferences file from the unqualified UI DataStore. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class WeatherDataStore
