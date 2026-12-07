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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDLogoLockup
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Guest-first Home tab screen (matches iOS HomeView.swift).
 * Shows brand lockup header, Next event card (or No trip planned yet), and Mission stories.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenTrip: (String) -> Unit,
    onOpenStory: ((String) -> Unit)? = null,
    onSeeAllStories: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                    ).defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            CDLogoLockup(
                contentDescription = stringResource(R.string.splash_logo_description),
                modifier = Modifier.height(CrossdriveTheme.sizes.onboardingHeaderLogoHeight),
            )
        }

        when (val loadState = state.loadState) {
            LoadState.Loading -> HomeSkeleton(modifier = Modifier.weight(1f))
            LoadState.Offline ->
                CDStatePanel(
                    state =
                        DataStateUi.Offline(
                            title = stringResource(R.string.state_offline_title),
                            body = stringResource(R.string.state_offline_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                    modifier = Modifier.weight(1f),
                )
            is LoadState.Failed ->
                CDStatePanel(
                    state =
                        DataStateUi.Error(
                            title = stringResource(R.string.home_error_title),
                            body = stringResource(R.string.events_error_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                    modifier = Modifier.weight(1f),
                )
            is LoadState.Loaded ->
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    HomeFeedContent(
                        feed = loadState.value,
                        onOpenTrip = onOpenTrip,
                        onOpenStory = onOpenStory,
                        onSeeAllStories = onSeeAllStories,
                    )
                }
        }
    }
}

@Composable
private fun HomeFeedContent(
    feed: HomeFeedUi,
    onOpenTrip: (String) -> Unit,
    onOpenStory: ((String) -> Unit)?,
    onSeeAllStories: (() -> Unit)?,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = CrossdriveTheme.spacing.screenMargin,
                    end = CrossdriveTheme.spacing.screenMargin,
                    top = CrossdriveTheme.spacing.sm,
                    bottom = CrossdriveTheme.spacing.xl,
                ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
            val nextTrip = feed.nextTrip
            if (nextTrip != null) {
                Text(
                    text = stringResource(R.string.home_next_event),
                    style = CrossdriveTheme.typography.title3,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                HomeTripCard(
                    trip = nextTrip,
                    onOpenTrip = { onOpenTrip(nextTrip.eventId) },
                )
            } else {
                HomeNoTripCard()
            }
        }

        if (feed.latestStory != null || feed.earlierStories.isNotEmpty()) {
            HomeStoriesSection(
                latestStory = feed.latestStory,
                earlierStories = feed.earlierStories,
                onOpenStory = onOpenStory,
                onSeeAll = onSeeAllStories,
            )
        }
    }
}

@Composable
private fun HomeSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
        modifier =
            modifier
                .fillMaxSize()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                        .height(CrossdriveTheme.sizes.skeletonLineHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                        .background(blockColor),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.homeSkeletonTripHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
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

@Preview(name = "Home Loaded Light")
@Composable
private fun HomeLoadedLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        HomeScreen(
            state = HomeUiState(loadState = LoadState.Loaded(HomeSampleData.guestFeed)),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}

@Preview(name = "Home Loaded Dark")
@Composable
private fun HomeLoadedDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        HomeScreen(
            state = HomeUiState(loadState = LoadState.Loaded(HomeSampleData.guestFeed)),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}

@Preview(name = "Home No Trip")
@Composable
private fun HomeNoTripPreview() {
    CrossdriveTheme(darkTheme = false) {
        HomeScreen(
            state =
                HomeUiState(
                    loadState =
                        LoadState.Loaded(
                            HomeSampleData.guestFeed.copy(nextTrip = null),
                        ),
                ),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}

@Preview(name = "Home Loading")
@Composable
private fun HomeLoadingPreview() {
    CrossdriveTheme(darkTheme = false) {
        HomeScreen(
            state = HomeUiState(loadState = LoadState.Loading),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}

@Preview(name = "Home Error")
@Composable
private fun HomeErrorPreview() {
    CrossdriveTheme(darkTheme = false) {
        HomeScreen(
            state = HomeUiState(loadState = LoadState.Failed("error")),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}

@Preview(name = "Home Offline")
@Composable
private fun HomeOfflinePreview() {
    CrossdriveTheme(darkTheme = false) {
        HomeScreen(
            state = HomeUiState(loadState = LoadState.Offline),
            onRefresh = {},
            onRetry = {},
            onOpenTrip = {},
            onOpenStory = {},
        )
    }
}
