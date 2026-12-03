package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard

/** Per-source enable switch; disabling keeps the cached articles. */
@Composable
fun NewsSourcesSection(viewModel: NewsSourcesViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SectionCard(title = stringResource(R.string.settings_news_title)) {
        if (state.loaded && state.sources.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_news_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        state.sources.forEach { source ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = source.name,
                    modifier = Modifier.weight(weight = 1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = source.enabled,
                    onCheckedChange = { enabled -> viewModel.setEnabled(source.id, enabled) },
                )
            }
        }
    }
}
