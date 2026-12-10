package com.crossdrivemissions.crossdrive.features.ministries

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.models.MinistryFundCost
import com.crossdrivemissions.crossdrive.models.MinistryNeed
import com.crossdrivemissions.crossdrive.models.MinistryPhoto
import com.crossdrivemissions.crossdrive.models.MinistryPrayer
import com.crossdrivemissions.crossdrive.models.MinistryUpdate
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlin.math.roundToInt

private const val PERCENT_MULTIPLIER = 100

@Composable
internal fun MinistryPhotosSection(photos: List<MinistryPhoto>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Text(
            text = stringResource(R.string.ministry_detail_photos_title),
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier =
                Modifier
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .semantics { heading() },
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
            contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(photos, key = { it.url }) { photo ->
                val shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard)
                AsyncImage(
                    model = photo.url,
                    contentDescription = photo.caption.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(
                                width = CrossdriveTheme.sizes.ministryPhotoCardWidth,
                                height = CrossdriveTheme.sizes.ministryPhotoCardHeight,
                            ).clip(shape)
                            .background(CrossdriveTheme.colors.surfacePressed),
                )
            }
        }
        Text(
            text = stringResource(R.string.ministry_detail_photos_consent),
            style = CrossdriveTheme.typography.footnote,
            color = CrossdriveTheme.colors.labelSecondary,
            modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
        )
    }
}

