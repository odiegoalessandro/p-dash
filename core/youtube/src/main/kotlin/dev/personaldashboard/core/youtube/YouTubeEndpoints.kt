package dev.personaldashboard.core.youtube

/** Fixed endpoint parameters for the YouTube Data API v3 calls we use. */
internal object YouTubeEndpoints {
    const val BASE_URL = "https://www.googleapis.com/"

    const val SUBSCRIPTIONS_PATH = "youtube/v3/subscriptions"
    const val CHANNELS_PATH = "youtube/v3/channels"
    const val PLAYLIST_ITEMS_PATH = "youtube/v3/playlistItems"

    const val SUBSCRIPTIONS_PART = "snippet"
    const val CHANNELS_PART = "contentDetails"
    const val PLAYLIST_ITEMS_PART = "snippet,contentDetails"

    const val SUBSCRIPTIONS_PAGE_SIZE = 50
    const val CHANNELS_BATCH_SIZE = 50
    const val PLAYLIST_PAGE_SIZE = 10

    /** Stop paginating subscriptions so one refresh cannot exhaust the quota. */
    const val MAX_SUBSCRIPTION_PAGES = 4
    const val MAX_CHANNEL_COUNT = 200

    const val MAX_VIDEO_COUNT = YouTubeRepository.DEFAULT_VIDEO_LIMIT
    const val CACHE_TTL_DAYS = 7L
    const val VIDEO_RETENTION_DAYS = 7L
}
