package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun EntryTopBar(
    showBack: Boolean,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        if (showBack) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .defaultMinSize(
                            minWidth = sizes.minTouchTarget,
                            minHeight = sizes.minTouchTarget,
                        )
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(role = Role.Button, onClick = onBack),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cd_chevron_left),
                    contentDescription = null,
                    tint = colors.accent,
                )
                Text(
                    text = stringResource(R.string.entry_back_email),
                    style = typography.bodyEmphasized,
                    color = colors.accent,
                )
            }
        } else {
            Spacer(modifier = Modifier.size(sizes.minTouchTarget))
        }

        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier =
                Modifier
                    .defaultMinSize(
                        minWidth = sizes.minTouchTarget,
                        minHeight = sizes.minTouchTarget,
                    )
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(role = Role.Button, onClick = onCancel),
        ) {
            Text(
                text = stringResource(R.string.entry_cancel),
                style = typography.bodyEmphasized,
                color = colors.accent,
            )
        }
    }
}

@Composable
internal fun EntryTripChip(
    trip: GateTripContext,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val chipShape = RoundedCornerShape(sizes.tripChipRadius)
    val thumbShape = RoundedCornerShape(sizes.tripChipThumbRadius)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(chipShape)
                .background(colors.surface)
                .border(width = spacing.hairline, color = colors.separator, shape = chipShape)
                .padding(spacing.sm),
    ) {
        if (trip.heroImageUrl != null) {
            AsyncImage(
                model = trip.heroImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(sizes.tripChipThumbSize)
                        .clip(thumbShape)
                        .background(colors.surfacePressed),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .size(sizes.tripChipThumbSize)
                        .clip(thumbShape)
                        .background(colors.surfacePressed),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = trip.title,
                style = typography.headline,
                color = colors.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = trip.subtitle,
                style = typography.footnote,
                color = colors.labelSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun EntryOfflineBanner(modifier: Modifier = Modifier) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val shape = RoundedCornerShape(sizes.tripChipRadius)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfacePressed)
                .border(width = spacing.hairline, color = colors.border, shape = shape)
                .padding(spacing.sm),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cd_globe),
            contentDescription = null,
            tint = colors.labelSecondary,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.entry_offline_title),
                style = typography.footnoteEmphasized,
                color = colors.labelPrimary,
            )
            Text(
                text = stringResource(R.string.entry_offline_body),
                style = typography.footnote,
                color = colors.labelSecondary,
            )
        }
    }
}

@Composable
internal fun EntryErrorCallout(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(sizes.tripChipRadius)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(width = spacing.hairline, color = colors.destructive, shape = shape)
                .padding(spacing.sm),
    ) {
        Text(
            text = message,
            style = typography.footnote,
            color = colors.destructive,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = sizes.minTouchTarget)
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(role = Role.Button, onClick = onAction),
            ) {
                Text(
                    text = actionLabel,
                    style = typography.footnoteEmphasized,
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
internal fun EntryPrimaryButton(
    label: String,
    enabled: Boolean,
    isLoading: Boolean,
    loadingLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val motion = CrossdriveTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val canAnimatePress = enabled && !isLoading && !motion.reducedMotion
    val scale by
        animateFloatAsState(
            targetValue = if (pressed && canAnimatePress) 0.97f else 1f,
            animationSpec = motion.pressSpec(),
            label = "entryPrimaryScale",
        )

    val containerColor =
        when {
            isLoading -> colors.accentLoading
            enabled -> colors.accent
            else -> colors.disabledFill
        }
    val contentColor = if (enabled || isLoading) colors.onAccent else colors.onDisabledFill
    val shape = RoundedCornerShape(radius.button)

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = sizes.primaryButtonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(containerColor)
                .clickable(
                    enabled = enabled && !isLoading,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = spacing.md),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = contentColor,
                strokeWidth = sizes.entrySpinnerStroke,
                modifier = Modifier.size(sizes.entrySpinnerSize),
            )
            Spacer(modifier = Modifier.width(spacing.xs))
            Text(
                text = loadingLabel,
                style = typography.headline,
                color = contentColor,
            )
        } else {
            Text(
                text = label,
                style = typography.headline,
                color = contentColor,
            )
        }
    }
}

@Composable
internal fun EntrySecondaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = CrossdriveTheme.extras
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.button)

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = sizes.primaryButtonHeight)
                .clip(shape)
                .background(extras.brandSoft)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = spacing.md),
    ) {
        Text(
            text = label,
            style = typography.headline,
            color = extras.onBrandSoft,
        )
    }
}

@Composable
internal fun EntryOrDivider(modifier: Modifier = Modifier) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = modifier.fillMaxWidth(),
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = spacing.hairline,
            color = colors.separator,
        )
        Text(
            text = stringResource(R.string.entry_or),
            style = typography.footnote,
            color = colors.labelTertiary,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = spacing.hairline,
            color = colors.separator,
        )
    }
}

@Composable
internal fun EntryHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = typography.title1,
            color = colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = subtitle,
            style = typography.body,
            color = colors.labelSecondary,
        )
    }
}
