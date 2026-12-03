package dev.personaldashboard.feature.news

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.personaldashboard.core.designsystem.components.FreshnessTone
import dev.personaldashboard.core.news.model.NewsFreshness

@Composable
internal fun Notice(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium)
}

internal fun NewsFreshness.labelRes(): Int = when (this) {
    NewsFreshness.FRESH -> R.string.news_freshness_fresh
    NewsFreshness.STALE -> R.string.news_freshness_stale
    NewsFreshness.EXPIRED -> R.string.news_freshness_expired
}

internal fun NewsFreshness.tone(): FreshnessTone = when (this) {
    NewsFreshness.FRESH -> FreshnessTone.POSITIVE
    NewsFreshness.STALE -> FreshnessTone.WARNING
    NewsFreshness.EXPIRED -> FreshnessTone.NEGATIVE
}

internal fun NewsUiFailure.messageRes(): Int = when (this) {
    NewsUiFailure.OFFLINE -> R.string.news_refresh_offline
    NewsUiFailure.RATE_LIMITED -> R.string.news_refresh_rate_limited
    NewsUiFailure.REFRESH_FAILED -> R.string.news_refresh_failed
}
