package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard
import dev.personaldashboard.core.model.NewsCategory

/** Browsing category plus a per-source enable switch; disabling keeps the cached articles. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsSourcesSection(viewModel: NewsSourcesViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SectionCard(title = stringResource(R.string.settings_news_title)) {
        Text(
            text = stringResource(R.string.settings_news_category_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NewsCategory.entries.forEach { category ->
                FilterChip(
                    selected = category == state.selectedCategory,
                    onClick = { viewModel.setCategory(category) },
                    label = { Text(text = stringResource(categoryLabel(category))) },
                )
            }
        }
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

private fun categoryLabel(category: NewsCategory): Int = when (category) {
    NewsCategory.TECHNOLOGY -> R.string.settings_news_category_technology
    NewsCategory.ECONOMY -> R.string.settings_news_category_economy
    NewsCategory.BRAZIL -> R.string.settings_news_category_brazil
    NewsCategory.WORLD -> R.string.settings_news_category_world
}
