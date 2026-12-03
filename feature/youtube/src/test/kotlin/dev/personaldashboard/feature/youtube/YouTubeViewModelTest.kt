package dev.personaldashboard.feature.youtube

import androidx.lifecycle.SavedStateHandle
import dev.personaldashboard.core.authentication.ActiveAccountStore
import dev.personaldashboard.core.authentication.GoogleAccount
import dev.personaldashboard.core.model.YouTubeChannel
import dev.personaldashboard.core.model.YouTubeVideo
import dev.personaldashboard.core.youtube.IntegrationsResult
import dev.personaldashboard.core.youtube.YouTubeFailure
import dev.personaldashboard.core.youtube.YouTubeFreshness
import dev.personaldashboard.core.youtube.YouTubeRefreshSummary
import dev.personaldashboard.core.youtube.YouTubeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
internal class YouTubeViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun withoutAnAccountShowsTheConnectStateAndSkipsTheCache() {
        val repository = FakeYouTubeRepository()

        val state = viewModel(repository, accountId = null).uiState.value

        assertFalse(state.hasAccount)
        assertFalse(state.loading)
        assertFalse(state.isEmpty)
        assertEquals(0, repository.refreshCount)
        assertNull(repository.observedAccountId)
    }

    @Test
    fun groupsCachedVideosByChannelWithSourceLabelsAndYouTubeLinks() {
        val repository = FakeYouTubeRepository(
            videos = listOf(
                video(id = "v2", channelId = "a", channelTitle = "Canal A", title = "Novo"),
                video(
                    id = "v1",
                    channelId = "a",
                    channelTitle = "Canal A",
                    title = "Antigo",
                    publishedAt = NOW.minusSeconds(3_600),
                ),
                video(id = "v3", channelId = "b", channelTitle = "Canal B", title = "Outro"),
            ),
        )

        val state = viewModel(repository).uiState.value

        assertTrue(state.hasAccount)
        assertFalse(state.isEmpty)
        assertEquals(listOf("Canal A", "Canal B"), state.groups.map { it.channelTitle })
        assertEquals(listOf("v2", "v1"), state.groups[0].videos.map { it.videoId })
        assertEquals("Canal A", state.videos[0].channelTitle)
        assertEquals("https://www.youtube.com/watch?v=v2", state.videos[0].watchUrl)
        assertEquals("02/12 12:00", state.videos[0].publishedAtLabel)
        assertEquals(2, state.channels.size)
        assertEquals("02/12 12:00", state.updatedAtLabel)
        assertEquals(YouTubeFreshness.FRESH, state.freshness)
    }

    @Test
    fun selectingAChannelFiltersTheGroupsAndClearingRestoresThem() {
        val repository = FakeYouTubeRepository(
            videos = listOf(
                video(id = "v1", channelId = "a", channelTitle = "Canal A"),
                video(id = "v2", channelId = "b", channelTitle = "Canal B"),
            ),
        )
        val viewModel = viewModel(repository)

        viewModel.selectChannel("b")

        val filtered = viewModel.uiState.value
        assertEquals("b", filtered.selectedChannelId)
        assertEquals(listOf("b"), filtered.groups.map { it.channelId })
        assertTrue(filtered.videos.all { it.channelId == "b" })

        viewModel.selectChannel(null)

        assertEquals(2, viewModel.uiState.value.groups.size)
        assertNull(viewModel.uiState.value.selectedChannelId)
    }

    @Test
    fun selectingAChannelThatVanishedFallsBackToTheFullFeed() {
        val repository = FakeYouTubeRepository(
            videos = listOf(video(id = "v1", channelId = "a", channelTitle = "Canal A")),
        )
        val viewModel = viewModel(repository)

        viewModel.selectChannel("missing")

        val state = viewModel.uiState.value
        assertNull(state.selectedChannelId)
        assertEquals(1, state.videos.size)
    }

    @Test
    fun marksAgedCacheAsStaleOrExpired() {
        val repository = FakeYouTubeRepository(videos = listOf(video(id = "v1", channelId = "a")))

        val stale = viewModel(repository, clock = fixedClock(NOW.plus(Duration.ofHours(7)))).uiState.value
        val expired = viewModel(repository, clock = fixedClock(NOW.plus(Duration.ofDays(8)))).uiState.value

        assertEquals(YouTubeFreshness.STALE, stale.freshness)
        assertEquals(YouTubeFreshness.EXPIRED, expired.freshness)
    }

    @Test
    fun quotaFailureKeepsCachedVideosAndExposesTheActionableState() {
        val repository = FakeYouTubeRepository(
            videos = listOf(video(id = "v1", channelId = "a")),
            result = IntegrationsResult.Failure(YouTubeFailure.QuotaExceeded),
        )

        val state = viewModel(repository).uiState.value

        assertTrue(state.quotaExceeded)
        assertEquals(YouTubeUiFailure.QUOTA_EXCEEDED, state.failure)
        assertFalse(state.refreshing)
        assertEquals(1, state.videos.size)
    }

    @Test
    fun mapsEachTypedFailureToItsUiState() {
        val cases = mapOf(
            YouTubeFailure.NetworkUnavailable to YouTubeUiFailure.OFFLINE,
            YouTubeFailure.RateLimited() to YouTubeUiFailure.RATE_LIMITED,
            YouTubeFailure.QuotaExceeded to YouTubeUiFailure.QUOTA_EXCEEDED,
            YouTubeFailure.Unauthorized to YouTubeUiFailure.UNAUTHORIZED,
            YouTubeFailure.Forbidden to YouTubeUiFailure.UNAUTHORIZED,
            YouTubeFailure.ServerError(statusCode = 500) to YouTubeUiFailure.REFRESH_FAILED,
            YouTubeFailure.MalformedResponse to YouTubeUiFailure.REFRESH_FAILED,
            YouTubeFailure.NotFound to YouTubeUiFailure.REFRESH_FAILED,
            YouTubeFailure.Unexpected(statusCode = null) to YouTubeUiFailure.REFRESH_FAILED,
        )

        cases.forEach { (failure, expected) ->
            val repository = FakeYouTubeRepository(result = IntegrationsResult.Failure(failure))
            assertEquals(expected, viewModel(repository).uiState.value.failure)
        }
    }

    @Test
    fun refreshesOnInitAndWhenAsked() {
        val repository = FakeYouTubeRepository()
        val viewModel = viewModel(repository)

        assertEquals(1, repository.refreshCount)

        viewModel.refresh()

        assertEquals(2, repository.refreshCount)
    }

    @Test
    fun unexpectedRefreshExceptionBecomesRefreshFailed() {
        val repository = FakeYouTubeRepository(throwOnRefresh = true)

        val state = viewModel(repository).uiState.value

        assertEquals(YouTubeUiFailure.REFRESH_FAILED, state.failure)
        assertFalse(state.refreshing)
    }

    @Test
    fun observesTheCacheForTheAccountFromNavigationState() {
        val repository = FakeYouTubeRepository()

        viewModel(repository, accountId = ACCOUNT)

        assertEquals(ACCOUNT, repository.observedAccountId)
    }

    @Test
    fun fallsBackToThePersistedAccountWhenNavigationStateIsMissing() {
        val repository = FakeYouTubeRepository()

        val state = viewModel(repository, accountId = null, storedAccount = ACCOUNT).uiState.value

        assertTrue(state.hasAccount)
        assertEquals(ACCOUNT, repository.observedAccountId)
    }

    private fun viewModel(
        repository: YouTubeRepository,
        accountId: String? = ACCOUNT,
        clock: Clock = fixedClock(),
        storedAccount: String? = null,
    ): YouTubeViewModel {
        val handle = accountId
            ?.let { id -> SavedStateHandle(mapOf(YouTubeViewModel.ACCOUNT_ID_KEY to id)) }
            ?: SavedStateHandle()
        return YouTubeViewModel(repository, clock, handle, FakeActiveAccountStore(storedAccount))
    }

    private fun fixedClock(now: Instant = NOW): Clock = Clock.fixed(now, ZoneOffset.UTC)

    private fun video(
        id: String,
        channelId: String,
        channelTitle: String = "Canal",
        title: String = "Vídeo",
        publishedAt: Instant = NOW,
    ): YouTubeVideo = YouTubeVideo(
        accountId = ACCOUNT,
        videoId = id,
        channelId = channelId,
        channelTitle = channelTitle,
        title = title,
        publishedAt = publishedAt,
        fetchedAt = publishedAt,
    )

    private class FakeYouTubeRepository(
        videos: List<YouTubeVideo> = emptyList(),
        private val result: IntegrationsResult<YouTubeRefreshSummary> = IntegrationsResult.Success(
            YouTubeRefreshSummary(
                channelCount = 0,
                videoCount = 0,
                refreshedAt = Instant.EPOCH,
                usedCachedChannels = false,
            ),
        ),
        private val throwOnRefresh: Boolean = false,
    ) : YouTubeRepository {
        private val videos = MutableStateFlow(videos)

        var refreshCount: Int = 0
            private set

        var observedAccountId: String? = null
            private set

        override fun observeChannels(accountId: String): Flow<List<YouTubeChannel>> =
            flowOf(emptyList())

        override fun observeRecentVideos(
            accountId: String,
            limit: Int,
        ): Flow<List<YouTubeVideo>> {
            observedAccountId = accountId
            return videos
        }

        override suspend fun refresh(accountId: String): IntegrationsResult<YouTubeRefreshSummary> {
            refreshCount++
            if (throwOnRefresh) error("refresh failed")
            return result
        }
    }

    private class FakeActiveAccountStore(private val subject: String?) : ActiveAccountStore {
        override fun load(): GoogleAccount? = subject?.let { GoogleAccount(subject = it) }

        override fun save(account: GoogleAccount) = Unit

        override fun clear() = Unit
    }

    private companion object {
        const val ACCOUNT = "account-1"
        val NOW: Instant = Instant.parse("2026-12-02T12:00:00Z")
    }
}
