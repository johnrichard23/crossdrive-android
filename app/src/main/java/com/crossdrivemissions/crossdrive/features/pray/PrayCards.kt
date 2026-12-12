package com.crossdrivemissions.crossdrive.features.pray

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.NationFollowers
import com.crossdrivemissions.crossdrive.models.NationToPray
import com.crossdrivemissions.crossdrive.models.PrayerItem
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * The "I prayed" button and today's prayer count, matching iOS PrayCards.swift.
 * Supports three surfaces: default light/dark card, dark pine today card, and prominent detail CTA.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrayRow(
    count: Int,
    hasPrayed: Boolean,
    onPray: () -> Unit,
    modifier: Modifier = Modifier,
    onPine: Boolean = false,
    prominent: Boolean = false,
) {
    val label =
        if (hasPrayed) {
            stringResource(R.string.pray_action_prayed)
        } else {
            stringResource(R.string.pray_action_i_prayed)
        }
    val countText = pluralStringResource(R.plurals.pray_count_today, count, count)
    val countColor =
        if (onPine) CrossdriveTheme.extras.onPineMuted else CrossdriveTheme.colors.labelSecondary

    if (prominent) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier.fillMaxWidth(),
        ) {
            PrayActionPill(
                label = label,
                hasPrayed = hasPrayed,
                onPine = false,
                prominent = true,
                onClick = onPray,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = countText,
                style = CrossdriveTheme.typography.footnote,
                color = countColor,
            )
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = modifier.fillMaxWidth(),
        ) {
            PrayActionPill(
                label = label,
                hasPrayed = hasPrayed,
                onPine = onPine,
                prominent = false,
                onClick = onPray,
            )
            Text(
                text = countText,
                style = CrossdriveTheme.typography.caption1,
                color = countColor,
            )
        }
    }
}

private data class PrayPillColors(
    val container: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val borderColor: androidx.compose.ui.graphics.Color?,
)

@Composable
private fun PrayActionPill(
    label: String,
    hasPrayed: Boolean,
    onPine: Boolean,
    prominent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillColors =
        when {
            hasPrayed ->
                PrayPillColors(
                    container = CrossdriveTheme.extras.brandSoft,
                    content = CrossdriveTheme.extras.onBrandSoft,
                    borderColor = null,
                )
            prominent ->
                PrayPillColors(
                    container = CrossdriveTheme.colors.accent,
                    content = CrossdriveTheme.colors.onAccent,
                    borderColor = null,
                )
            onPine ->
                PrayPillColors(
                    container = CrossdriveTheme.extras.pineBand,
                    content = CrossdriveTheme.extras.onPine,
                    borderColor = CrossdriveTheme.extras.pineLine,
                )
            else ->
                PrayPillColors(
                    container = CrossdriveTheme.colors.surface,
                    content = CrossdriveTheme.colors.accent,
                    borderColor = CrossdriveTheme.colors.border,
                )
        }
    val minHeight =
        if (prominent) {
            CrossdriveTheme.sizes.prayProminentButtonHeight
        } else {
            CrossdriveTheme.sizes.minTouchTarget
        }

    OutlinedButton(
        onClick = onClick,
        enabled = !hasPrayed,
        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
        border = pillColors.borderColor?.let { BorderStroke(CrossdriveTheme.spacing.hairline, it) },
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = pillColors.container,
                contentColor = pillColors.content,
                disabledContainerColor = pillColors.container,
                disabledContentColor = pillColors.content,
            ),
        contentPadding =
            PaddingValues(
                horizontal = CrossdriveTheme.spacing.md,
                vertical = CrossdriveTheme.spacing.xs,
            ),
        modifier = modifier.defaultMinSize(minHeight = minHeight),
    ) {
        CDIconView(
            icon = if (hasPrayed) CDIcon.Check else CDIcon.Pray,
            contentDescription = null,
            modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
        )
        Spacer(modifier = Modifier.width(CrossdriveTheme.spacing.xs))
        Text(
            text = label,
            style = CrossdriveTheme.typography.buttonLabel,
        )
    }
}

@Composable
internal fun PrayTag(
    text: String,
    modifier: Modifier = Modifier,
    onPine: Boolean = false,
) {
    val bgColor = if (onPine) CrossdriveTheme.extras.harvest else CrossdriveTheme.extras.harvestSoft
    val textColor = if (onPine) CrossdriveTheme.extras.onHarvest else CrossdriveTheme.extras.onHarvestSoft

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(CrossdriveTheme.radius.tag))
                .background(bgColor)
                .padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    ) {
        Text(
            text = text,
            style = CrossdriveTheme.typography.caption1,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PrayTodayCard(
    item: PrayerItem,
    hasPrayed: Boolean,
    onPray: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.card)
    Surface(
        color = CrossdriveTheme.extras.pineGround,
        shape = shape,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.extras.lanesOnPine),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier = Modifier.padding(CrossdriveTheme.spacing.cardPadding),
        ) {
            item.cleanTag?.let { tag ->
                PrayTag(text = tag, onPine = true)
            }
            Text(
                text = item.body,
                style = CrossdriveTheme.typography.title3,
                color = CrossdriveTheme.extras.onPine,
            )
            Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.xxs))
            PrayRow(
                count = item.prayedCount,
                hasPrayed = hasPrayed,
                onPray = onPray,
                onPine = true,
            )
        }
    }
}

