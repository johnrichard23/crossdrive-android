package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Four-state data panel matching docs/design-system.md §14 ("State view (text only)" + layout skeleton).
 */
@Composable
fun CDStatePanel(
    state: DataStateUi,
    modifier: Modifier = Modifier,
) {
    when (state) {
        DataStateUi.Loading -> CDSkeletonPanel(modifier = modifier)
        is DataStateUi.Empty ->
            CDTextStateView(
                title = state.title,
                body = state.body,
                actionLabel = state.actionLabel,
                primaryFilled = false,
                onAction = state.onAction,
                modifier = modifier,
            )
        is DataStateUi.Error ->
            CDTextStateView(
                title = state.title,
                body = state.body,
                actionLabel = state.retryLabel,
                primaryFilled = true,
                onAction = state.onRetry,
                modifier = modifier,
            )
        is DataStateUi.Offline ->
            CDTextStateView(
                title = state.title,
                body = state.body,
                actionLabel = state.retryLabel,
                primaryFilled = false,
                onAction = state.onRetry,
                modifier = modifier,
            )
    }
}

@Composable
private fun CDSkeletonPanel(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val lineShape = RoundedCornerShape(CrossdriveTheme.radius.control)

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            modifier
                .fillMaxSize()
                .padding(CrossdriveTheme.spacing.screenMargin)
                .semantics { contentDescription = loadingLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                    .height(CrossdriveTheme.spacing.xl)
                    .background(blockColor, lineShape),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.skeletonHeroHeight)
                    .background(blockColor, cardShape),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                    .background(blockColor, lineShape),
        )
        Box(
            modifier =
                Modifier
                    .width(CrossdriveTheme.sizes.stateBodyMaxWidth)
                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                    .background(blockColor, lineShape),
        )
    }
}

@Composable
private fun CDTextStateView(
    title: String,
    body: String,
    actionLabel: String?,
    primaryFilled: Boolean,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxSize()
                .padding(CrossdriveTheme.spacing.screenMargin),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = CrossdriveTheme.sizes.stateBodyMaxWidth),
        ) {
            Text(
                text = title,
                style = CrossdriveTheme.typography.stateTitle,
                color = CrossdriveTheme.colors.labelPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.xs))
            Text(
                text = body,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.lg))
                val minSizeModifier =
                    Modifier.defaultMinSize(
                        minWidth = CrossdriveTheme.sizes.minTouchTarget,
                        minHeight = CrossdriveTheme.sizes.minTouchTarget,
                    )
                if (primaryFilled) {
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = CrossdriveTheme.colors.accent,
                                contentColor = CrossdriveTheme.colors.onAccent,
                            ),
                        modifier = minSizeModifier,
                    ) {
                        Text(
                            text = actionLabel,
                            style = CrossdriveTheme.typography.buttonLabel,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onAction,
                        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                        border =
                            BorderStroke(
                                width = CrossdriveTheme.spacing.hairline,
                                color = CrossdriveTheme.colors.labelPrimary,
                            ),
                        colors =
                            ButtonDefaults.outlinedButtonColors(
                                contentColor = CrossdriveTheme.colors.labelPrimary,
                            ),
                        modifier = minSizeModifier,
                    ) {
                        Text(
                            text = actionLabel,
                            style = CrossdriveTheme.typography.buttonLabel,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dark offline notice shown above the bottom navigation bar when cached content stays on screen.
 */
@Composable
fun CDOfflineBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.xs,
                ).background(
                    color = CrossdriveTheme.extras.pineGround,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                ).padding(
                    horizontal = CrossdriveTheme.spacing.md,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
    ) {
        Text(
            text = message,
            style = CrossdriveTheme.typography.subheadline,
            color = CrossdriveTheme.extras.onPine,
        )
    }
}

@Preview(name = "CDStatePanel Empty Light")
@Composable
private fun CDStatePanelEmptyPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDStatePanel(
                state =
                    DataStateUi.Empty(
                        title = "No events yet",
                        body = "Mission trips and camps across Bicol will appear here as soon as dates open.",
                    ),
            )
        }
    }
}

@Preview(name = "CDStatePanel Error Dark Large Font", fontScale = 2.0f)
@Composable
private fun CDStatePanelErrorDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDStatePanel(
                state =
                    DataStateUi.Error(
                        title = "Something went wrong",
                        body = "Check your connection and try again.",
                        retryLabel = "Try again",
                        onRetry = {},
                    ),
            )
        }
    }
}
