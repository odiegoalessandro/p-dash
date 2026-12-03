package dev.personaldashboard.feature.youtube

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.ActiveAccountStore
import dev.personaldashboard.core.model.YouTubeVideo
import dev.personaldashboard.core.youtube.IntegrationsResult
import dev.personaldashboard.core.youtube.YouTubeFailure
import dev.personaldashboard.core.youtube.YouTubeRepository
import dev.personaldashboard.core.youtube.freshness
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private const val PT_BR_LANGUAGE_TAG = "pt-BR"
private const val WATCH_URL = "https://www.youtube.com/watch?v="
private val PUBLISHED_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.forLanguageTag(PT_BR_LANGUAGE_TAG))

/**
 * Combines the Room-backed upload cache with the local channel filter and the
 * in-flight refresh. The account id arrives through navigation state; the
 * dashboard slot has none, so it falls back to the persisted active account.
 * Without an account the section renders a "connect your account" state and
 * never touches the cache.
 */
@HiltViewModel
class YouTubeViewModel @Inject constructor(
    private val repository: YouTubeRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle,
    accountStore: ActiveAccountStore,
) : ViewModel() {
    private val accountId: String? =
        savedStateHandle[ACCOUNT_ID_KEY] ?: accountStore.load()?.subject
    private val selectedChannelId = MutableStateFlow<String?>(null)
    private val refreshState = MutableStateFlow(RefreshState())

    private val videos: Flow<List<YouTubeVideo>> = accountId
        ?.let { id -> repository.observeRecentVideos(id) }
        ?: flowOf(emptyList())

    val uiState: StateFlow<YouTubeUiState> = combine(
        videos,
        selectedChannelId,
        refreshState,
    ) { cached, selected, refresh -> buildState(cached, selected, refresh) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = YouTubeUiState(hasAccount = accountId != null),
        )

    init {
        if (accountId != null) refresh()
    }

    fun refresh() {
        val account = accountId ?: return
        if (refreshState.value.refreshing) return
        refreshState.value = RefreshState(refreshing = true)
        viewModelScope.launch {
            val failure = runCatching { repository.refresh(account) }.fold(
                onSuccess = { result -> (result as? IntegrationsResult.Failure)?.failure?.toUiFailure() },
                onFailure = { YouTubeUiFailure.REFRESH_FAILED },
            )
            refreshState.value = RefreshState(refreshing = false, failure = failure)
        }
    }

    fun selectChannel(channelId: String?) {
        selectedChannelId.value = channelId
    }

    private fun buildState(
        videos: List<YouTubeVideo>,
        selected: String?,
        refresh: RefreshState,
    ): YouTubeUiState {
        val now = clock.instant()
        val options = videos
            .distinctBy { it.channelId }
            .map { video -> YouTubeChannelOptionUi(video.channelId, video.channelTitle) }
        val effectiveSelected = selected?.takeIf { candidate ->
            videos.any { it.channelId == candidate }
        }
        val visible = videos
            .filter { effectiveSelected == null || it.channelId == effectiveSelected }
            .map { it.toUi() }
        val groups = visible
            .groupBy { it.channelId }
            .map { (channelId, items) ->
                YouTubeChannelGroupUi(
                    channelId = channelId,
                    channelTitle = items.first().channelTitle,
                    videos = items,
                )
            }
        return YouTubeUiState(
            loading = false,
            hasAccount = accountId != null,
            videos = visible,
            groups = groups,
            channels = options,
            selectedChannelId = effectiveSelected,
            refreshing = refresh.refreshing,
            freshness = if (videos.isEmpty()) null else videos.freshness(now),
            updatedAtLabel = videos.maxOfOrNull { it.fetchedAt }?.let { formatTime(it) },
            failure = refresh.failure,
        )
    }

    private fun YouTubeVideo.toUi(): YouTubeVideoUi = YouTubeVideoUi(
        videoId = videoId,
        channelId = channelId,
        channelTitle = channelTitle,
        title = title,
        publishedAtLabel = formatTime(publishedAt),
        thumbnailUrl = thumbnailUrl,
        watchUrl = WATCH_URL + videoId,
    )

    private fun formatTime(instant: Instant): String =
        PUBLISHED_FORMATTER.format(instant.atZone(clock.zone))

    private fun YouTubeFailure.toUiFailure(): YouTubeUiFailure = when (this) {
        YouTubeFailure.NetworkUnavailable -> YouTubeUiFailure.OFFLINE
        is YouTubeFailure.RateLimited -> YouTubeUiFailure.RATE_LIMITED
        YouTubeFailure.QuotaExceeded -> YouTubeUiFailure.QUOTA_EXCEEDED
        YouTubeFailure.Unauthorized,
        YouTubeFailure.Forbidden -> YouTubeUiFailure.UNAUTHORIZED
        YouTubeFailure.NotFound,
        is YouTubeFailure.ServerError,
        YouTubeFailure.MalformedResponse,
        is YouTubeFailure.Unexpected -> YouTubeUiFailure.REFRESH_FAILED
    }

    private data class RefreshState(
        val refreshing: Boolean = false,
        val failure: YouTubeUiFailure? = null,
    )

    companion object {
        /** Navigation argument carrying the authenticated account subject. */
        const val ACCOUNT_ID_KEY = "accountId"
    }
}
