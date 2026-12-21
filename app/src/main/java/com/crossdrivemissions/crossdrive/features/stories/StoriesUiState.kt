package com.crossdrivemissions.crossdrive.features.stories

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Story
import com.crossdrivemissions.crossdrive.models.StoryKind
import com.crossdrivemissions.crossdrive.models.StoryMedia
import com.crossdrivemissions.crossdrive.models.StoryMediaKind
import com.crossdrivemissions.crossdrive.models.StoryNextTrip
import com.crossdrivemissions.crossdrive.networking.StoriesApi
import java.time.Instant

@Immutable
data class StoriesUiState(
    val loadState: LoadState<List<Story>> = LoadState.Loading,
)

@Immutable
data class StoryDetailUiState(
    val loadState: LoadState<Story> = LoadState.Loading,
    val isUnavailable: Boolean = false,
)

object StoriesSampleData {
    private fun photo(
        id: Int,
        width: Int = 800,
    ): String = "https://images.pexels.com/photos/$id/pexels-photo-$id.jpeg?auto=compress&w=$width"

    private val behiaFilm =
        StoryMedia(
            id = "behia-film",
            kind = StoryMediaKind.Video,
            url = "https://www.facebook.com/profile.php?id=61555548324105",
            thumbnailUrl = photo(1_739_842, width = 900),
            caption = "Behia short film",
        )

    private val behiaPhotos: List<StoryMedia> =
        listOf(
            StoryMedia(
                id = "b1",
                kind = StoryMediaKind.Photo,
                url = photo(1_739_842, width = 900),
                caption = "Kids at VBS in the chapel yard",
            ),
            StoryMedia(
                id = "b2",
                kind = StoryMediaKind.Photo,
                url = photo(23_499_309, width = 900),
                caption = "Reading the Bible together",
            ),
            StoryMedia(
                id = "b3",
                kind = StoryMediaKind.Photo,
                url = photo(13_011_294, width = 900),
                caption = "Sharing a meal with the families",
            ),
            StoryMedia(
                id = "b4",
                kind = StoryMediaKind.Photo,
                url = photo(13_040_204, width = 900),
                caption = "Families we visit",
            ),
        )

