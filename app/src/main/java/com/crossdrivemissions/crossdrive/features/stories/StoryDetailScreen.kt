package com.crossdrivemissions.crossdrive.features.stories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Story
import com.crossdrivemissions.crossdrive.models.StoryMedia
import com.crossdrivemissions.crossdrive.models.StoryNextTrip
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val HERO_SCRIM_MID_ALPHA = 0.72f
private const val HERO_SCRIM_BOTTOM_ALPHA = 0.94f
private const val PHOTO_GRID_MAX_TILES = 6
private const val PHOTO_GRID_COLUMNS = 3

/**
 * Story detail screen matching iOS StoryView.swift and S07-Story.dc.html.
 */
@Composable
fun StoryDetailScreen(
    state: StoryDetailUiState,
    isOffline: Boolean,
    onBack: () -> Unit,
    onWatchFilm: (String) -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onOpenTrip: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Box(modifier = modifier.fillMaxSize().background(CrossdriveTheme.colors.background)) {
        when (val loadState = state.loadState) {
            LoadState.Loading -> StoryDetailSkeleton()
            LoadState.Offline ->
                CDStatePanel(
                    state =
                        DataStateUi.Offline(
                            title = stringResource(R.string.state_offline_title),
                            body = stringResource(R.string.state_offline_body),
                            retryLabel = onRetry?.let { stringResource(R.string.state_error_retry) },
                            onRetry = onRetry,
                        ),
                )
            is LoadState.Failed ->
                if (state.isUnavailable) {
                    CDStatePanel(
                        state =
                            DataStateUi.Empty(
                                title = stringResource(R.string.story_unavailable_title),
                                body = stringResource(R.string.story_unavailable_body),
                                actionLabel = stringResource(R.string.story_unavailable_cta),
                                onAction = onBack,
                            ),
                    )
                } else {
                    CDStatePanel(
                        state =
                            DataStateUi.Error(
                                title = stringResource(R.string.story_error_title),
                                body = stringResource(R.string.stories_error_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRetry ?: onBack,
                            ),
                    )
                }
            is LoadState.Loaded ->
                LoadedStoryDetail(
                    story = loadState.value,
                    isOffline = isOffline,
                    onWatchFilm = onWatchFilm,
                    onOpenPhoto = onOpenPhoto,
                    onOpenTrip = onOpenTrip,
                )
        }

        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = CrossdriveTheme.colors.surface,
            shadowElevation = CrossdriveTheme.spacing.xxs,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(
                        horizontal = CrossdriveTheme.spacing.screenMargin,
                        vertical = CrossdriveTheme.spacing.xs,
                    ).size(CrossdriveTheme.sizes.ministryBackButtonSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CDIconView(
                    icon = CDIcon.ChevronLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(CrossdriveTheme.spacing.screenMargin),
        )
    }
}

@Composable
private fun LoadedStoryDetail(
    story: Story,
    isOffline: Boolean,
    onWatchFilm: (String) -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onOpenTrip: (String) -> Unit,
) {
    val overlap = CrossdriveTheme.sizes.storySheetOverlap
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
    ) {
        StoryHero(story = story)
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.cardTopPadding),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset(y = -overlap)
                    .clip(RoundedCornerShape(topStart = overlap, topEnd = overlap))
                    .background(CrossdriveTheme.colors.background)
                    .padding(
                        start = CrossdriveTheme.spacing.lg,
                        end = CrossdriveTheme.spacing.lg,
                        top = CrossdriveTheme.spacing.lg,
                        bottom = CrossdriveTheme.spacing.groupGap,
                    ).navigationBarsPadding(),
        ) {
            if (story.paragraphs.isNotEmpty()) {
                StoryParagraphs(paragraphs = story.paragraphs)
            }
            story.quote?.takeIf { it.isNotBlank() }?.let { quote ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = CrossdriveTheme.spacing.tight)
                            .semantics(mergeDescendants = true) {},
                ) {
                    Text(
                        text = quote,
                        style = CrossdriveTheme.typography.verse,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    story.quoteCaption?.takeIf { it.isNotBlank() }?.let { text ->
                        Text(
                            text = text,
                            style = CrossdriveTheme.typography.footnote,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                }
            }
            story.film?.let { film ->
                StoryFilmCard(
                    credit = story.filmCredit,
                    isOnline = !isOffline,
                    onWatch = { onWatchFilm(film.url) },
                )
            }
            if (story.photos.size > 1) {
                StoryPhotosGridSection(
                    photos = story.photos,
                    onOpenPhoto = onOpenPhoto,
                )
            }
            story.nextTrip?.let { trip ->
                StoryNextTripRow(
                    trip = trip,
                    onClick = { onOpenTrip(trip.eventId) },
                )
            }
        }
    }
}

@Composable
private fun StoryHero(story: Story) {
    val scrim =
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.55f to CrossdriveTheme.extras.pineGround.copy(alpha = HERO_SCRIM_MID_ALPHA),
            1f to CrossdriveTheme.extras.pineGround.copy(alpha = HERO_SCRIM_BOTTOM_ALPHA),
        )
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(CrossdriveTheme.sizes.storyHeroHeight)
                .background(CrossdriveTheme.extras.pineGround),
    ) {
        story.coverUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(modifier = Modifier.fillMaxSize().background(scrim))
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        bottom = CrossdriveTheme.sizes.storySheetOverlap + CrossdriveTheme.spacing.md,
                    ),
        ) {
            story.kind?.let { StoryKindPill(kind = it, onDark = true) }
            Text(
                text = story.title,
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.extras.onPine,
                modifier = Modifier.semantics { heading() },
            )
            story.byline?.takeIf { it.isNotBlank() }?.let { byline ->
                Text(
                    text = byline,
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.extras.onScrimMuted,
                )
            }
        }
    }
}

