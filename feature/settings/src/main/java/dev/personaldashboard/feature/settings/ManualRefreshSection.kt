package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard

/** On-demand refresh of any integration or all of them at once. */
@Composable
fun ManualRefreshSection(viewModel: ManualRefreshViewModel = viewModel()) {
    val hasAccount by viewModel.hasAccount.collectAsStateWithLifecycle()
    ManualRefreshContent(
        hasAccount = hasAccount,
        actions = ManualRefreshActions(
            onRefreshWeather = viewModel::refreshWeather,
            onRefreshNews = viewModel::refreshNews,
            onRefreshTasks = viewModel::refreshTasks,
            onRefreshCalendar = viewModel::refreshCalendar,
            onRefreshYouTube = viewModel::refreshYouTube,
            onRefreshAll = viewModel::refreshAll,
        ),
    )
}

/**
 * Manual refresh callbacks, grouped so [ManualRefreshContent] stays stateless and
 * testable without the Hilt view model.
 */
data class ManualRefreshActions(
    val onRefreshWeather: () -> Unit,
    val onRefreshNews: () -> Unit,
    val onRefreshTasks: () -> Unit,
    val onRefreshCalendar: () -> Unit,
    val onRefreshYouTube: () -> Unit,
    val onRefreshAll: () -> Unit,
)

/**
 * The single home for manual refresh. Integrations that need Google authorization
 * (tasks, calendar, YouTube) stay disabled until [hasAccount] is true; weather and
 * news always refresh.
 */
@Composable
fun ManualRefreshContent(hasAccount: Boolean, actions: ManualRefreshActions) {
    SectionCard(title = stringResource(R.string.settings_refresh_title)) {
        if (!hasAccount) {
            Text(
                text = stringResource(R.string.settings_refresh_google_requires_account),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
            RefreshButton(
                labelRes = R.string.settings_refresh_weather,
                onClick = actions.onRefreshWeather,
                enabled = true,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_news,
                onClick = actions.onRefreshNews,
                enabled = true,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_tasks,
                onClick = actions.onRefreshTasks,
                enabled = hasAccount,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_calendar,
                onClick = actions.onRefreshCalendar,
                enabled = hasAccount,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_youtube,
                onClick = actions.onRefreshYouTube,
                enabled = hasAccount,
            )
            Button(
                onClick = actions.onRefreshAll,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_refresh_all))
            }
        }
    }
}

@Composable
private fun RefreshButton(labelRes: Int, onClick: () -> Unit, enabled: Boolean) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(labelRes))
    }
}