    val guestStories: List<Story> =
        listOf(
            Story(
                id = "behia-2025",
                kind = StoryKind.Trip,
                title = "Kwento ng Behia",
                summary =
                    "A weekend on Bagatao: songs in the chapel yard, meals with the families, " +
                        "and a film the kids made themselves.",
                byline = "The CrossDrive team, from the last trip to Behia",
                publishedAt = Instant.parse("2026-11-20T08:00:00Z"),
                paragraphs =
                    listOf(
                        "We left Magallanes before sunrise. By mid-morning the chapel yard was full " +
                            "of kids learning songs, and the families had started cooking for everyone.",
                        "After lunch we sat with the families and listened. The older kids showed us " +
                            "around the island and told us what they hope for.",
                        "On the last night the kids showed the film they made. Everyone stayed to " +
                            "watch it twice.",
                    ),
                quote = "Salamat, Behia.",
                quoteCaption = "The last line of the film the kids made",
                filmCredit = "Made by the youth of Behia.",
                media = behiaPhotos + behiaFilm,
                nextTrip =
                    StoryNextTrip(
                        eventId = "behia",
                        title = "Behia Mission Trip",
                        dateRangeLabel = "Dec 12 to 14",
                        heroImageUrl = photo(23_499_309, width = 600),
                    ),
            ),
            Story(
                id = "behia-film-story",
                kind = StoryKind.Trip,
                title = "The film from Behia",
                summary = "Made by the youth of Behia.",
                byline = "The CrossDrive team, from the last trip to Behia",
                publishedAt = Instant.parse("2026-11-19T08:00:00Z"),
                paragraphs =
                    listOf(
                        "The youth of Behia filmed their own weekend on Bagatao Island, from morning " +
                            "songs in the chapel yard to meals shared with their families.",
                        "Watch the finished film below and browse the behind-the-scenes photos from " +
                            "the trip.",
                    ),
                filmCredit = "Made by the youth of Behia.",
                media = behiaPhotos + behiaFilm,
            ),
            Story(
                id = "behia-photos",
                kind = StoryKind.Trip,
                title = "A day with the kids of Bagatao",
                summary = "Shared with the families' consent",
                byline = "The CrossDrive team, from Bagatao Island",
                publishedAt = Instant.parse("2026-11-18T08:00:00Z"),
                paragraphs =
                    listOf(
                        "The kids met us at the shore and walked us to the chapel. They sang the " +
                            "songs they learned last year and taught us two new ones.",
                        "In the afternoon we played games and read Bible stories under the trees. " +
                            "The parents asked us to come back before the school year starts.",
                    ),
                filmCredit = "Made by the youth of Behia.",
                media = behiaPhotos + behiaFilm,
            ),
            Story(
                id = "conference",
                kind = StoryKind.Conference,
                title = "Crossdrive Missions Conference",
                summary = "What we heard and brought back.",
                byline = "CrossDrive Missions team",
                publishedAt = Instant.parse("2026-10-02T08:00:00Z"),
                paragraphs =
                    listOf(
                        "Two days of talks from missionaries who serve in the islands. We heard how " +
                            "the churches there started and what they need most this year.",
                        "On the last day each team shared one thing to bring home. Most chose to " +
                            "pray every week for one island and to visit it before the year ends.",
                    ),
                media =
                    listOf(
                        StoryMedia(
                            id = "c1",
                            kind = StoryMediaKind.Photo,
                            url = photo(16_934_870, width = 900),
                            caption = "Session with local church leaders",
                        ),
                        StoryMedia(
                            id = "c2",
                            kind = StoryMediaKind.Photo,
                            url = photo(38_186_695, width = 900),
                            caption = "Shared meal between talks",
                        ),
                        StoryMedia(
                            id = "c3",
                            kind = StoryMediaKind.Photo,
                            url = photo(13_011_294, width = 900),
                            caption = "Praying for the islands",
                        ),
                    ),
            ),
            Story(
                id = "camp-story",
                kind = StoryKind.Camp,
                title = "Young Missionaries Camp",
                summary = "Three days of worship, teaching and games.",
                byline = "CrossDrive Missions team",
                publishedAt = Instant.parse("2026-03-01T08:00:00Z"),
                paragraphs =
                    listOf(
                        "Three days of worship, teaching and games for the youth of four churches. " +
                            "Every morning started with songs, then a short talk and small groups.",
                        "In the afternoons the campers played games by the beach and helped cook " +
                            "dinner. On the last night many of them shared what God had shown them.",
                    ),
                media =
                    listOf(
                        StoryMedia(
                            id = "y1",
                            kind = StoryMediaKind.Photo,
                            url = photo(33_714_873, width = 900),
                            caption = "Young Missionaries Camp",
                        ),
                    ),
            ),
        )

    fun storyFor(storyId: String): Story? = guestStories.firstOrNull { it.id == storyId }
}

@Composable
fun StoriesRouteHost(
    storiesApi: StoriesApi,
    isOffline: Boolean,
    resetToken: Int,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    onSeeNextTrip: () -> Unit,
    onOpenStory: (String) -> Unit,
) {
    val storiesViewModel: StoriesViewModel =
        viewModel(
            key = "stories_$resetToken",
            factory = StoriesViewModel.factory(storiesApi, dispatchers),
        )
    val state by storiesViewModel.uiState.collectAsStateWithLifecycle()
    var wasOffline by remember(storiesViewModel) { mutableStateOf(isOffline) }

    LaunchedEffect(storiesViewModel) { storiesViewModel.load() }
    LaunchedEffect(storiesViewModel, isOffline) {
        if (wasOffline && !isOffline) {
            storiesViewModel.onConnectionRestored()
        }
        wasOffline = isOffline
    }

    StoriesScreen(
        state = state,
        onBack = onBack,
        onRetry = { storiesViewModel.load(forceReload = true) },
        onSeeNextTrip = onSeeNextTrip,
        onStoryClick = { story -> onOpenStory(story.id) },
    )
}

