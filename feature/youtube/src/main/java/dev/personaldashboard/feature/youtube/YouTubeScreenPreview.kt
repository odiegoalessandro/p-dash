package dev.personaldashboard.feature.youtube

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.youtube.YouTubeFreshness

@Preview(name = "YouTube")
@Composable
internal fun YouTubeScreenPreview() {
    val video = YouTubeVideoUi(
        videoId = "abc123",
        channelId = "channel-1",
        channelTitle = "Canal Exemplo",
        title = "Um vídeo de exemplo",
        publishedAtLabel = "02/12 09:00",
        thumbnailUrl = null,
        watchUrl = "https://www.youtube.com/watch?v=abc123",
    )
    PDashTheme {
        YouTubeScreen(
            state = YouTubeUiState(
                loading = false,
                hasAccount = true,
                videos = listOf(video),
                groups = listOf(
                    YouTubeChannelGroupUi(
                        channelId = "channel-1",
                        channelTitle = "Canal Exemplo",
                        videos = listOf(video),
                    ),
                ),
                channels = listOf(YouTubeChannelOptionUi("channel-1", "Canal Exemplo")),
                selectedChannelId = null,
                refreshing = false,
                freshness = YouTubeFreshness.STALE,
                updatedAtLabel = "02/12 09:00",
            ),
            actions = YouTubeActions(onRefresh = {}, onSelectChannel = {}),
        )
    }
}
