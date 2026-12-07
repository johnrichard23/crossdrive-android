package com.crossdrivemissions.crossdrive.features.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val LATEST_PILL_ALPHA = 0.94f
private const val SCRIM_TOP_ALPHA = 0.05f
private const val SCRIM_BOTTOM_ALPHA = 0.90f

/**
 * "Mission stories" section on Home (matches iOS HomeStories.swift).
 * Controls whose screens do not exist yet (such as "See all" or story detail) stay hidden or
 * non-interactive when their callback is null.
 */
@Composable
fun HomeStoriesSection(
    latestStory: HomeStoryUi?,
    earlierStories: List<HomeStoryUi>,
    onOpenStory: ((String) -> Unit)? = null,
    onSeeAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isLargeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.home_mission_stories),
                style = CrossdriveTheme.typography.title3,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics { heading() },
            )
            if (onSeeAll != null) {
                val seeAllA11y = stringResource(R.string.home_see_all_stories_a11y)
                TextButton(
                    onClick = onSeeAll,
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                            .semantics { contentDescription = seeAllA11y },
                ) {
                    Text(
                        text = stringResource(R.string.home_see_all),
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            }
        }

        if (latestStory != null) {
            LatestStoryCard(
                story = latestStory,
                isLargeText = isLargeText,
                onClick = onOpenStory?.let { open -> { open(latestStory.id) } },
            )
        }

        if (earlierStories.isNotEmpty()) {
            if (isLargeText) {
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing)) {
                    earlierStories.forEach { story ->
                        EarlierStoryCover(
                            story = story,
                            isLargeText = true,
                            onClick = onOpenStory?.let { open -> { open(story.id) } },
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
                    items(earlierStories, key = { it.id }) { story ->
                        EarlierStoryCover(
                            story = story,
                            isLargeText = false,
                            onClick = onOpenStory?.let { open -> { open(story.id) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestStoryCard(
    story: HomeStoryUi,
    isLargeText: Boolean,
    onClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val pineGround = CrossdriveTheme.extras.pineGround
    val cardA11y = stringResource(R.string.home_story_latest_a11y, story.title)
    val cardModifier =
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = cardA11y
            }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = pineGround,
            modifier = cardModifier,
        ) {
            LatestStoryBody(story = story, isLargeText = isLargeText)
        }
    } else {
        Surface(
            shape = shape,
            color = pineGround,
            modifier = cardModifier,
        ) {
            LatestStoryBody(story = story, isLargeText = isLargeText)
        }
    }
}

@Composable
private fun LatestStoryBody(
    story: HomeStoryUi,
    isLargeText: Boolean,
) {
    val pineGround = CrossdriveTheme.extras.pineGround
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.homeLatestStoryHeight)
                    .background(pineGround),
        ) {
            story.imageUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!isLargeText) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            pineGround.copy(alpha = SCRIM_TOP_ALPHA),
                                            pineGround.copy(alpha = SCRIM_BOTTOM_ALPHA),
                                        ),
                                ),
                            ),
                )
            }
            Text(
                text = stringResource(R.string.home_story_latest),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.extras.onHarvest,
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(CrossdriveTheme.spacing.sm)
                        .background(
                            CrossdriveTheme.colors.surface.copy(alpha = LATEST_PILL_ALPHA),
                            RoundedCornerShape(CrossdriveTheme.radius.pill),
                        ).padding(
                            horizontal = CrossdriveTheme.spacing.xs,
                            vertical = CrossdriveTheme.spacing.stampVertical,
                        ),
            )
            if (!isLargeText) {
                LatestStoryWords(
                    story = story,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        if (isLargeText) {
            LatestStoryWords(story = story)
        }
    }
}

@Composable
private fun LatestStoryWords(
    story: HomeStoryUi,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier = modifier.padding(CrossdriveTheme.spacing.bandPaddingVertical),
    ) {
        Text(
            text = "\u201C${story.quote}\u201D",
            style = CrossdriveTheme.typography.title1,
            color = CrossdriveTheme.extras.onPine,
        )
        story.madeBy?.let { credit ->
            Text(
                text = credit,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.extras.onScrimMuted,
            )
        }
        if (story.hasFilm) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.sizes.compactButtonHeight)
                            .background(CrossdriveTheme.colors.surface, CircleShape),
                ) {
                    CDIconView(
                        icon = CDIcon.Play,
                        contentDescription = null,
                        tint = CrossdriveTheme.extras.onHarvest,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                    )
                }
                Text(
                    text = stringResource(R.string.home_story_watch_film),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.extras.onPine,
                )
            }
        }
    }
}

@Composable
private fun EarlierStoryCover(
    story: HomeStoryUi,
    isLargeText: Boolean,
    onClick: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard)
    val pineGround = CrossdriveTheme.extras.pineGround
    val coverModifier =
        if (isLargeText) {
            Modifier.fillMaxWidth()
        } else {
            Modifier.width(CrossdriveTheme.sizes.homeStoryCoverWidth).height(CrossdriveTheme.sizes.homeStoryCoverHeight)
        }.semantics(mergeDescendants = true) {}
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = pineGround,
            modifier = coverModifier,
        ) {
            EarlierStoryCoverBody(story = story)
        }
    } else {
        Surface(
            shape = shape,
            color = pineGround,
            modifier = coverModifier,
        ) {
            EarlierStoryCoverBody(story = story)
        }
    }
}

@Composable
private fun EarlierStoryCoverBody(story: HomeStoryUi) {
    val pineGround = CrossdriveTheme.extras.pineGround
    Box(modifier = Modifier.fillMaxSize()) {
        story.imageUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    pineGround.copy(alpha = SCRIM_TOP_ALPHA),
                                    pineGround.copy(alpha = SCRIM_BOTTOM_ALPHA),
                                ),
                        ),
                    ),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(CrossdriveTheme.spacing.sm),
        ) {
            story.kindLabel?.let { kind ->
                Text(
                    text = kind.uppercase(),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.extras.accentOnPine,
                )
            }
            Text(
                text = story.title,
                style = CrossdriveTheme.typography.headline,
                color = CrossdriveTheme.extras.onPine,
            )
        }
    }
}
