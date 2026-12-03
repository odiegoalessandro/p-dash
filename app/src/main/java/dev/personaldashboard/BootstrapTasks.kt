package dev.personaldashboard

import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.work.NewsRefreshScheduler
import dev.personaldashboard.core.notifications.reminder.ReminderRescheduler
import dev.personaldashboard.core.notifications.weather.WeatherAlertNotifier
import dev.personaldashboard.core.weather.work.WeatherRefreshScheduler
import javax.inject.Inject

/**
 * The one-time startup sequence: seed the default feeds, re-register the
 * network cadences, reconcile every account's reminder alarms after a force-stop
 * and post any alert that was recorded but not delivered. Kept out of the worker
 * so the sequence is directly testable and the worker stays a thin adapter.
 */
class BootstrapTasks @Inject constructor(
    private val newsRepository: NewsRepository,
    private val weatherRefreshScheduler: WeatherRefreshScheduler,
    private val newsRefreshScheduler: NewsRefreshScheduler,
    private val reminderRescheduler: ReminderRescheduler,
    private val weatherAlertNotifier: WeatherAlertNotifier,
) {
    suspend fun run() {
        newsRepository.ensureSeeded()
        weatherRefreshScheduler.schedule()
        newsRefreshScheduler.schedule()
        reminderRescheduler.rescheduleAll()
        weatherAlertNotifier.notifyPending()
    }
}
