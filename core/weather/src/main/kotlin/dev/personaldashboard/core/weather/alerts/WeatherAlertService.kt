package dev.personaldashboard.core.weather.alerts

import dev.personaldashboard.core.model.WeatherAlertEvent
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherSnapshot
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates the approved alert rules and persists newly recorded events. Kept as
 * one collaborator so refresh callers do not depend on the evaluator/recorder
 * split, and so the repository constructor stays within the parameter limit.
 */
@Singleton
class WeatherAlertService @Inject constructor(
    private val evaluator: WeatherAlertEvaluator,
    private val recorder: WeatherAlertRecorder,
) {
    suspend fun record(
        snapshot: WeatherSnapshot,
        hourly: List<WeatherHourly>,
        settings: WeatherAlertSettings,
        now: Instant,
    ): List<WeatherAlertEvent> {
        val events = evaluator.evaluate(snapshot, hourly, settings, now)
        return if (events.isEmpty()) emptyList() else recorder.record(events, now)
    }
}