@Composable
internal fun MinistryUpdatesSection(updates: List<MinistryUpdate>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Text(
            text = stringResource(R.string.ministry_detail_updates_title),
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        updates.forEach { update ->
            Surface(
                shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
                color = CrossdriveTheme.colors.surface,
                border =
                    BorderStroke(
                        CrossdriveTheme.spacing.hairline,
                        CrossdriveTheme.colors.separator,
                    ),
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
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
                    update.imageUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(CrossdriveTheme.sizes.ministryUpdateThumbSize)
                                    .clip(RoundedCornerShape(CrossdriveTheme.sizes.ministryUpdateThumbRadius))
                                    .background(CrossdriveTheme.colors.surfacePressed),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                        modifier = Modifier.weight(1f),
                    ) {
                        update.dateLabel?.let { date ->
                            Text(
                                text = date,
                                style = CrossdriveTheme.typography.footnote,
                                color = CrossdriveTheme.colors.labelSecondary,
                            )
                        }
                        Text(
                            text = update.text,
                            style = CrossdriveTheme.typography.subheadline,
                            color = CrossdriveTheme.colors.labelPrimary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MinistryPrayerSection(
    prayer: MinistryPrayer,
    hasPrayed: Boolean,
    onPray: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Text(
            text = stringResource(R.string.ministry_detail_pray_title),
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
            color = CrossdriveTheme.colors.surface,
            border =
                BorderStroke(
                    CrossdriveTheme.spacing.hairline,
                    CrossdriveTheme.colors.separator,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                modifier =
                    Modifier.padding(
                        horizontal = CrossdriveTheme.spacing.md,
                        vertical = CrossdriveTheme.spacing.cardTopPadding,
                    ),
            ) {
                Text(
                    text = prayer.body,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text =
                            pluralStringResource(
                                R.plurals.ministry_detail_prayed_count,
                                prayer.prayedCount,
                                prayer.prayedCount,
                            ),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    OutlinedButton(
                        onClick = onPray,
                        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                        border =
                            BorderStroke(
                                CrossdriveTheme.spacing.borderEmphasis,
                                if (hasPrayed) CrossdriveTheme.colors.accent else CrossdriveTheme.colors.labelSecondary,
                            ),
                        modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Text(
                            text =
                                stringResource(
                                    if (hasPrayed) {
                                        R.string.ministry_detail_prayed_button
                                    } else {
                                        R.string.ministry_detail_pray_button
                                    },
                                ),
                            style = CrossdriveTheme.typography.subheadline,
                            color =
                                if (hasPrayed) {
                                    CrossdriveTheme.colors.accent
                                } else {
                                    CrossdriveTheme.colors.labelPrimary
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MinistryNeedSection(need: MinistryNeed) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Text(
            text = stringResource(R.string.ministry_detail_need_title),
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
            color = CrossdriveTheme.colors.surface,
            border =
                BorderStroke(
                    CrossdriveTheme.spacing.hairline,
                    CrossdriveTheme.colors.separator,
                ),
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                modifier =
                    Modifier.padding(
                        horizontal = CrossdriveTheme.spacing.md,
                        vertical = CrossdriveTheme.spacing.cardTopPadding,
                    ),
            ) {
                Text(
                    text = need.title,
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                ) {
                    Text(
                        text = need.raised.formatted,
                        style = CrossdriveTheme.typography.title2,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    Text(
                        text = stringResource(R.string.ministry_detail_raised_of, need.goal.formatted),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.spacing.progressBarHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                            .background(CrossdriveTheme.colors.surfacePressed)
                            .clearAndSetSemantics {},
                ) {
                    if (need.fraction > 0f) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(need.fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                                    .background(CrossdriveTheme.colors.accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MinistryFundDetailProgress(fund: MinistryFund) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .semantics(mergeDescendants = true) {},
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier = Modifier.padding(CrossdriveTheme.spacing.cardTopPadding),
        ) {
            val raised = fund.raised
            val goal = fund.goal
            if (raised != null && goal != null) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = raised.formatted,
                        style = CrossdriveTheme.typography.title1,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    Text(
                        text = "${(fund.fraction * PERCENT_MULTIPLIER).roundToInt()}%",
                        style = CrossdriveTheme.typography.headline,
                        color = CrossdriveTheme.extras.onBrandSoft,
                    )
                }
                Text(
                    text = stringResource(R.string.ministry_detail_fund_raised_of_year, goal.formatted),
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = CrossdriveTheme.spacing.xxs)
                            .height(CrossdriveTheme.sizes.ministryFundProgressHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                            .background(CrossdriveTheme.extras.meterTrack)
                            .clearAndSetSemantics {},
                ) {
                    if (fund.fraction > 0f) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(fund.fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                                    .background(CrossdriveTheme.colors.accent),
                        )
                    }
                }
            }
            val kidsHighlight =
                stringResource(R.string.ministries_fund_progress_highlight, fund.kidsPaid, fund.kidsGoal)
            val kidsText =
                boldHighlightText(
                    full = stringResource(R.string.ministry_detail_fund_kids_paid, kidsHighlight),
                    highlight = kidsHighlight,
                    highlightColor = CrossdriveTheme.colors.labelPrimary,
                )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = kidsText,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
                fund.toGo?.let { toGo ->
                    val toGoFormatted = toGo.formatted
                    Text(
                        text =
                            boldHighlightText(
                                full = stringResource(R.string.ministry_detail_fund_to_go, toGoFormatted),
                                highlight = toGoFormatted,
                                highlightColor = CrossdriveTheme.colors.labelPrimary,
                            ),
                        style = CrossdriveTheme.typography.footnote,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MinistryFundCostsSection(costs: List<MinistryFundCost>) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Text(
            text = stringResource(R.string.ministry_detail_fund_costs_title),
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier =
                Modifier
                    .padding(bottom = CrossdriveTheme.spacing.xxs)
                    .semantics { heading() },
        )
        costs.forEach { cost ->
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = CrossdriveTheme.spacing.gridGap)
                        .semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = cost.title,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                Text(
                    text = cost.amount.formatted,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
            }
            HorizontalDivider(color = CrossdriveTheme.colors.separator)
        }
    }
}

@Composable
internal fun MinistryDetailSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = CrossdriveTheme.spacing.groupGap)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.ministryDetailHeroHeight)
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = CrossdriveTheme.spacing.screenMargin,
                        vertical = CrossdriveTheme.spacing.md,
                    ).clearAndSetSemantics {},
        ) {
            SkeletonBlock(
                width = CrossdriveTheme.sizes.ministrySkeletonStampWidth,
                height = CrossdriveTheme.sizes.ministrySkeletonStampHeight,
            )
            SkeletonBlock(
                width = CrossdriveTheme.sizes.ministrySkeletonTitleWidth,
                height = CrossdriveTheme.sizes.ministrySkeletonTitleHeight,
            )
            SkeletonBlock(height = CrossdriveTheme.sizes.skeletonLineHeight)
            SkeletonBlock(
                width = CrossdriveTheme.sizes.ministrySkeletonLineWidth,
                height = CrossdriveTheme.sizes.skeletonLineHeight,
            )
            SkeletonBlock(
                width = CrossdriveTheme.sizes.skeletonTitleWidth,
                height = CrossdriveTheme.sizes.skeletonLineHeight,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.gridGap),
            ) {
                repeat(2) {
                    Box(
                        modifier =
                            Modifier
                                .size(
                                    width = CrossdriveTheme.sizes.ministryPhotoCardWidth,
                                    height = CrossdriveTheme.sizes.ministryPhotoCardHeight,
                                ).clip(RoundedCornerShape(CrossdriveTheme.radius.locationCard))
                                .background(blockColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonBlock(
    height: androidx.compose.ui.unit.Dp,
    width: androidx.compose.ui.unit.Dp? = null,
) {
    val widthModifier = if (width != null) Modifier.width(width) else Modifier.fillMaxWidth()
    Box(
        modifier =
            widthModifier
                .height(height)
                .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                .background(CrossdriveTheme.colors.surfacePressed),
    )
}

private fun boldHighlightText(
    full: String,
    highlight: String,
    highlightColor: androidx.compose.ui.graphics.Color,
) = buildAnnotatedString {
    val start = full.indexOf(highlight)
    if (start >= 0) {
        append(full.substring(0, start))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold)) {
            append(highlight)
        }
        append(full.substring(start + highlight.length))
    } else {
        append(full)
    }
}
