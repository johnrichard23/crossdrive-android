package com.crossdrivemissions.crossdrive.features.pray

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Pray tab screen matching iOS PrayView.swift and S08-Pray.dc.html:
 * Today card, Pray for the nations (Joshua Project), and horizontal Prayer requests row.
 */
@Composable
fun PrayScreen(
    state: PrayUiState,
    onRetry: (() -> Unit)?,
    onPray: (String) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenNation: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            snackbarHostState.showSnackbar(toastMessage)
            onDismissToast()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.pray_title),
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = CrossdriveTheme.spacing.screenMargin,
                            end = CrossdriveTheme.spacing.screenMargin,
                            top = CrossdriveTheme.spacing.md,
                            bottom = CrossdriveTheme.spacing.sm,
                        )
                        .semantics { heading() },
            )
            PrayBody(
                loadState = state.loadState,
                onRetry = onRetry,
                onPray = onPray,
                onOpenRequest = onOpenRequest,
                onOpenNation = onOpenNation,
                onOpenExternalUrl = onOpenExternalUrl,
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(CrossdriveTheme.spacing.screenMargin),
        )
    }
}

@Composable
private fun PrayBody(
    loadState: LoadState<PrayFeed>,
    onRetry: (() -> Unit)?,
    onPray: (String) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenNation: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    when (loadState) {
        LoadState.Loading -> PraySkeleton()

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
            CDStatePanel(
                state =
                    if (onRetry != null) {
                        DataStateUi.Error(
                            title = stringResource(R.string.pray_error_title),
                            body = stringResource(R.string.pray_error_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        )
                    } else {
                        DataStateUi.Empty(
                            title = stringResource(R.string.pray_error_title),
                            body = stringResource(R.string.pray_error_body),
                        )
                    },
            )

        is LoadState.Loaded -> {
            val feed = loadState.value
            if (feed.isEmpty) {
                CDStatePanel(
                    state =
                        DataStateUi.Empty(
                            title = stringResource(R.string.pray_empty_title),
                            body = stringResource(R.string.pray_empty_body),
                        ),
                )
            } else {
                PrayLoadedContent(
                    feed = feed,
                    onPray = onPray,
                    onOpenRequest = onOpenRequest,
                    onOpenNation = onOpenNation,
                    onOpenExternalUrl = onOpenExternalUrl,
                )
            }
        }
    }
}

@Composable
private fun PrayLoadedContent(
    feed: PrayFeed,
    onPray: (String) -> Unit,
    onOpenRequest: (String) -> Unit,
    onOpenNation: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    LazyColumn(
        contentPadding =
            PaddingValues(
                top = CrossdriveTheme.spacing.xs,
                bottom = CrossdriveTheme.spacing.xxl,
            ),
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        feed.today?.let { today ->
            item(key = "today") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
                    modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
                ) {
                    PraySectionHeader(title = stringResource(R.string.pray_section_today))
                    PrayTodayCard(
                        item = today,
                        hasPrayed = feed.hasPrayed(today.id),
                        onPray = { onPray(today.id) },
                    )
                }
            }
        }

        feed.nation?.let { nation ->
            item(key = "nation") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
                    modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
                ) {
                    PraySectionHeader(
                        title = stringResource(R.string.pray_section_nations),
                        subtitle = stringResource(R.string.pray_section_nations_subtitle),
                    )
                    PrayNationCard(
                        nation = nation,
                        hasPrayed = feed.hasPrayed(nation.id),
                        onOpenDetail = onOpenNation,
                        onPray = { onPray(nation.id) },
                        onOpenExternalUrl = onOpenExternalUrl,
                    )
                }
            }
        }

        if (feed.requests.isNotEmpty()) {
            item(key = "requests") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PraySectionHeader(
                        title = stringResource(R.string.pray_section_requests),
                        subtitle = stringResource(R.string.pray_section_requests_subtitle),
                        modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
                        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(feed.requests, key = { it.id }) { item ->
                            PrayRequestCard(
                                item = item,
                                hasPrayed = feed.hasPrayed(item.id),
                                onOpen = { onOpenRequest(item.id) },
                                onPray = { onPray(item.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PraySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = CrossdriveTheme.typography.title2,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun PraySkeleton(modifier: Modifier = Modifier) {
    val loadingA11y = stringResource(R.string.pray_loading_a11y)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(bottom = CrossdriveTheme.spacing.xxl)
                .semantics { contentDescription = loadingA11y },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.ministrySkeletonStampWidth)
                        .height(CrossdriveTheme.sizes.skeletonLineHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .cdShimmer(),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.praySkeletonTodayHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                        .cdShimmer(),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                        .height(CrossdriveTheme.sizes.skeletonLineHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .cdShimmer(),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.praySkeletonNationHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                        .cdShimmer(),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                        .height(CrossdriveTheme.sizes.skeletonLineHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .cdShimmer(),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(CrossdriveTheme.sizes.prayRequestCardWidth)
                            .height(CrossdriveTheme.sizes.praySkeletonRequestHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                            .border(
                                width = CrossdriveTheme.spacing.hairline,
                                color = CrossdriveTheme.colors.separator,
                                shape = RoundedCornerShape(CrossdriveTheme.radius.card),
                            )
                            .cdShimmer(),
                )
            }
        }
    }
}

@Preview(name = "Pray Light")
@Composable
private fun PrayScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        PrayScreen(
            state = PrayUiState(loadState = LoadState.Loaded(PraySampleData.guestFeed())),
            onRetry = null,
            onPray = {},
            onOpenRequest = {},
            onOpenNation = {},
            onOpenExternalUrl = {},
        )
    }
}

@Preview(name = "Pray Dark")
@Composable
private fun PrayScreenDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        PrayScreen(
            state = PrayUiState(loadState = LoadState.Loaded(PraySampleData.guestFeed())),
            onRetry = null,
            onPray = {},
            onOpenRequest = {},
            onOpenNation = {},
            onOpenExternalUrl = {},
        )
    }
}

@Preview(name = "Pray Loading")
@Composable
private fun PrayScreenLoadingPreview() {
    CrossdriveTheme(darkTheme = false) {
        PrayScreen(
            state = PrayUiState(loadState = LoadState.Loading),
            onRetry = null,
            onPray = {},
            onOpenRequest = {},
            onOpenNation = {},
            onOpenExternalUrl = {},
        )
    }
}