@Composable
fun StoryDetailRouteHost(
    storyId: String,
    storiesApi: StoriesApi,
    isOffline: Boolean,
    resetToken: Int,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    onOpenPhotoViewer: (String, Int) -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenFilm: (String, () -> Unit) -> Unit,
) {
    val detailViewModel: StoryDetailViewModel =
        viewModel(
            key = "story_detail_${storyId}_$resetToken",
            factory = StoryDetailViewModel.factory(storyId, storiesApi, dispatchers),
        )
    val state by detailViewModel.uiState.collectAsStateWithLifecycle()
    var wasOffline by remember(detailViewModel) { mutableStateOf(isOffline) }
    var toastMessage by remember(storyId) { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.story_toast_no_browser)

    LaunchedEffect(detailViewModel) { detailViewModel.load() }
    LaunchedEffect(detailViewModel, isOffline) {
        if (wasOffline && !isOffline) {
            detailViewModel.onConnectionRestored()
        }
        wasOffline = isOffline
    }

    StoryDetailScreen(
        state = state,
        isOffline = isOffline,
        onBack = onBack,
        onRetry = { detailViewModel.load(forceReload = true) },
        onWatchFilm = { url -> onOpenFilm(url) { toastMessage = noBrowserMessage } },
        onOpenPhoto = { index -> onOpenPhotoViewer(storyId, index) },
        onOpenTrip = onOpenTrip,
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Composable
fun PhotoViewerRouteHost(
    storyId: String,
    startIndex: Int,
    storiesApi: StoriesApi,
    resetToken: Int,
    dispatchers: DispatcherProvider,
    onClose: () -> Unit,
) {
    val detailViewModel: StoryDetailViewModel =
        viewModel(
            key = "story_detail_${storyId}_$resetToken",
            factory = StoryDetailViewModel.factory(storyId, storiesApi, dispatchers),
        )
    val state by detailViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(detailViewModel) { detailViewModel.load() }
    val story = state.loadState.valueOrNull ?: return
    PhotoViewerScreen(
        story = story,
        startIndex = startIndex,
        onClose = onClose,
    )
}

@Composable
fun GuestStoriesContent(
    isOffline: Boolean,
    onBack: () -> Unit,
    onSeeNextTrip: () -> Unit,
    onOpenStory: (String) -> Unit,
) {
    val loadState =
        if (isOffline) {
            LoadState.Offline
        } else {
            LoadState.Loaded(StoriesSampleData.guestStories)
        }
    StoriesScreen(
        state = StoriesUiState(loadState = loadState),
        onBack = onBack,
        onRetry = null,
        onSeeNextTrip = onSeeNextTrip,
        onStoryClick = { story -> onOpenStory(story.id) },
    )
}

@Composable
fun GuestStoryDetailContent(
    storyId: String,
    isOffline: Boolean,
    onBack: () -> Unit,
    onOpenPhotoViewer: (String, Int) -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenFilm: (String, () -> Unit) -> Unit,
) {
    var toastMessage by remember(storyId) { mutableStateOf<String?>(null) }
    val noBrowserMessage = stringResource(R.string.story_toast_no_browser)
    val story = remember(storyId) { StoriesSampleData.storyFor(storyId) }
    val loadState =
        when {
            story != null -> LoadState.Loaded(story)
            isOffline -> LoadState.Offline
            else -> LoadState.Failed("404")
        }
    StoryDetailScreen(
        state =
            StoryDetailUiState(
                loadState = loadState,
                isUnavailable = !isOffline && story == null,
            ),
        isOffline = isOffline,
        onBack = onBack,
        onRetry = null,
        onWatchFilm = { url -> onOpenFilm(url) { toastMessage = noBrowserMessage } },
        onOpenPhoto = { index -> onOpenPhotoViewer(storyId, index) },
        onOpenTrip = onOpenTrip,
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Composable
fun GuestPhotoViewerContent(
    storyId: String,
    startIndex: Int,
    onClose: () -> Unit,
) {
    val story = remember(storyId) { StoriesSampleData.storyFor(storyId) } ?: return
    PhotoViewerScreen(
        story = story,
        startIndex = startIndex,
        onClose = onClose,
    )
}

fun openStoryFilmUrl(
    context: Context,
    url: String,
    onUnavailable: () -> Unit = {},
) {
    if (!url.startsWith("https://", ignoreCase = true)) {
        onUnavailable()
        return
    }
    val uri = url.toUri()
    runCatching { CustomTabsIntent.Builder().build().launchUrl(context, uri) }
        .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        .onFailure { onUnavailable() }
}
