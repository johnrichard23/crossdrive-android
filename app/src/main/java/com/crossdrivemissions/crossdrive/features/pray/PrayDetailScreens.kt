package com.crossdrivemissions.crossdrive.features.pray

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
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
import com.crossdrivemissions.crossdrive.models.NationFact
import com.crossdrivemissions.crossdrive.models.NationToPray
import com.crossdrivemissions.crossdrive.models.PrayerItem
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Prayer request detail screen matching iOS PrayerRequestView.swift and S21-PrayerRequest.dc.html.
 */
@Composable
fun PrayerRequestScreen(
    item: PrayerItem?,
    hasPrayed: Boolean,
    isOffline: Boolean,
    onBack: () -> Unit,
    onPray: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Surface(
        color = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
            ) {
                PrayDetailTopBar(onBack = onBack)
                when {
                    isLoading -> PrayDetailSkeleton()
                    isOffline ->
                        CDStatePanel(
                            state =
                                DataStateUi.Offline(
                                    title = stringResource(R.string.state_offline_title),
                                    body = stringResource(R.string.state_offline_body),
                                ),
                        )
                    item == null ->
                        CDStatePanel(
                            state =
                                DataStateUi.Empty(
                                    title = stringResource(R.string.pray_request_unavailable_title),
                                    body = stringResource(R.string.pray_request_unavailable_body),
                                    actionLabel = stringResource(R.string.pray_unavailable_cta),
                                    onAction = onBack,
                                ),
                        )
                    else ->
                        PrayerRequestBody(
                            item = item,
                            hasPrayed = hasPrayed,
                            onPray = onPray,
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
}

@Composable
private fun PrayerRequestBody(
    item: PrayerItem,
    hasPrayed: Boolean,
    onPray: () -> Unit,
) {
    val postedLabel = item.postedAge()?.label()
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.sm, bottom = CrossdriveTheme.spacing.xxl),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(CrossdriveTheme.sizes.prayAuthorMarkSize)
                        .clip(CircleShape)
                        .background(CrossdriveTheme.extras.brandSoft),
            ) {
                CDIconView(
                    icon = CDIcon.Mission,
                    contentDescription = null,
                    tint = CrossdriveTheme.extras.onBrandSoft,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.pray_request_author),
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                if (postedLabel != null) {
                    Text(
                        text = postedLabel,
                        style = CrossdriveTheme.typography.caption1,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            }
        }
        item.cleanTag?.let { tag ->
            PrayTag(text = tag)
        }
        Text(
            text = item.body,
            style = CrossdriveTheme.typography.title2,
            color = CrossdriveTheme.colors.labelPrimary,
        )
        Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.sm))
        PrayRow(
            count = item.prayedCount,
            hasPrayed = hasPrayed,
            onPray = onPray,
            prominent = true,
        )
    }
}

/**
 * People group detail screen matching iOS NationDetailView.swift.
 */
