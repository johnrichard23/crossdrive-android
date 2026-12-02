package com.crossdrivemissions.crossdrive.features.entry

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun EntryTopBar(
    backLabel: String?,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
        if (backLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .defaultMinSize(
                            minWidth = sizes.minTouchTarget,
                            minHeight = sizes.minTouchTarget,
                        )
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(enabled = enabled, role = Role.Button, onClick = onBack),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cd_chevron_left),
                    contentDescription = null,
                    tint = if (enabled) colors.accent else colors.labelTertiary,
                )
                Text(
                    text = backLabel,
                    style = typography.bodyEmphasized,
                    color = if (enabled) colors.accent else colors.labelTertiary,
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
                    .clickable(enabled = enabled, role = Role.Button, onClick = onCancel),
        ) {
            Text(
                text = stringResource(R.string.entry_cancel),
                style = typography.bodyEmphasized,
                color = if (enabled) colors.accent else colors.labelTertiary,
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
                .padding(spacing.sm)
                .semantics(mergeDescendants = true) {},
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
            if (trip.subtitle.isNotEmpty()) {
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
}

@Composable
internal fun EntryStatusLine(
    @DrawableRes iconRes: Int,
    text: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val contentColor = if (isError) colors.destructive else colors.labelSecondary

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier =
                Modifier
                    .padding(top = spacing.tiny)
                    .size(sizes.iconMeta),
        )
        Text(
            text = text,
            style = typography.footnote,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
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
    val containerColor =
        when {
            isLoading -> colors.accentLoading
            enabled -> colors.accent
            else -> colors.disabledFill
        }
    val pressedContainerColor = if (enabled && !isLoading) colors.accentPressed else containerColor
    val contentColor = if (enabled || isLoading) colors.onAccent else colors.onDisabledFill

    EntryActionButtonSurface(
        label = if (isLoading) loadingLabel else label,
        containerColor = containerColor,
        pressedContainerColor = pressedContainerColor,
        contentColor = contentColor,
        borderColor = null,
        enabled = enabled,
        isLoading = isLoading,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun EntrySecondaryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = CrossdriveTheme.extras
    EntryActionButtonSurface(
        label = label,
        containerColor = extras.brandSoft,
        pressedContainerColor = extras.brandSoftPressed,
        contentColor = extras.onBrandSoft,
        borderColor = null,
        enabled = enabled,
        isLoading = false,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun EntryOutlineButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val colors = CrossdriveTheme.colors
    val contentColor = if (enabled || isLoading) colors.labelPrimary else colors.onDisabledFill

    EntryActionButtonSurface(
        label = label,
        containerColor = colors.surface,
        pressedContainerColor = colors.surfacePressed,
        contentColor = contentColor,
        borderColor = colors.border,
        enabled = enabled,
        isLoading = isLoading,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun EntryActionButtonSurface(
    label: String,
    containerColor: Color,
    pressedContainerColor: Color,
    contentColor: Color,
    borderColor: Color?,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            label = "entryButtonScale",
        )
    val resolvedFill = if (pressed && enabled && !isLoading) pressedContainerColor else containerColor
    val shape = RoundedCornerShape(radius.button)
    val baseModifier =
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = sizes.primaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(resolvedFill)
    val borderedModifier =
        if (borderColor != null) {
            baseModifier.border(width = spacing.hairline, color = borderColor, shape = shape)
        } else {
            baseModifier
        }

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            borderedModifier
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
        }
        Text(
            text = label,
            style = typography.headline,
            color = contentColor,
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
    subtitle: AnnotatedString,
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

@Composable
internal fun EntryPrivacyCheckbox(
    checked: Boolean,
    hasError: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val boxShape = RoundedCornerShape(radius.tag)
    val borderColor =
        when {
            checked -> colors.accent
            hasError -> colors.destructive
            else -> colors.border
        }
    val agreedLabel = stringResource(R.string.entry_agreed)
    val notAgreedLabel = stringResource(R.string.entry_not_agreed)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Checkbox,
                        onValueChange = { onToggle() },
                    )
                    .semantics {
                        stateDescription = if (checked) agreedLabel else notAgreedLabel
                    }
                    .padding(vertical = spacing.xs),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(sizes.iconTab)
                        .clip(boxShape)
                        .background(if (checked) colors.accent else colors.surface)
                        .border(
                            width = spacing.borderEmphasis,
                            color = borderColor,
                            shape = boxShape,
                        ),
            ) {
                if (checked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cd_check),
                        contentDescription = null,
                        tint = colors.onAccent,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.entry_privacy_agreement),
                    style = typography.footnote,
                    color = colors.labelPrimary,
                )
                if (hasError) {
                    Text(
                        text = stringResource(R.string.entry_privacy_error),
                        style = typography.footnote,
                        color = colors.destructive,
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .padding(start = sizes.iconTab + spacing.sm)
                    .defaultMinSize(minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onPrivacyClick,
                    ),
        ) {
            Text(
                text = stringResource(R.string.entry_privacy_link),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }
    }
}
