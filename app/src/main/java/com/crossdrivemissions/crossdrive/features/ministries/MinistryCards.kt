package com.crossdrivemissions.crossdrive.features.ministries

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val PHOTO_GRID_PRIMARY_WEIGHT = 2f
private const val PHOTO_GRID_SECONDARY_WEIGHT = 1f

/**
 * Bible-study community card: 3-photo mosaic grid over dark Pine ground
 * (matches iOS MinistryCommunityCard and S34-Ministries.dc.html).
 */
@Composable
fun MinistryCommunityCard(
    ministry: Ministry,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val clickableModifier =
        if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }

    Surface(
        shape = cardShape,
        color = CrossdriveTheme.extras.pineGround,
        modifier =
            modifier
                .clip(cardShape)
                .then(clickableModifier)
                .semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MinistryPhotoGrid(urls = ministry.photoUrls)
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = CrossdriveTheme.spacing.md,
                            end = CrossdriveTheme.spacing.md,
                            top = CrossdriveTheme.spacing.sm,
                            bottom = CrossdriveTheme.spacing.md,
                        ),
            ) {
                ministry.schedule?.takeIf { it.isNotBlank() }?.let { schedule ->
                    Text(
                        text = schedule,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.extras.accentOnPine,
                    )
                }
                Text(
                    text = ministry.name,
                    style = CrossdriveTheme.typography.title2,
                    color = CrossdriveTheme.extras.onPine,
                )
                ministry.place?.takeIf { it.isNotBlank() }?.let { place ->
                    Text(
                        text = place,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.extras.onPineMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun MinistryPhotoGrid(urls: List<String>) {
    val gap = CrossdriveTheme.sizes.ministryPhotoGridGap
    val totalHeight = CrossdriveTheme.sizes.ministryPhotoGridRowHeight * 2 + gap
    Row(
        horizontalArrangement = Arrangement.spacedBy(gap),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(totalHeight),
    ) {
        MinistryPhotoTile(
            url = urls.getOrNull(0),
            modifier =
                Modifier
                    .weight(PHOTO_GRID_PRIMARY_WEIGHT)
                    .fillMaxHeight(),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier =
                Modifier
                    .weight(PHOTO_GRID_SECONDARY_WEIGHT)
                    .fillMaxHeight(),
        ) {
            MinistryPhotoTile(
                url = urls.getOrNull(1),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
            MinistryPhotoTile(
                url = urls.getOrNull(2),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
        }
    }
}

@Composable
private fun MinistryPhotoTile(
    url: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(CrossdriveTheme.extras.pineBand),
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * School fund card: photo, Harvest schedule stamp, title, summary, kids progress bar,
 * and optional Give CTA (matches iOS MinistryFundCard and S34-Ministries.dc.html).
 */
@Composable
fun MinistryFundCard(
    ministry: Ministry,
    onClick: (() -> Unit)?,
    onGive: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val headerClickable =
        if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }

    Surface(
        shape = cardShape,
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = modifier.fillMaxWidth().clip(cardShape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(headerClickable)
                        .semantics(mergeDescendants = true) {},
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.sizes.ministryFundPhotoHeight)
                            .background(CrossdriveTheme.colors.surfacePressed),
                ) {
                    ministry.imageUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = CrossdriveTheme.spacing.md,
                                end = CrossdriveTheme.spacing.md,
                                top = CrossdriveTheme.spacing.cardTopPadding,
                                bottom =
                                    if (onGive == null) {
                                        CrossdriveTheme.spacing.md
                                    } else {
                                        CrossdriveTheme.spacing.tiny
                                    },
                            ),
                ) {
                    ministry.schedule?.takeIf { it.isNotBlank() }?.let { schedule ->
                        CDDateStamp(text = schedule)
                    }
                    Text(
                        text = ministry.name,
                        style = CrossdriveTheme.typography.title2,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    if (ministry.summary.isNotBlank()) {
                        Text(
                            text = ministry.summary,
                            style = CrossdriveTheme.typography.subheadline,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                    ministry.fund?.takeIf { it.kidsGoal > 0 }?.let { fund ->
                        MinistryFundProgress(fund = fund)
                    }
                }
            }
            if (onGive != null) {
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
                            .padding(CrossdriveTheme.spacing.md)
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.ministries_fund_give_cta),
                        style = CrossdriveTheme.typography.buttonLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun MinistryFundProgress(fund: MinistryFund) {
    val highlight =
        stringResource(R.string.ministries_fund_progress_highlight, fund.kidsPaid, fund.kidsGoal)
    val fullText = stringResource(R.string.ministries_fund_progress_body, highlight)
    val labelColor = CrossdriveTheme.colors.labelPrimary
    val progressText =
        buildAnnotatedString {
            val start = fullText.indexOf(highlight)
            if (start >= 0) {
                append(fullText.substring(0, start))
                withStyle(SpanStyle(color = labelColor, fontWeight = FontWeight.SemiBold)) {
                    append(highlight)
                }
                append(fullText.substring(start + highlight.length))
            } else {
                append(fullText)
            }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = CrossdriveTheme.spacing.tight),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.ministryFundProgressHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                    .background(CrossdriveTheme.extras.brandSoft)
                    .clearAndSetSemantics {},
        ) {
            if (fund.kidsFraction > 0f) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(fund.kidsFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                            .background(CrossdriveTheme.colors.accent),
                )
            }
        }
        Text(
            text = progressText,
            style = CrossdriveTheme.typography.footnote,
            color = CrossdriveTheme.colors.labelSecondary,
        )
    }
}

/**
 * Skills program card: tall photo, title, partner line, and summary
 * (matches iOS MinistrySkillCard and S34-Ministries.dc.html).
 */
@Composable
fun MinistrySkillCard(
    ministry: Ministry,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val photoShape = RoundedCornerShape(CrossdriveTheme.radius.locationCard)
    val clickableModifier =
        if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
        modifier =
            modifier
                .then(clickableModifier)
                .semantics(mergeDescendants = true) {},
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.ministrySkillPhotoHeight)
                    .clip(photoShape)
                    .background(CrossdriveTheme.colors.surfacePressed),
        ) {
            ministry.imageUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = ministry.name,
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.padding(top = CrossdriveTheme.spacing.xxs),
        )
        ministry.partner?.takeIf { it.isNotBlank() }?.let { partner ->
            Text(
                text = stringResource(R.string.ministries_skill_partner, partner),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.extras.onBrandSoft,
            )
        }
        if (ministry.summary.isNotBlank()) {
            Text(
                text = ministry.summary,
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
internal fun MinistriesSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val loadingLabel = stringResource(R.string.ministries_loading_a11y)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = CrossdriveTheme.spacing.groupGap)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .clearAndSetSemantics {},
        ) {
            repeat(3) {
                Box(
                    modifier =
                        Modifier
                            .width(CrossdriveTheme.sizes.ministrySkeletonChipWidth)
                            .height(CrossdriveTheme.sizes.ministrySkeletonChipHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                            .background(blockColor),
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                    .height(CrossdriveTheme.spacing.xl)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .clearAndSetSemantics {},
        ) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.ministryCommunityCardWidth)
                        .height(CrossdriveTheme.sizes.homeSkeletonStoryHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                        .background(blockColor),
            )
        }
        Box(
            modifier =
                Modifier
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                    .height(CrossdriveTheme.spacing.xl)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
        Box(
            modifier =
                Modifier
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.homeSkeletonTripHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
    }
}

@Preview(name = "Ministries Loading")
@Composable
private fun MinistriesSkeletonPreview() {
    CrossdriveTheme(darkTheme = false) {
        MinistriesSkeleton()
    }
}
