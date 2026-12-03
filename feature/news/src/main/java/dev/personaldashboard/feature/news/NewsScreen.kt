package dev.personaldashboard.feature.news

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.EmptyState
import dev.personaldashboard.core.designsystem.components.ErrorBanner
import dev.personaldashboard.core.designsystem.components.FreshnessSignal
import dev.personaldashboard.core.designsystem.components.FreshnessTone
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.components.SectionTitle
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.news.model.NewsFreshness

/**
 * News dashboard section. It renders from [NewsUiState] only, so a refresh
 * failure keeps the cached headlines and just adds a notice. Headlines open in
 * the browser through [LocalUriHandler]; no article body is ever rendered.
 */
@Composable
fun NewsScreen(
    state: NewsUiState,
    actions: NewsActions,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
) {
    DashboardSectionCard(
        title = SectionTitle(
            text = stringResource(R.string.news_title),
            icon = Icons.Filled.List,
        ),
        modifier = modifier,
        hostActions = hostActions,
        extras = SectionExtras(
            summary = { SectionSummary(text = newsSummary(state = state)) },
            headerActions = { RefreshButton(refreshing = state.refreshing, onRefresh = actions.onRefresh) },
        ),
    ) {
        if (state.loading) {
            LoadingContent()
        } else {
            NewsContent(state = state, actions = actions)
        }
    }
}

@Composable
private fun newsSummary(state: NewsUiState): String {
    val articleCount = state.articles.size
    return when {
        state.loading -> stringResource(R.string.news_loading)
        !state.hasEnabledSources -> stringResource(R.string.news_no_sources)
        articleCount == 0 -> stringResource(R.string.news_empty)
        else -> pluralStringResource(
            id = R.plurals.news_summary_articles,
            count = articleCount,
            articleCount,
        )
    }
}

@Composable
private fun NewsContent(state: NewsUiState, actions: NewsActions) {
    CategoryChips(selected = state.selectedCategory, onSelect = actions.onSelectCategory)
    Spacer(modifier = Modifier.height(height = 12.dp))
    when {
        !state.hasEnabledSources -> EmptyState(
            icon = Icons.Filled.Info,
            message = stringResource(R.string.news_no_sources),
        )
        state.articles.isEmpty() -> EmptyState(
            icon = Icons.Filled.List,
            message = stringResource(R.string.news_empty),
            actionLabel = stringResource(R.string.news_empty_action),
            onAction = actions.onRefresh,
        )
        else -> state.articles.forEach { article ->
            ArticleItem(article = article)
            Spacer(modifier = Modifier.height(height = 12.dp))
        }
    }
    if (state.failure == null) {
        FreshnessSignal(
            label = state.freshness?.let { freshness -> stringResource(freshness.labelRes()) },
            tone = state.freshness?.tone() ?: FreshnessTone.NEUTRAL,
            timestamp = state.updatedAtLabel,
        )
    }
    state.failure?.let { failure ->
        ErrorBanner(message = stringResource(failure.messageRes()), onRetry = actions.onRefresh)
    }
    if (state.visibleSources.isNotEmpty()) {
        Spacer(modifier = Modifier.height(height = 12.dp))
        SourceSettings(sources = state.visibleSources, onToggle = actions.onToggleSource)
    }
}

@Composable
private fun RefreshButton(refreshing: Boolean, onRefresh: () -> Unit) {
    TextButton(onClick = onRefresh, enabled = !refreshing) {
        Text(
            text = stringResource(if (refreshing) R.string.news_refreshing else R.string.news_refresh),
        )
    }
}

@Composable
private fun LoadingContent() {
    Column {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(height = 8.dp))
        Notice(text = stringResource(R.string.news_loading))
    }
}

@Composable
private fun CategoryChips(selected: NewsCategory, onSelect: (NewsCategory) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        NewsCategory.entries.forEach { category ->
            FilterChip(
                selected = category == selected,
                onClick = { onSelect(category) },
                label = { Text(text = stringResource(categoryLabel(category))) },
            )
        }
    }
}

@Composable
private fun ArticleItem(article: NewsArticleUi) {
    val uriHandler = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = article.title, style = MaterialTheme.typography.titleSmall)
        val meta = listOfNotNull(article.sourceName, article.publishedAtLabel).joinToString(separator = " · ")
        if (meta.isNotEmpty()) {
            Text(text = meta, style = MaterialTheme.typography.labelSmall)
        }
        if (article.summary.isNotBlank()) {
            Text(text = article.summary, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { uriHandler.openUri(article.link) }) {
            Text(text = stringResource(R.string.news_read_more))
        }
    }
}

@Composable
private fun SourceSettings(sources: List<NewsSourceUi>, onToggle: (String, Boolean) -> Unit) {
    Text(text = stringResource(R.string.news_sources), style = MaterialTheme.typography.titleSmall)
    sources.forEach { source ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = source.name,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Switch(checked = source.enabled, onCheckedChange = { enabled -> onToggle(source.id, enabled) })
        }
    }
}

private fun categoryLabel(category: NewsCategory): Int = when (category) {
    NewsCategory.TECHNOLOGY -> R.string.news_category_technology
    NewsCategory.ECONOMY -> R.string.news_category_economy
    NewsCategory.BRAZIL -> R.string.news_category_brazil
    NewsCategory.WORLD -> R.string.news_category_world
}

@Preview(name = "News")
@Composable
internal fun NewsScreenPreview() {
    PDashTheme {
        NewsScreen(
            state = NewsUiState(
                loading = false,
                selectedCategory = NewsCategory.TECHNOLOGY,
                articles = listOf(
                    NewsArticleUi(
                        id = "1",
                        title = "Nova versão do Android chega ao mercado",
                        summary = "Resumo curto da notícia de tecnologia.",
                        link = "https://example.com/noticia",
                        sourceName = "G1 Tecnologia",
                        publishedAtLabel = "01/03 11:30",
                    ),
                ),
                sources = listOf(
                    NewsSourceUi("g1_tecnologia", "G1 Tecnologia", NewsCategory.TECHNOLOGY, enabled = true),
                    NewsSourceUi("tecmundo", "TecMundo", NewsCategory.TECHNOLOGY, enabled = false),
                ),
                freshness = NewsFreshness.STALE,
                updatedAtLabel = "01/03 11:45",
                hasEnabledSources = true,
                refreshing = false,
                failure = null,
            ),
            actions = NewsActions(onRefresh = {}, onSelectCategory = {}, onToggleSource = { _, _ -> }),
        )
    }
}