@Composable
fun NationDetailScreen(
    nation: NationToPray?,
    hasPrayed: Boolean,
    isOffline: Boolean,
    onBack: () -> Unit,
    onPray: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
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

    Surface(
        color = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                PrayDetailTopBar(onBack = onBack)
                when {
                    isLoading -> PrayDetailSkeleton()
                    isOffline ->
                        CDStatePanel(
                            state =
                                DataStateUi.Offline(
                                    title = stringResource(R.string.state_offline_title),
                                    body = stringResource(R.string.state_offline_body),
                                ),
                        )
                    nation == null ->
                        CDStatePanel(
                            state =
                                DataStateUi.Empty(
                                    title = stringResource(R.string.pray_nation_unavailable_title),
                                    body = stringResource(R.string.pray_nation_unavailable_body),
                                    actionLabel = stringResource(R.string.pray_unavailable_cta),
                                    onAction = onBack,
                                ),
                        )
                    else ->
                        NationDetailBody(
                            nation = nation,
                            hasPrayed = hasPrayed,
                            onPray = onPray,
                            onOpenExternalUrl = onOpenExternalUrl,
                        )
                }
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
}

@Composable
private fun NationDetailBody(
    nation: NationToPray,
    hasPrayed: Boolean,
    onPray: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.xs, bottom = CrossdriveTheme.spacing.xxl),
    ) {
        nation.displayPhotoUrl?.let { photoUrl ->
            AsyncImage(
                model = photoUrl,
                contentDescription = nation.name,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.prayNationHeroHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card)),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs)) {
            Text(
                text = nation.name,
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = nationPlaceLine(nation),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            nationFollowersText(nation)?.let { followers ->
                Text(
                    text = followers,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
        PrayRow(
            count = nation.prayedCount,
            hasPrayed = hasPrayed,
            onPray = onPray,
            prominent = true,
        )
        if (nation.facts.isNotEmpty()) {
            NationFactsCard(facts = nation.facts)
        }
        nation.summary?.trim()?.takeIf { it.isNotEmpty() }?.let { summary ->
            Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs)) {
                Text(
                    text = stringResource(R.string.pray_nation_about_title),
                    style = CrossdriveTheme.typography.title3,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = summary,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
            }
        }
        if (nation.prayerPoints.isNotEmpty()) {
            NationPrayerPointsSection(points = nation.prayerPoints)
        }
        JoshuaProjectCredit(
            nation = nation,
            onOpenExternalUrl = onOpenExternalUrl,
        )
    }
}

@Composable
private fun NationFactsCard(facts: List<NationFact>) {
    Surface(
        color = CrossdriveTheme.colors.surface,
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            facts.forEachIndexed { index, fact ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = CrossdriveTheme.spacing.cardPadding,
                                vertical = CrossdriveTheme.spacing.sm,
                            ),
                ) {
                    Text(
                        text = fact.kind.label(),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                    Text(
                        text = fact.value,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                }
                if (index < facts.lastIndex) {
                    HorizontalDivider(
                        thickness = CrossdriveTheme.spacing.hairline,
                        color = CrossdriveTheme.colors.separator,
                        modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.cardPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun NationPrayerPointsSection(points: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm)) {
        Text(
            text = stringResource(R.string.pray_nation_how_to_pray_title),
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        points.forEach { point ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .padding(top = CrossdriveTheme.spacing.xs)
                            .size(CrossdriveTheme.sizes.prayBulletSize)
                            .clip(CircleShape)
                            .background(CrossdriveTheme.colors.accent),
                )
                Text(
                    text = point,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PrayDetailSkeleton() {
    val loadingA11y = stringResource(R.string.pray_loading_a11y)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.sm, bottom = CrossdriveTheme.spacing.xxl)
                .semantics { contentDescription = loadingA11y },
    ) {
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
                    .height(CrossdriveTheme.sizes.praySkeletonTodayHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                    .cdShimmer(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.prayProminentButtonHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                    .cdShimmer(),
        )
    }
}

@Composable
private fun PrayDetailTopBar(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.xs,
                    vertical = CrossdriveTheme.spacing.xxs,
                ),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(CrossdriveTheme.sizes.minTouchTarget),
        ) {
            CDIconView(
                icon = CDIcon.ChevronLeft,
                contentDescription = stringResource(R.string.pray_back_a11y),
                tint = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
            )
        }
    }
}

@Preview(name = "Prayer Request Detail")
@Composable
private fun PrayerRequestScreenPreview() {
    val sample = PraySampleData.guestFeed().requests.first()
    CrossdriveTheme(darkTheme = false) {
        PrayerRequestScreen(
            item = sample,
            hasPrayed = false,
            isOffline = false,
            onBack = {},
            onPray = {},
        )
    }
}

@Preview(name = "Nation Detail")
@Composable
private fun NationDetailScreenPreview() {
    val nation = PraySampleData.guestFeed().nation
    CrossdriveTheme(darkTheme = false) {
        NationDetailScreen(
            nation = nation,
            hasPrayed = false,
            isOffline = false,
            onBack = {},
            onPray = {},
            onOpenExternalUrl = {},
        )
    }
}
