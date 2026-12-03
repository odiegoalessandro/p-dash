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
                onClick = viewModel::refreshWeather,
                enabled = true,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_news,
                onClick = viewModel::refreshNews,
                enabled = true,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_tasks,
                onClick = viewModel::refreshTasks,
                enabled = hasAccount,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_calendar,
                onClick = viewModel::refreshCalendar,
                enabled = hasAccount,
            )
            RefreshButton(
                labelRes = R.string.settings_refresh_youtube,
                onClick = viewModel::refreshYouTube,
                enabled = hasAccount,
            )
            Button(
                onClick = viewModel::refreshAll,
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
