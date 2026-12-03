package dev.personaldashboard.feature.weather

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.EmptyState
import dev.personaldashboard.core.designsystem.components.ErrorBanner
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.weather.freshness.ForecastFreshness
import dev.personaldashboard.core.weather.repository.WeatherFailure
import java.util.Locale

private const val OPEN_METEO_URL = "https://open-meteo.com/"
private const val PT_BR_LANGUAGE_TAG = "pt-BR"

/**
 * Weather dashboard section. It renders entirely from [WeatherUiState]: an offline
 * refresh keeps the last cached forecast visible and only adds a notice, so the
 * section never blanks. The Open-Meteo (CC BY 4.0) attribution sits beside the data.
 */
@Composable
fun WeatherScreen(
    state: WeatherUiState,
    actions: WeatherActions,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
) {
    DashboardSectionCard(
        title = stringResource(R.string.weather_title),
        modifier = modifier,
        hostActions = hostActions,
        extras = SectionExtras(
            summary = { SectionSummary(text = weatherSummary(state = state)) },
            headerActions = {
                TextButton(onClick = actions.onRefresh, enabled = !state.refreshing) {
                    Text(
                        text = stringResource(
                            if (state.refreshing) {
                                R.string.weather_refreshing
                            } else {
                                R.string.weather_refresh
                            },
                        ),
                    )
                }
            },
        ),
    ) {
        if (state.loading) {
            LoadingContent()
        } else if (state.locations.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.LocationOn,
                message = stringResource(R.string.weather_empty),
                actionLabel = stringResource(R.string.weather_empty_action),
                onAction = actions.onRefresh,
            )
        } else {
            state.locations.forEach { location ->
                LocationForecast(location = location)
                Spacer(modifier = Modifier.height(height = 12.dp))
            }
        }
        state.failure?.let { failure ->
            ErrorBanner(message = stringResource(failure.messageRes()), onRetry = actions.onRefresh)
        }
        Attribution()
    }
}

@Composable
private fun weatherSummary(state: WeatherUiState): String {
    val location = state.locations.firstOrNull { it.hasData }
    val temperature = location?.let { formatTemperature(it.temperatureC) }
        ?: stringResource(R.string.weather_value_unknown)
    return when {
        state.loading -> stringResource(R.string.weather_loading)
        location == null -> stringResource(
            if (state.locations.isEmpty()) R.string.weather_empty else R.string.weather_no_data,
        )
        else -> stringResource(R.string.weather_summary, location.name, temperature)
    }
}

@Composable
private fun LoadingContent() {
    Column {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(
            text = stringResource(R.string.weather_loading),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LocationForecast(location: WeatherLocationUi) {
    val unknown = stringResource(R.string.weather_value_unknown)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = location.name,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.titleSmall,
            )
            location.freshness?.let { freshness -> FreshnessBadge(freshness = freshness) }
        }
        if (location.hasData) {
            Text(
                text = stringResource(
                    R.string.weather_temperature,
                    formatTemperature(location.temperatureC) ?: unknown,
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
            location.condition?.let { condition ->
                Text(text = condition, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = stringResource(
                    R.string.weather_min_max,
                    formatTemperature(location.minC) ?: unknown,
                    formatTemperature(location.maxC) ?: unknown,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            location.updatedAtLabel?.let { label ->
                Text(
                    text = stringResource(R.string.weather_updated_at, label),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.weather_no_data),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun FreshnessBadge(freshness: ForecastFreshness) {
    val label = when (freshness) {
        ForecastFreshness.FRESH -> R.string.weather_freshness_fresh
        ForecastFreshness.STALE -> R.string.weather_freshness_stale
        ForecastFreshness.EXPIRED -> R.string.weather_freshness_expired
    }
    val color = when (freshness) {
        ForecastFreshness.FRESH -> MaterialTheme.colorScheme.primary
        ForecastFreshness.STALE -> MaterialTheme.colorScheme.tertiary
        ForecastFreshness.EXPIRED -> MaterialTheme.colorScheme.error
    }
    Text(
        text = stringResource(label),
        color = color,
        style = MaterialTheme.typography.labelSmall,
    )
}

private fun WeatherFailure.messageRes(): Int = when (this) {
    WeatherFailure.NETWORK_UNAVAILABLE,
    WeatherFailure.TIMEOUT -> R.string.weather_refresh_failed_offline
    WeatherFailure.RATE_LIMITED -> R.string.weather_refresh_rate_limited
    WeatherFailure.SERVER_ERROR,
    WeatherFailure.MALFORMED_RESPONSE,
    WeatherFailure.NOT_FOUND,
    WeatherFailure.FORBIDDEN,
    WeatherFailure.UNEXPECTED -> R.string.weather_refresh_failed
}

@Composable
private fun Attribution() {
    val uriHandler = LocalUriHandler.current
    Column {
        TextButton(onClick = { uriHandler.openUri(OPEN_METEO_URL) }) {
            Text(text = stringResource(R.string.weather_attribution))
        }
        Text(
            text = stringResource(R.string.weather_attribution_license),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

private fun formatTemperature(celsius: Double?): String? = celsius?.let { value ->
    String.format(Locale.forLanguageTag(PT_BR_LANGUAGE_TAG), "%.0f", value)
}

@Preview(name = "Weather")
@Composable
internal fun WeatherScreenPreview() {
    PDashTheme {
        WeatherScreen(
            state = WeatherUiState(
                loading = false,
                locations = listOf(
                    WeatherLocationUi(
                        id = "sorocaba",
                        name = "Sorocaba",
                        hasData = true,
                        temperatureC = 24.0,
                        condition = "Parcialmente nublado",
                        minC = 18.0,
                        maxC = 29.0,
                        updatedAtLabel = "11:30",
                        freshness = ForecastFreshness.STALE,
                    ),
                    WeatherLocationUi(
                        id = "santo_amaro",
                        name = "Santo Amaro",
                        hasData = false,
                    ),
                ),
                refreshing = false,
                failure = WeatherFailure.NETWORK_UNAVAILABLE,
            ),
            actions = WeatherActions(onRefresh = {}),
        )
    }
}
