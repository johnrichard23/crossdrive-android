package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/** "or", then a round logo button for each provider set up in this build. */
@Composable
internal fun EntrySocialButtons(
    enabled: Boolean,
    onGoogle: (() -> Unit)?,
    onFacebook: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val spacing = CrossdriveTheme.spacing
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        modifier = modifier.fillMaxWidth(),
    ) {
        EntryOrDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.lg, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onGoogle != null) {
                LogoDisc(
                    logo = R.drawable.ic_google_logo,
                    label = stringResource(R.string.entry_continue_with_google),
                    enabled = enabled,
                    onClick = onGoogle,
                )
            }
            if (onFacebook != null) {
                LogoDisc(
                    logo = R.drawable.ic_facebook_logo,
                    label = stringResource(R.string.entry_continue_with_facebook),
                    enabled = enabled,
                    onClick = onFacebook,
                )
            }
        }
    }
}

@Composable
private fun LogoDisc(
    logo: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val motion = CrossdriveTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed && enabled && !motion.reducedMotion) PRESSED_SCALE else 1f,
            animationSpec = motion.pressSpec(),
            label = "entryLogoDiscScale",
        )

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(sizes.primaryButtonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clip(CircleShape)
                .background(if (pressed && enabled) colors.surfacePressed else colors.surface)
                .border(width = spacing.hairline, color = colors.border, shape = CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    ) {
        Image(
            painter = painterResource(logo),
            contentDescription = label,
            modifier = Modifier.size(sizes.iconTab),
        )
    }
}

private const val PRESSED_SCALE = 0.96f
private const val DISABLED_ALPHA = 0.5f
