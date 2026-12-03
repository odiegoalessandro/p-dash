package dev.personaldashboard.feature.youtube

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * Builds the one-line summary a collapsed YouTube card shows. Kept out of
 * `YouTubeScreen.kt` so that screen's function count stays within the Detekt
 * threshold as more sections gain summaries.
 */
internal object YouTubeSummary {

    @Composable
    fun text(state: YouTubeUiState): String {
        val videoCount = state.videos.size
        return when {
            state.loading -> stringResource(R.string.youtube_loading)
            !state.hasAccount -> stringResource(R.string.youtube_no_account)
            videoCount == 0 -> stringResource(R.string.youtube_empty)
            else -> pluralStringResource(
                id = R.plurals.youtube_summary_videos,
                count = videoCount,
                videoCount,
            )
        }
    }
}
