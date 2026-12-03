package dev.personaldashboard.feature.youtube

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.EmptyState
import dev.personaldashboard.core.designsystem.components.ErrorBanner
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.youtube.YouTubeFreshness

/**
 * YouTube dashboard section. Everything renders from [YouTubeUiState], so a failed
 * refresh or an expired quota keeps the last cached uploads visible and only adds a
 * notice. Playback always opens on YouTube; only metadata is cached.
 */
@Composable
fun YouTubeScreen(
    state: YouTubeUiState,
    actions: YouTubeActions,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
) {
    DashboardSectionCard(
        title = stringResource(R.string.youtube_title),
        modifier = modifier,
        hostActions = hostActions,
        extras = SectionExtras(
            summary = { SectionSummary(text = YouTubeSummary.text(state = state)) },
            headerActions = {
                TextButton(onClick = actions.onRefresh, enabled = !state.refreshing) {
                    Text(
                        text = stringResource(
                            if (state.refreshing) {
                                R.string.youtube_refreshing
                            } else {
                                R.string.youtube_refresh
                            },
                        ),
                    )
                }
            },
        ),
    ) {
        when {
            !state.hasAccount -> NoAccountContent()
            state.loading -> LoadingContent()
            else -> CachedContent(state = state, actions = actions)
        }
        state.failure?.let { failure ->
            ErrorBanner(message = stringResource(failure.messageRes()), onRetry = actions.onRefresh)
        }
        Text(
            text = stringResource(R.string.youtube_attribution),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun NoAccountContent() {
    EmptyState(
        icon = Icons.Filled.AccountCircle,
        message = stringResource(R.string.youtube_no_account),
    )
}

@Composable
private fun LoadingContent() {
    Column {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(
            text = stringResource(R.string.youtube_loading),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun CachedContent(state: YouTubeUiState, actions: YouTubeActions) {
    if (state.channels.isNotEmpty()) {
        ChannelFilter(state = state, onSelectChannel = actions.onSelectChannel)
    }
    if (state.isEmpty) {
        EmptyState(
            icon = Icons.Filled.PlayArrow,
            message = stringResource(R.string.youtube_empty),
            actionLabel = stringResource(R.string.youtube_empty_action),
            onAction = actions.onRefresh,
        )
    } else {
        CacheStatus(state = state)
        state.groups.forEach { group -> ChannelGroup(group = group) }
    }
}

@Composable
private fun ChannelFilter(state: YouTubeUiState, onSelectChannel: (String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        FilterChip(
            selected = state.selectedChannelId == null,
            onClick = { onSelectChannel(null) },
            label = { Text(text = stringResource(R.string.youtube_filter_all)) },
        )
        state.channels.forEach { channel ->
            FilterChip(
                selected = state.selectedChannelId == channel.channelId,
                onClick = { onSelectChannel(channel.channelId) },
                label = {
                    Text(
                        text = channel.channelTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun CacheStatus(state: YouTubeUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        state.freshness?.let { freshness -> FreshnessBadge(freshness = freshness) }
        state.updatedAtLabel?.let { label ->
            Text(
                text = stringResource(R.string.youtube_updated_at, label),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun FreshnessBadge(freshness: YouTubeFreshness) {
    val label = when (freshness) {
        YouTubeFreshness.EMPTY -> R.string.youtube_freshness_empty
        YouTubeFreshness.FRESH -> R.string.youtube_freshness_fresh
        YouTubeFreshness.STALE -> R.string.youtube_freshness_stale
        YouTubeFreshness.EXPIRED -> R.string.youtube_freshness_expired
    }
    val color = when (freshness) {
        YouTubeFreshness.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        YouTubeFreshness.FRESH -> MaterialTheme.colorScheme.primary
        YouTubeFreshness.STALE -> MaterialTheme.colorScheme.tertiary
        YouTubeFreshness.EXPIRED -> MaterialTheme.colorScheme.error
    }
    Text(
        text = stringResource(label),
        color = color,
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun ChannelGroup(group: YouTubeChannelGroupUi) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = group.channelTitle,
            style = MaterialTheme.typography.titleSmall,
        )
        group.videos.forEach { video -> VideoRow(video = video) }
    }
}

@Composable
private fun VideoRow(video: YouTubeVideoUi) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { uriHandler.openUri(video.watchUrl) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 96.dp, height = 54.dp)
                .clip(shape = MaterialTheme.shapes.small),
        )
        Spacer(modifier = Modifier.width(width = 12.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = video.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = video.publishedAtLabel,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun YouTubeUiFailure.messageRes(): Int = when (this) {
    YouTubeUiFailure.OFFLINE -> R.string.youtube_offline
    YouTubeUiFailure.RATE_LIMITED -> R.string.youtube_rate_limited
    YouTubeUiFailure.QUOTA_EXCEEDED -> R.string.youtube_quota_exceeded
    YouTubeUiFailure.UNAUTHORIZED -> R.string.youtube_unauthorized
    YouTubeUiFailure.REFRESH_FAILED -> R.string.youtube_refresh_failed
}
