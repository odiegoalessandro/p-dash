package dev.personaldashboard.feature.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.weather.alerts.WmoWeatherCodes
import dev.personaldashboard.core.weather.freshness.ForecastFreshnessCalculator
import dev.personaldashboard.core.weather.repository.WeatherFailure
import dev.personaldashboard.core.weather.repository.WeatherLocationForecast
import dev.personaldashboard.core.weather.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private val TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR"))

/**
 * Combines the Room-first forecast stream with the in-flight refresh so the UI can
 * show cached data, an updated time, a freshness badge and a failed-refresh notice
 * without ever blanking the section. Freshness uses the injected [Clock].
 */
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val repository: WeatherRepository,
    private val clock: Clock,
) : ViewModel() {
    private val refreshState = MutableStateFlow(RefreshState())

    val uiState: StateFlow<WeatherUiState> = combine(
        repository.observeForecasts(),
        refreshState,
    ) { forecasts, refresh ->
        val now = clock.instant()
        WeatherUiState(
            loading = false,
            locations = forecasts.map { it.toUi(now) },
            refreshing = refresh.refreshing,
            failure = refresh.failure,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WeatherUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        if (refreshState.value.refreshing) return
        refreshState.value = RefreshState(refreshing = true)
        viewModelScope.launch {
            val failure = runCatching { repository.refresh() }.fold(
                onSuccess = { result -> result.failures.firstOrNull()?.failure },
                onFailure = { WeatherFailure.UNEXPECTED },
            )
            refreshState.value = RefreshState(refreshing = false, failure = failure)
        }
    }

    private fun WeatherLocationForecast.toUi(now: Instant): WeatherLocationUi {
        val snapshot = snapshot
        return WeatherLocationUi(
            id = location.id,
            name = location.name,
            hasData = snapshot != null,
            temperatureC = snapshot?.currentTempC,
            condition = snapshot?.let {
                WmoWeatherCodes.descriptionPtBr(it.currentWeatherCode ?: it.todayWeatherCode)
            },
            minC = snapshot?.todayMinC,
            maxC = snapshot?.todayMaxC,
            updatedAtLabel = snapshot?.let { formatTime(it.fetchedAt, it.utcOffsetSeconds) },
            freshness = snapshot?.let {
                ForecastFreshnessCalculator.calculate(it.fetchedAt, now)
            },
        )
    }

    private fun formatTime(fetchedAt: Instant, utcOffsetSeconds: Int): String =
        fetchedAt.atOffset(ZoneOffset.ofTotalSeconds(utcOffsetSeconds)).format(TIME_FORMATTER)

    private data class RefreshState(
        val refreshing: Boolean = false,
        val failure: WeatherFailure? = null,
    )
}