@Composable
private fun StoryParagraphs(paragraphs: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visible = if (expanded) paragraphs else paragraphs.take(1)
    Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md)) {
        visible.forEach { paragraph ->
            Text(
                text = paragraph,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
            )
        }
        if (paragraphs.size > 1) {
            OutlinedButton(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text =
                        stringResource(
                            if (expanded) R.string.story_show_less else R.string.story_read_more,
                        ),
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
private fun StoryFilmCard(
    credit: String?,
    isOnline: Boolean,
    onWatch: () -> Unit,
) {
    val detail =
        when {
            !isOnline -> stringResource(R.string.story_watch_film_offline)
            !credit.isNullOrBlank() -> {
                val sentence = if (credit.last() in ".!?") credit else "$credit."
                stringResource(R.string.story_watch_film_credit_browser, sentence)
            }
            else -> stringResource(R.string.story_watch_film_browser)
        }
    Surface(
        onClick = onWatch,
        enabled = isOnline,
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.extras.pineGround,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.cardTopPadding),
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.md,
                    vertical = CrossdriveTheme.spacing.cardTopPadding,
                ),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(CrossdriveTheme.sizes.storyFilmBadgeSize)
                        .clip(CircleShape)
                        .background(CrossdriveTheme.extras.accentOnPine),
            ) {
                CDIconView(
                    icon = CDIcon.Play,
                    contentDescription = null,
                    tint = CrossdriveTheme.extras.pineGround,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.story_watch_film),
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.extras.onPine,
                )
                Text(
                    text = detail,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.extras.onPineMuted,
                )
            }
        }
    }
}

@Composable
private fun StoryPhotosGridSection(
    photos: List<StoryMedia>,
    onOpenPhoto: (Int) -> Unit,
) {
    val shownCount = if (photos.size > PHOTO_GRID_MAX_TILES) PHOTO_GRID_MAX_TILES - 1 else photos.size
    val overflow = photos.size - shownCount
    val totalTiles = shownCount + if (overflow > 0) 1 else 0
    val rows = (totalTiles + PHOTO_GRID_COLUMNS - 1) / PHOTO_GRID_COLUMNS
    val tileShape = RoundedCornerShape(CrossdriveTheme.radius.control)

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.lg),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.story_photos_title),
                style = CrossdriveTheme.typography.title3,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = photos.size.toString(),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.sizes.storyPhotoGridGap)) {
            repeat(rows) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.sizes.storyPhotoGridGap),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    repeat(PHOTO_GRID_COLUMNS) { col ->
                        val index = row * PHOTO_GRID_COLUMNS + col
                        if (index < shownCount) {
                            val label =
                                photos[index].caption
                                    ?: stringResource(R.string.story_photo_a11y, index + 1, photos.size)
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(tileShape)
                                        .background(CrossdriveTheme.colors.surfacePressed)
                                        .clickable(role = Role.Button) { onOpenPhoto(index) },
                            ) {
                                AsyncImage(
                                    model = photos[index].url,
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else if (index == shownCount && overflow > 0) {
                            val moreA11y = stringResource(R.string.story_photos_more_a11y, overflow)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(tileShape)
                                        .background(CrossdriveTheme.colors.surfacePressed)
                                        .clickable(role = Role.Button) { onOpenPhoto(shownCount) }
                                        .semantics { contentDescription = moreA11y },
                            ) {
                                Text(
                                    text = stringResource(R.string.story_photos_more, overflow),
                                    style = CrossdriveTheme.typography.title3,
                                    color = CrossdriveTheme.colors.labelPrimary,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryNextTripRow(
    trip: StoryNextTrip,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.cardTopPadding),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.sm,
                    vertical = CrossdriveTheme.spacing.gridGap,
                ),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(CrossdriveTheme.sizes.ministryUpdateThumbSize)
                        .clip(RoundedCornerShape(CrossdriveTheme.sizes.ministryUpdateThumbRadius))
                        .background(CrossdriveTheme.colors.surfacePressed),
            ) {
                trip.heroImageUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.story_next_trip_label),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
                Text(
                    text = stringResource(R.string.story_next_trip_title, trip.title, trip.dateRangeLabel),
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
            }
            CDIconView(
                icon = CDIcon.ChevronRight,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelTertiary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
            )
        }
    }
}

@Composable
private fun StoryDetailSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.storyHeroHeight)
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.cardTopPadding),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CrossdriveTheme.spacing.lg)
                    .clearAndSetSemantics {},
        ) {
            repeat(3) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.sizes.skeletonLineHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                            .background(blockColor),
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.homeSkeletonStoryHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                        .background(blockColor),
            )
        }
    }
}

@Preview(name = "Story Detail Light")
@Composable
private fun StoryDetailLightPreview() {
    val story = requireNotNull(StoriesSampleData.storyFor("behia-2025"))
    CrossdriveTheme(darkTheme = false) {
        StoryDetailScreen(
            state = StoryDetailUiState(loadState = LoadState.Loaded(story)),
            isOffline = false,
            onBack = {},
            onWatchFilm = {},
            onOpenPhoto = {},
            onOpenTrip = {},
        )
    }
}

@Preview(name = "Story Detail Loading Dark")
@Composable
private fun StoryDetailLoadingDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        StoryDetailScreen(
            state = StoryDetailUiState(loadState = LoadState.Loading),
            isOffline = false,
            onBack = {},
            onWatchFilm = {},
            onOpenPhoto = {},
            onOpenTrip = {},
        )
    }
}
