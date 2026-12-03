package dev.personaldashboard.feature.news

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.news.model.NewsFreshness

@Composable
internal fun Notice(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun FreshnessBadge(freshness: NewsFreshness) {
    val label = when (freshness) {
        NewsFreshness.FRESH -> R.string.news_freshness_fresh
        NewsFreshness.STALE -> R.string.news_freshness_stale
        NewsFreshness.EXPIRED -> R.string.news_freshness_expired
    }
    val color = when (freshness) {
        NewsFreshness.FRESH -> MaterialTheme.colorScheme.primary
        NewsFreshness.STALE -> MaterialTheme.colorScheme.tertiary
        NewsFreshness.EXPIRED -> MaterialTheme.colorScheme.error
    }
    Text(text = stringResource(label), color = color, style = MaterialTheme.typography.labelSmall)
}

@Composable
internal fun FailureNotice(failure: NewsUiFailure) {
    val message = when (failure) {
        NewsUiFailure.OFFLINE -> R.string.news_refresh_offline
        NewsUiFailure.RATE_LIMITED -> R.string.news_refresh_rate_limited
        NewsUiFailure.REFRESH_FAILED -> R.string.news_refresh_failed
    }
    Text(
        text = stringResource(message),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}
