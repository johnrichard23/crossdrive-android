package com.crossdrivemissions.crossdrive.features.stories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.Story
import com.crossdrivemissions.crossdrive.models.StoryMedia
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.launch

private const val INACTIVE_THUMB_ALPHA = 0.6f

/**
 * Full-screen Pine-ground photo viewer matching iOS PhotoViewer.swift and S20-PhotoViewer.dc.html.
 */
@Composable
fun PhotoViewerScreen(
    story: Story,
    startIndex: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val photos = story.photos
    val safeStart = startIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart) { photos.size }
    val stripState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage, photos.size) {
        if (photos.isNotEmpty()) {
            stripState.animateScrollToItem(pagerState.currentPage)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.extras.pineGround)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        PhotoViewerTopBar(
            currentIndex = pagerState.currentPage,
            total = photos.size,
            onClose = onClose,
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            val photo = photos[page]
            AsyncImage(
                model = photo.url,
                contentDescription = photoCaption(photo = photo, storyTitle = story.title),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        photos.getOrNull(pagerState.currentPage)?.let { current ->
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CrossdriveTheme.spacing.screenMargin,
                            vertical = CrossdriveTheme.spacing.md,
                        ).semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = photoCaption(photo = current, storyTitle = story.title),
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.extras.onPine,
                )
                Text(
                    text = stringResource(R.string.ministry_detail_photos_consent),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.extras.onPineMuted,
                )
            }
        }
        if (photos.size > 1) {
            LazyRow(
                state = stripState,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = CrossdriveTheme.spacing.sm),
            ) {
                itemsIndexed(photos, key = { _, item -> item.id }) { index, photo ->
                    val isSelected = index == pagerState.currentPage
                    val thumbShape = RoundedCornerShape(CrossdriveTheme.sizes.storyViewerThumbRadius)
                    Surface(
                        shape = thumbShape,
                        border =
                            if (isSelected) {
                                BorderStroke(
                                    CrossdriveTheme.spacing.ruleThickness,
                                    CrossdriveTheme.extras.accentOnPine,
                                )
                            } else {
                                null
                            },
                        color = CrossdriveTheme.extras.pineBand,
                        modifier =
                            Modifier
                                .size(CrossdriveTheme.sizes.storyViewerThumbSize)
                                .alpha(if (isSelected) 1f else INACTIVE_THUMB_ALPHA)
                                .clip(thumbShape)
                                .clickable(role = Role.Button) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                }.semantics { selected = isSelected },
                    ) {
                        AsyncImage(
                            model = photo.thumbnailUrl ?: photo.url,
                            contentDescription = stringResource(R.string.photo_viewer_counter, index + 1, photos.size),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoViewerTopBar(
    currentIndex: Int,
    total: Int,
    onClose: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.xs,
                ),
    ) {
        Surface(
            onClick = onClose,
            shape = CircleShape,
            color = CrossdriveTheme.extras.pineBand,
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .size(CrossdriveTheme.sizes.minTouchTarget),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CDIconView(
                    icon = CDIcon.Close,
                    contentDescription = stringResource(R.string.photo_viewer_close_a11y),
                    tint = CrossdriveTheme.extras.onPine,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
        }
        if (total > 0) {
            Text(
                text = stringResource(R.string.photo_viewer_counter, currentIndex + 1, total),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.extras.onPineMuted,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

internal fun photoCaption(
    photo: StoryMedia,
    storyTitle: String,
): String = photo.caption?.trim()?.takeIf { it.isNotEmpty() } ?: storyTitle

@Preview(name = "Photo Viewer")
@Composable
private fun PhotoViewerPreview() {
    val story = requireNotNull(StoriesSampleData.storyFor("behia-2025"))
    CrossdriveTheme {
        PhotoViewerScreen(
            story = story,
            startIndex = 1,
            onClose = {},
        )
    }
}
