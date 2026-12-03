package dev.personaldashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.feature.settings.SettingsRoute

/**
 * Full-screen settings surface opened from the dashboard header. It shares the
 * app-level [MainViewModel] theme preference so changing the mode updates both
 * the dashboard and this screen.
 */
@AndroidEntryPoint
class SettingsActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            PDashTheme(themeMode = themeMode) {
                SettingsRoute(onClose = ::finish)
            }
        }
    }
}
