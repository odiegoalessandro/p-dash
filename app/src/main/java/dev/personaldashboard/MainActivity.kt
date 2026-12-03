package dev.personaldashboard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.feature.calendar.CalendarRoute
import dev.personaldashboard.feature.dashboard.DashboardRoute
import dev.personaldashboard.feature.news.NewsRoute
import dev.personaldashboard.feature.tasks.TasksRoute
import dev.personaldashboard.feature.weather.WeatherRoute
import dev.personaldashboard.feature.youtube.YouTubeRoute

/**
 * The floating dashboard host. It owns the dialog chrome and supplies the real
 * feature sections to [DashboardRoute] by switching on [DashboardSection], so the
 * dashboard module stays free of feature-to-feature dependencies.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Floating dialog activity: tapping outside the panel closes the dashboard (R3.02).
        setFinishOnTouchOutside(true)
        val openSettings: () -> Unit = {
            startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
        }
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            PDashTheme(themeMode = themeMode) {
                DashboardRoute(
                    onClose = ::finish,
                    onOpenSettings = openSettings,
                    sectionContent = { section, hostActions ->
                        when (section) {
                            DashboardSection.WEATHER -> WeatherRoute(hostActions = hostActions)
                            DashboardSection.NEWS -> NewsRoute(
                                hostActions = hostActions,
                                onOpenSettings = openSettings,
                            )
                            DashboardSection.YOUTUBE -> YouTubeRoute(hostActions = hostActions)
                            DashboardSection.TASKS -> TasksRoute(
                                hostActions = hostActions,
                                onOpenSettings = openSettings,
                            )
                            DashboardSection.CALENDAR -> CalendarRoute(
                                hostActions = hostActions,
                                onOpenSettings = openSettings,
                            )
                        }
                    },
                )
            }
        }
    }
}
