package com.crossdrivemissions.crossdrive.features.stories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.crossdrivemissions.crossdrive.models.StoryKind
import com.crossdrivemissions.crossdrive.models.StoryMark
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val VIDEO_SCRIM_ALPHA = 0.38f

/**
 * Stories feed screen matching iOS StoriesView.swift and S19-Stories.dc.html.
 */
@Composable
fun StoriesScreen(
    state: StoriesUiState,
    onBack: () -> Unit,
    onSeeNextTrip: () -> Unit,
    onStoryClick: (Story) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background),
    ) {
        Surface(
            onClick = onBack,
            color = CrossdriveTheme.colors.background,
            modifier =
                Modifier
                    .padding(horizontal = CrossdriveTheme.spacing.xs)
                    .defaultMinSize(
                        minWidth = CrossdriveTheme.sizes.minTouchTarget,
                        minHeight = CrossdriveTheme.sizes.minTouchTarget,
                    ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.xs),
            ) {
                CDIconView(
                    icon = CDIcon.ChevronLeft,
                    contentDescription = stringResource(R.string.stories_back_home_a11y),
                    tint = CrossdriveTheme.colors.accent,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
                Text(
                    text = stringResource(R.string.tab_home),
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
        Text(
            text = stringResource(R.string.stories_title),
            style = CrossdriveTheme.typography.largeTitle,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier =
                Modifier
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        bottom = CrossdriveTheme.spacing.sm,
                    ).semantics { heading() },
        )

        when (val loadState = state.loadState) {
            LoadState.Loading -> StoriesSkeleton(modifier = Modifier.weight(1f))
            LoadState.Offline ->
                CDStatePanel(
                    state =
                        DataStateUi.Offline(
                            title = stringResource(R.string.state_offline_title),
                            body = stringResource(R.string.state_offline_body),
                            retryLabel = onRetry?.let { stringResource(R.string.state_error_retry) },
                            onRetry = onRetry,
                        ),
                    modifier = Modifier.weight(1f),
                )
            is LoadState.Failed ->
                CDStatePanel(
                    state =
                        DataStateUi.Error(
                            title = stringResource(R.string.stories_error_title),
                            body = stringResource(R.string.stories_error_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry ?: onBack,
                        ),
                    modifier = Modifier.weight(1f),
                )
            is LoadState.Loaded ->
                if (loadState.value.isEmpty()) {
                    CDStatePanel(
                        state =
                            DataStateUi.Empty(
                                title = stringResource(R.string.stories_empty_title),
                                body = stringResource(R.string.stories_empty_body),
                                actionLabel = stringResource(R.string.stories_empty_cta),
                                onAction = onSeeNextTrip,
                            ),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val stories = loadState.value
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = CrossdriveTheme.spacing.screenMargin,
                                    end = CrossdriveTheme.spacing.screenMargin,
                                    bottom = CrossdriveTheme.spacing.groupGap,
                                ),
                    ) {
                        StoryFeatureCard(
                            story = stories.first(),
                            onClick = { onStoryClick(stories.first()) },
                        )
                        stories.drop(1).forEach { story ->
                            HorizontalDivider(color = CrossdriveTheme.colors.separator)
                            StoryListRow(
                                story = story,
                                onClick = { onStoryClick(story) },
                            )
                        }
                        if (state.nextCursor != null && onLoadMore != null) {
                            StoriesLoadMoreRow(
                                isLoadingMore = state.isLoadingMore,
                                failed = state.loadMoreFailed,
                                onLoadMore = onLoadMore,
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun StoriesLoadMoreRow(
    isLoadingMore: Boolean,
    failed: Boolean,
    onLoadMore: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.md),
    ) {
        if (failed) {
            Text(
                text = stringResource(R.string.stories_load_more_error),
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.destructive,
                modifier = Modifier.padding(bottom = CrossdriveTheme.spacing.xs),
            )
        }
        TextButton(
            onClick = onLoadMore,
            enabled = !isLoadingMore,
            modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            if (isLoadingMore) {
                CircularProgressIndicator(
                    strokeWidth = CrossdriveTheme.sizes.entrySpinnerStroke,
                    color = CrossdriveTheme.colors.accent,
                    modifier = Modifier.size(CrossdriveTheme.sizes.entrySpinnerSize),
                )
            } else {
                Text(
                    text = stringResource(R.string.stories_load_more),
                    style = CrossdriveTheme.typography.buttonLabel,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
internal fun StoryKindPill(
    kind: StoryKind,
    onDark: Boolean = false,
) {
    val outlined = kind == StoryKind.Camp || kind == StoryKind.Workshop
    val (labelRes, containerColor, textColor) =
        when (kind) {
            StoryKind.Trip ->
                Triple(R.string.stories_kind_trip, CrossdriveTheme.extras.brandSoft, CrossdriveTheme.extras.onBrandSoft)
            StoryKind.Sponsorship ->
                Triple(
                    R.string.stories_kind_sponsorship,
                    CrossdriveTheme.extras.brandSoft,
                    CrossdriveTheme.extras.onBrandSoft,
                )
            StoryKind.Camp ->
                Triple(
                    R.string.stories_kind_camp,
                    if (onDark) CrossdriveTheme.extras.pineBand else CrossdriveTheme.colors.surface,
                    if (onDark) CrossdriveTheme.extras.onPine else CrossdriveTheme.colors.labelPrimary,
                )
            StoryKind.Workshop ->
                Triple(
                    R.string.stories_kind_workshop,
                    if (onDark) CrossdriveTheme.extras.pineBand else CrossdriveTheme.colors.surface,
                    if (onDark) CrossdriveTheme.extras.onPine else CrossdriveTheme.colors.labelPrimary,
                )
            StoryKind.Conference ->
                Triple(
                    R.string.stories_kind_conference,
                    if (onDark) CrossdriveTheme.extras.onPine else CrossdriveTheme.colors.labelPrimary,
                    if (onDark) CrossdriveTheme.extras.pineGround else CrossdriveTheme.colors.background,
                )
        }
    val border =
        if (outlined) {
            BorderStroke(CrossdriveTheme.spacing.borderEmphasis, textColor)
        } else {
            null
        }

    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
        color = containerColor,
        border = border,
    ) {
        Text(
            text = stringResource(labelRes),
            style = CrossdriveTheme.typography.footnoteEmphasized,
            color = textColor,
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
        )
    }
}

@Composable
private fun StoryFeatureCard(
    story: Story,
    onClick: () -> Unit,
) {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val markLabel = storyMarkLabel(story.mark)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(bottom = CrossdriveTheme.spacing.cardTopPadding)
                .semantics(mergeDescendants = true) {},
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.storyFeaturePhotoHeight)
                    .clip(cardShape)
                    .background(CrossdriveTheme.colors.surfacePressed),
        ) {
            story.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (story.mark == StoryMark.Video) {
                Surface(
                    shape = CircleShape,
                    color = CrossdriveTheme.colors.surface,
                    modifier = Modifier.size(CrossdriveTheme.sizes.storyPlayBadgeSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CDIconView(
                            icon = CDIcon.Play,
                            contentDescription = null,
                            tint = CrossdriveTheme.colors.labelPrimary,
                            modifier = Modifier.size(CrossdriveTheme.sizes.storyPlayIconSize),
                        )
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        ) {
            story.kind?.let { StoryKindPill(kind = it) }
            markLabel?.let { label ->
                Text(
                    text = label,
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
        Text(
            text = story.title,
            style = CrossdriveTheme.typography.title1,
            color = CrossdriveTheme.colors.labelPrimary,
        )
        if (story.summary.isNotBlank()) {
            Text(
                text = story.summary,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun StoryListRow(
    story: Story,
    onClick: () -> Unit,
) {
    val thumbSize = CrossdriveTheme.sizes.storyRowThumbSize
    val thumbShape = RoundedCornerShape(CrossdriveTheme.radius.button)
    val markLabel = storyMarkLabel(story.mark)
    val detailText =
        when {
            markLabel != null && story.summary.isNotBlank() ->
                stringResource(R.string.stories_row_detail_with_mark, markLabel, story.summary)
            markLabel != null -> markLabel
            else -> story.summary
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.cardTopPadding),
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = CrossdriveTheme.spacing.cardTopPadding)
                .semantics(mergeDescendants = true) {},
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(thumbSize)
                    .clip(thumbShape)
                    .background(CrossdriveTheme.colors.surfacePressed),
        ) {
            story.coverUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (story.mark == StoryMark.Video) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(CrossdriveTheme.extras.pineGround.copy(alpha = VIDEO_SCRIM_ALPHA)),
                ) {
                    CDIconView(
                        icon = CDIcon.Play,
                        contentDescription = null,
                        tint = CrossdriveTheme.extras.onPine,
                        modifier = Modifier.size(CrossdriveTheme.sizes.storyPlayIconSize),
                    )
                }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier = Modifier.weight(1f),
        ) {
            if (story.mark == StoryMark.None) {
                story.kind?.let { StoryKindPill(kind = it) }
            }
            Text(
                text = story.title,
                style = CrossdriveTheme.typography.headline,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            if (detailText.isNotBlank()) {
                Text(
                    text = detailText,
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
    }
}

@Composable
private fun storyMarkLabel(mark: StoryMark): String? =
    when (mark) {
        StoryMark.None -> null
        StoryMark.Video -> stringResource(R.string.stories_mark_video)
        is StoryMark.Photos -> stringResource(R.string.stories_mark_photos, mark.count)
    }

@Composable
private fun StoriesSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val loadingLabel = stringResource(R.string.stories_loading_a11y)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.storyFeaturePhotoHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        Box(
            modifier =
                Modifier
                    .width(CrossdriveTheme.sizes.ministrySkeletonTitleWidth)
                    .height(CrossdriveTheme.sizes.ministrySkeletonTitleHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        repeat(3) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.cardTopPadding),
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.sizes.storyRowThumbSize)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.button))
                            .background(blockColor),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                                .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                .background(blockColor),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                .background(blockColor),
                    )
                }
            }
        }
    }
}

@Preview(name = "Stories Loaded Light")
@Composable
private fun StoriesLoadedLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        StoriesScreen(
            state = StoriesUiState(loadState = LoadState.Loaded(StoriesSampleData.guestStories)),
            onBack = {},
            onSeeNextTrip = {},
            onStoryClick = {},
        )
    }
}

@Preview(name = "Stories Loading Dark")
@Composable
private fun StoriesLoadingDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        StoriesScreen(
            state = StoriesUiState(loadState = LoadState.Loading),
            onBack = {},
            onSeeNextTrip = {},
            onStoryClick = {},
        )
    }
}
