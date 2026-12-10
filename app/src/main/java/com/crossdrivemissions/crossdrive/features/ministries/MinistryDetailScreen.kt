package com.crossdrivemissions.crossdrive.features.ministries

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDMetaRow
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryDetail
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val MINIMUM_GIFT_MINOR = 5_000L

/**
 * Ministry detail screen matching iOS MinistryDetailView.swift and S35-MinistryDetail.dc.html.
 */
@Composable
fun MinistryDetailScreen(
    state: MinistryDetailUiState,
    onBack: () -> Unit,
    onPray: () -> Unit,
    onGive: (Ministry) -> Unit,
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
            LoadState.Loading -> MinistryDetailSkeleton()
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
                                title = stringResource(R.string.ministry_detail_unavailable_title),
                                body = stringResource(R.string.ministry_detail_unavailable_body),
                                actionLabel = stringResource(R.string.ministry_detail_unavailable_cta),
                                onAction = onBack,
                            ),
                    )
                } else {
                    CDStatePanel(
                        state =
                            DataStateUi.Error(
                                title = stringResource(R.string.ministries_error_title),
                                body = stringResource(R.string.ministries_error_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRetry ?: onBack,
                            ),
                    )
                }
            is LoadState.Loaded ->
                LoadedMinistryDetail(
                    detail = loadState.value,
                    hasPrayed = state.hasPrayed,
                    onPray = onPray,
                    onGive = { onGive(loadState.value.ministry) },
                    snackbarHostState = snackbarHostState,
                )
        }

        MinistryDetailBackButton(
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

@Composable
private fun LoadedMinistryDetail(
    detail: MinistryDetail,
    hasPrayed: Boolean,
    onPray: () -> Unit,
    onGive: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val barScrollsInline = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    val ministry = detail.ministry
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
            ) {
                MinistryDetailHero(heroUrl = ministry.heroUrl)
                MinistryDetailIntro(ministry = ministry)
                if (ministry.kind == MinistryKind.School && ministry.fund != null) {
                    MinistryFundDetailProgress(fund = ministry.fund)
                    if (ministry.fund.costs.isNotEmpty()) {
                        MinistryFundCostsSection(costs = ministry.fund.costs)
                    }
                } else {
                    if (detail.photos.isNotEmpty()) {
                        MinistryPhotosSection(photos = detail.photos)
                    }
                    if (detail.updates.isNotEmpty()) {
                        MinistryUpdatesSection(updates = detail.updates)
                    }
                    detail.prayer?.let { prayer ->
                        MinistryPrayerSection(
                            prayer = prayer,
                            hasPrayed = hasPrayed,
                            onPray = onPray,
                        )
                    }
                    detail.need?.let { need ->
                        MinistryNeedSection(need = need)
                    }
                }
                Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.groupGap))
                if (barScrollsInline) {
                    MinistryGiveBar(ministry = ministry, onGive = onGive, pinned = false)
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .then(if (barScrollsInline) Modifier.navigationBarsPadding() else Modifier)
                        .padding(CrossdriveTheme.spacing.screenMargin),
            )
        }
        if (!barScrollsInline) {
            MinistryGiveBar(ministry = ministry, onGive = onGive, pinned = true)
        }
    }
}

@Composable
private fun MinistryDetailBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onBack,
        shape = CircleShape,
        color = CrossdriveTheme.colors.surface,
        shadowElevation = CrossdriveTheme.spacing.xxs,
        modifier =
            modifier
                .statusBarsPadding()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.xs,
                ).size(CrossdriveTheme.sizes.ministryBackButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            CDIconView(
                icon = CDIcon.ChevronLeft,
                contentDescription = stringResource(R.string.ministry_detail_back_a11y),
                tint = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
            )
        }
    }
}

@Composable
private fun MinistryDetailHero(heroUrl: String?) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(CrossdriveTheme.sizes.ministryDetailHeroHeight)
                .background(CrossdriveTheme.colors.surfacePressed),
    ) {
        heroUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MinistryDetailIntro(ministry: Ministry) {
    val isSchool = ministry.kind == MinistryKind.School
    val stamp =
        if (isSchool) {
            stringResource(R.string.ministry_detail_this_school_year)
        } else {
            ministry.schedule?.takeIf { it.isNotBlank() }
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.md,
                ),
    ) {
        stamp?.let { CDDateStamp(text = it) }
        Text(
            text = ministry.name,
            style = CrossdriveTheme.typography.title1,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (ministry.summary.isNotBlank()) {
            Text(
                text = ministry.summary,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
        if (!isSchool) {
            ministry.place?.takeIf { it.isNotBlank() }?.let { place ->
                CDMetaRow(icon = CDIcon.MapPin, text = place)
            }
        }
    }
}

@Composable
private fun MinistryGiveBar(
    ministry: Ministry,
    onGive: () -> Unit,
    pinned: Boolean,
) {
    val isSchool = ministry.kind == MinistryKind.School
    val ctaLabel =
        if (isSchool) {
            stringResource(R.string.ministries_fund_give_cta)
        } else {
            stringResource(R.string.ministry_detail_give_to_ministry, ministry.name)
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(CrossdriveTheme.colors.surface),
    ) {
        if (pinned) {
            HorizontalDivider(color = CrossdriveTheme.colors.separator)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (pinned) Modifier.navigationBarsPadding() else Modifier)
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.cardTopPadding,
                        bottom = CrossdriveTheme.spacing.xs,
                    ),
        ) {
            Button(
                onClick = onGive,
                shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = CrossdriveTheme.colors.accent,
                        contentColor = CrossdriveTheme.colors.onAccent,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight),
            ) {
                Text(
                    text = ctaLabel,
                    style = CrossdriveTheme.typography.buttonLabel,
                )
            }
            if (isSchool) {
                val minimumFormatted = Money(amountMinor = MINIMUM_GIFT_MINOR).formatted
                Text(
                    text = stringResource(R.string.ministry_detail_give_minimum, minimumFormatted),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
    }
}

@Preview(name = "Ministry Detail Light")
@Composable
private fun MinistryDetailLightPreview() {
    val detail = requireNotNull(MinistryDetailSampleData.detailFor("bible-studies"))
    CrossdriveTheme(darkTheme = false) {
        MinistryDetailScreen(
            state = MinistryDetailUiState(loadState = LoadState.Loaded(detail)),
            onBack = {},
            onPray = {},
            onGive = {},
        )
    }
}

@Preview(name = "Ministry Detail School Dark")
@Composable
private fun MinistryDetailSchoolDarkPreview() {
    val detail = requireNotNull(MinistryDetailSampleData.detailFor("school-fund"))
    CrossdriveTheme(darkTheme = true) {
        MinistryDetailScreen(
            state = MinistryDetailUiState(loadState = LoadState.Loaded(detail)),
            onBack = {},
            onPray = {},
            onGive = {},
        )
    }
}

@Preview(name = "Ministry Detail Loading")
@Composable
private fun MinistryDetailLoadingPreview() {
    CrossdriveTheme(darkTheme = false) {
        MinistryDetailScreen(
            state = MinistryDetailUiState(loadState = LoadState.Loading),
            onBack = {},
            onPray = {},
            onGive = {},
        )
    }
}