@Composable
internal fun PrayNationCard(
    nation: NationToPray,
    hasPrayed: Boolean,
    onOpenDetail: () -> Unit,
    onPray: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.card)
    Surface(
        color = CrossdriveTheme.colors.surface,
        shape = shape,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier = Modifier.padding(CrossdriveTheme.spacing.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.button))
                        .clickable(role = Role.Button, onClick = onOpenDetail),
            ) {
                NationThumbnail(nation = nation)
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = nation.name,
                        style = CrossdriveTheme.typography.title3,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    Text(
                        text = nationPlaceLine(nation),
                        style = CrossdriveTheme.typography.subheadline,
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
                CDIconView(
                    icon = CDIcon.ChevronRight,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelTertiary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
            PrayRow(
                count = nation.prayedCount,
                hasPrayed = hasPrayed,
                onPray = onPray,
            )
            JoshuaProjectCredit(
                nation = nation,
                onOpenExternalUrl = onOpenExternalUrl,
            )
        }
    }
}

@Composable
private fun NationThumbnail(nation: NationToPray) {
    val photoShape = RoundedCornerShape(CrossdriveTheme.sizes.prayNationPhotoRadius)
    val photoUrl = nation.displayPhotoUrl
    if (photoUrl != null) {
        AsyncImage(
            model = photoUrl,
            contentDescription = nation.name,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(CrossdriveTheme.sizes.prayNationPhotoSize)
                    .clip(photoShape),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(CrossdriveTheme.sizes.prayNationPhotoSize)
                    .clip(photoShape)
                    .background(CrossdriveTheme.extras.brandSoft),
        ) {
            CDIconView(
                icon = CDIcon.People,
                contentDescription = null,
                tint = CrossdriveTheme.extras.onBrandSoft,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JoshuaProjectCredit(
    nation: NationToPray,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (nation.displayPhotoUrl != null) {
            nation.cleanPhotoCredit?.let { credit ->
                Text(
                    text = stringResource(R.string.pray_nation_photo_credit, credit),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.colors.labelTertiary,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.pray_nation_jp_prefix),
                style = CrossdriveTheme.typography.caption1,
                color = CrossdriveTheme.colors.labelTertiary,
            )
            Text(
                text = stringResource(R.string.pray_nation_jp_name),
                style =
                    CrossdriveTheme.typography.caption1.copy(
                        textDecoration = TextDecoration.Underline,
                    ),
                color = CrossdriveTheme.colors.accent,
                modifier =
                    Modifier.clickable(
                        role = Role.Button,
                        onClick = { onOpenExternalUrl(JOSHUA_PROJECT_URL) },
                    ),
            )
            nation.safeReadMoreUrl?.let { readMoreUrl ->
                Text(
                    text = "·",
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.colors.labelTertiary,
                )
                Text(
                    text = stringResource(R.string.pray_nation_jp_read_more),
                    style =
                        CrossdriveTheme.typography.caption1.copy(
                            textDecoration = TextDecoration.Underline,
                        ),
                    color = CrossdriveTheme.colors.accent,
                    modifier =
                        Modifier.clickable(
                            role = Role.Button,
                            onClick = { onOpenExternalUrl(readMoreUrl) },
                        ),
                )
            }
        }
    }
}

@Composable
internal fun PrayRequestCard(
    item: PrayerItem,
    hasPrayed: Boolean,
    onOpen: () -> Unit,
    onPray: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val postedLabel = item.postedAge()?.label()
    val authorLine =
        if (postedLabel != null) {
            stringResource(R.string.pray_request_author_posted, postedLabel)
        } else {
            stringResource(R.string.pray_request_author)
        }

    Surface(
        color = CrossdriveTheme.colors.surface,
        shape = shape,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier =
            modifier
                .width(CrossdriveTheme.sizes.prayRequestCardWidth)
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.prayRequestCardMinHeight)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onOpen),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier = Modifier.padding(CrossdriveTheme.spacing.cardPadding),
        ) {
            item.cleanTag?.let { tag ->
                PrayTag(text = tag)
            }
            Text(
                text = item.body,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = authorLine,
                style = CrossdriveTheme.typography.caption1,
                color = CrossdriveTheme.colors.labelTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PrayRow(
                count = item.prayedCount,
                hasPrayed = hasPrayed,
                onPray = onPray,
            )
        }
    }
}

@Composable
internal fun nationPlaceLine(nation: NationToPray): String {
    val pop = nation.formattedPopulation
    return if (pop != null) {
        stringResource(R.string.pray_nation_place_line, nation.country, pop)
    } else {
        nation.country
    }
}

@Composable
internal fun nationFollowersText(nation: NationToPray): String? =
    when (val followers = nation.followersLine) {
        null -> null
        NationFollowers.VeryFew -> stringResource(R.string.pray_nation_followers_very_few)
        is NationFollowers.AboutInHundred ->
            stringResource(R.string.pray_nation_followers_about, followers.perHundred)
    }
