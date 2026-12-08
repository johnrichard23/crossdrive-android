package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Guest-first Profile tab screen (matches iOS ProfileView.swift guest layout):
 * guest sign-in prompt and settings rows (Notifications, Message CrossDrive).
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onSignIn: () -> Unit,
    onOpenNotifications: () -> Unit,
    onMessageCrossDrive: () -> Unit,
    modifier: Modifier = Modifier,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.tab_profile),
            style = CrossdriveTheme.typography.largeTitle,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier =
                Modifier
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                        bottom = CrossdriveTheme.spacing.sm,
                    ).semantics { heading() },
        )

        if (state.isLoading) {
            ProfileSkeleton(modifier = Modifier.weight(1f))
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = CrossdriveTheme.spacing.screenMargin,
                            end = CrossdriveTheme.spacing.screenMargin,
                            top = CrossdriveTheme.spacing.xs,
                            bottom = CrossdriveTheme.spacing.groupGap,
                        ),
            ) {
                if (state.showSignIn) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = CrossdriveTheme.spacing.xl,
                                    vertical = CrossdriveTheme.spacing.xxl,
                                ),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_guest_title),
                            style = CrossdriveTheme.typography.title2,
                            color = CrossdriveTheme.colors.labelPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.profile_guest_body),
                            style = CrossdriveTheme.typography.body,
                            color = CrossdriveTheme.colors.labelSecondary,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = onSignIn,
                            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                            border =
                                BorderStroke(
                                    CrossdriveTheme.spacing.hairline,
                                    CrossdriveTheme.colors.accent,
                                ),
                            modifier =
                                Modifier
                                    .padding(top = CrossdriveTheme.spacing.sm)
                                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_sign_in),
                                style = CrossdriveTheme.typography.buttonLabel,
                                color = CrossdriveTheme.colors.accent,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(CrossdriveTheme.radius.card),
                    color = CrossdriveTheme.colors.surface,
                    border =
                        BorderStroke(
                            CrossdriveTheme.spacing.hairline,
                            CrossdriveTheme.colors.separator,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfileSettingsRow(
                            icon = CDIcon.Bell,
                            title = stringResource(R.string.profile_notifications),
                            trailingIcon = CDIcon.ChevronRight,
                            onClick = onOpenNotifications,
                        )
                        if (state.hasMessengerLink) {
                            HorizontalDivider(
                                color = CrossdriveTheme.colors.surfacePressed,
                                modifier = Modifier.padding(start = CrossdriveTheme.spacing.xxxl),
                            )
                            val messengerHint = stringResource(R.string.profile_message_a11y_hint)
                            ProfileSettingsRow(
                                icon = CDIcon.Message,
                                title = stringResource(R.string.profile_message_crossdrive),
                                trailingIcon = CDIcon.ArrowRight,
                                onClick = onMessageCrossDrive,
                                modifier =
                                    Modifier.semantics {
                                        contentDescription = messengerHint
                                    },
                            )
                        }
                    }
                }
            }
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

@Composable
private fun ProfileSettingsRow(
    icon: CDIcon,
    title: String,
    trailingIcon: CDIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = CrossdriveTheme.colors.surface,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.cardTopPadding,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
        ) {
            CDIconView(
                icon = icon,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelSecondary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
            )
            Text(
                text = title,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.weight(1f),
            )
            CDIconView(
                icon = trailingIcon,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelTertiary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
            )
        }
    }
}

@Composable
private fun ProfileSkeleton(modifier: Modifier = Modifier) {
    val blockColor = CrossdriveTheme.colors.surfacePressed
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(CrossdriveTheme.spacing.screenMargin)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = CrossdriveTheme.spacing.xxl)
                    .clearAndSetSemantics {},
        ) {
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                        .height(CrossdriveTheme.spacing.xl)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .background(blockColor),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.skeletonLineHeight)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .background(blockColor),
            )
            Box(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                        .height(CrossdriveTheme.sizes.minTouchTarget)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.button))
                        .background(blockColor),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.skeletonHeroHeight)
                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                    .background(blockColor)
                    .clearAndSetSemantics {},
        )
    }
}

@Preview(name = "Profile Guest Light")
@Composable
private fun ProfileGuestLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        ProfileScreen(
            state = ProfileUiState(),
            onSignIn = {},
            onOpenNotifications = {},
            onMessageCrossDrive = {},
        )
    }
}

@Preview(name = "Profile Guest Dark")
@Composable
private fun ProfileGuestDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        ProfileScreen(
            state = ProfileUiState(),
            onSignIn = {},
            onOpenNotifications = {},
            onMessageCrossDrive = {},
        )
    }
}

@Preview(name = "Profile Loading")
@Composable
private fun ProfileLoadingPreview() {
    CrossdriveTheme(darkTheme = false) {
        ProfileScreen(
            state = ProfileUiState(isLoading = true),
            onSignIn = {},
            onOpenNotifications = {},
            onMessageCrossDrive = {},
        )
    }
}
