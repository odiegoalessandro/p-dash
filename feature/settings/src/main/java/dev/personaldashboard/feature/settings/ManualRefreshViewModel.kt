package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.calendar.work.CalendarRefreshScheduler
import dev.personaldashboard.core.news.work.NewsRefreshScheduler
import dev.personaldashboard.core.tasks.work.TasksRefreshScheduler
import dev.personaldashboard.core.weather.work.WeatherRefreshScheduler
import dev.personaldashboard.core.youtube.work.YouTubeRefreshScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Fan-out for the manual refresh buttons. Each call enqueues the same unique
 * WorkManager job the scheduler uses, so a pending refresh is never duplicated.
 */
@HiltViewModel
class ManualRefreshViewModel @Inject constructor(
    private val weatherScheduler: WeatherRefreshScheduler,
    private val newsScheduler: NewsRefreshScheduler,
    private val tasksScheduler: TasksRefreshScheduler,
    private val calendarScheduler: CalendarRefreshScheduler,
    private val youtubeScheduler: YouTubeRefreshScheduler,
    private val authSession: GoogleAuthSession,
) : ViewModel() {

    val hasAccount: StateFlow<Boolean> = authSession.activeAccount
        .map { account -> account != null }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = authSession.activeAccount.value != null,
        )

    fun refreshWeather() = weatherScheduler.refreshNow()

    fun refreshNews() = newsScheduler.refreshNow()

    fun refreshTasks() = tasksScheduler.refreshNow()

    fun refreshCalendar() {
        authSession.activeAccount.value?.subject?.let(calendarScheduler::refreshNow)
    }

    fun refreshYouTube() {
        authSession.activeAccount.value?.subject?.let(youtubeScheduler::refreshNow)
    }

    fun refreshAll() {
        refreshWeather()
        refreshNews()
        refreshTasks()
        refreshCalendar()
        refreshYouTube()
    }
}
