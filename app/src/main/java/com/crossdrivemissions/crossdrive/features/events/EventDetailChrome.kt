package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.delay

private const val FLOATING_BORDER_ALPHA = 0.5f
private const val FLOATING_PRESSED_SCALE = 0.96f
private const val TOAST_AUTO_DISMISS_MS = 4_000L

@Composable
internal fun EventDetailFloatingTopBar(
    showBackdrop: Boolean,
    source: EventDetailSource,
    event: Event?,
    onBack: () -> Unit,
    onShare: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = CrossdriveTheme.motion
    val backLabel =
        stringResource(
            if (source == EventDetailSource.Events) {
                R.string.event_detail_back_events
            } else {
                R.string.event_detail_back_home
            },
        )
    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showBackdrop,
            enter = fadeIn(animationSpec = motion.enterSpec()),
            exit = fadeOut(animationSpec = motion.exitSpec()),
            modifier = Modifier.matchParentSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize().background(CrossdriveTheme.colors.surface)) {
                HorizontalDivider(
                    thickness = CrossdriveTheme.spacing.hairline,
                    color = CrossdriveTheme.colors.separator,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = CrossdriveTheme.spacing.md, vertical = CrossdriveTheme.spacing.xs),
        ) {
            FloatingCircleButton(
                icon = CDIcon.ChevronLeft,
                contentDescription = backLabel,
                onClick = onBack,
            )
            if (event != null) {
                FloatingCircleButton(
                    icon = CDIcon.Share,
                    contentDescription = stringResource(R.string.event_detail_share),
                    onClick = { onShare(event) },
                )
            }
        }
    }
}

@Composable
private fun FloatingCircleButton(
    icon: CDIcon,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) FLOATING_PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "floatingButtonScale",
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = CrossdriveTheme.colors.surface,
        border =
            BorderStroke(
                width = CrossdriveTheme.spacing.hairline,
                color = CrossdriveTheme.colors.border.copy(alpha = FLOATING_BORDER_ALPHA),
            ),
        shadowElevation = CrossdriveTheme.spacing.xxs,
        modifier =
            Modifier
                .defaultMinSize(
                    minWidth = CrossdriveTheme.sizes.minTouchTarget,
                    minHeight = CrossdriveTheme.sizes.minTouchTarget,
                ).graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
    ) {
        Box(contentAlignment = Alignment.Center) {
            CDIconView(
                icon = icon,
                contentDescription = contentDescription,
                tint = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
            )
        }
    }
}

@Composable
internal fun EventDetailToastOverlay(
    toast: EventDetailToast?,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = CrossdriveTheme.motion
    var displayedToast by remember { mutableStateOf(toast) }
    if (toast != null) {
        displayedToast = toast
    }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(TOAST_AUTO_DISMISS_MS)
            onDismissToast()
        }
    }
    val slideOffset: (Int) -> Int = { fullHeight -> if (motion.reducedMotion) 0 else fullHeight / 2 }

    AnimatedVisibility(
        visible = toast != null,
        enter =
            fadeIn(animationSpec = motion.enterSpec()) +
                slideInVertically(animationSpec = motion.enterSpec(), initialOffsetY = slideOffset),
        exit =
            fadeOut(animationSpec = motion.exitSpec()) +
                slideOutVertically(animationSpec = motion.exitSpec(), targetOffsetY = slideOffset),
        modifier = modifier,
    ) {
        displayedToast?.let { activeToast ->
            Surface(
                shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                color = CrossdriveTheme.extras.pineGround,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = CrossdriveTheme.spacing.md,
                                end = CrossdriveTheme.spacing.xs,
                                top = CrossdriveTheme.spacing.xxs,
                                bottom = CrossdriveTheme.spacing.xxs,
                            ),
                ) {
                    Text(
                        text = detailToastText(activeToast),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.extras.onPine,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onDismissToast,
                        modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.events_toast_dismiss),
                            style = CrossdriveTheme.typography.footnoteEmphasized,
                            color = CrossdriveTheme.extras.accentOnPine,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun detailToastText(toast: EventDetailToast): String =
    when (toast) {
        EventDetailToast.RegisterComingSoon -> stringResource(R.string.event_detail_toast_register)
        EventDetailToast.OpenTripComingSoon -> stringResource(R.string.event_detail_toast_open_trip)
        EventDetailToast.NoMapsApp -> stringResource(R.string.event_detail_toast_no_maps)
    }
