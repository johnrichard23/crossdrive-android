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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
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
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.ProfileSummary
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

/**
 * Profile tab screen matching iOS ProfileView.swift:
 * signed-in member card + Your trips + settings + Sign out, or guest sign-in prompt + settings.
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onSignIn: () -> Unit,
    onOpenNotifications: () -> Unit,
    onMessageCrossDrive: () -> Unit,
    modifier: Modifier = Modifier,
    onEditProfile: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenTrip: (MyTrip) -> Unit = {},
    onSeeAllTrips: () -> Unit = {},
    onSeeOpenEvents: () -> Unit = {},
    onRetryTrips: () -> Unit = {},
    now: Instant = Instant.now(),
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
                    if (state.isSignedIn && state.summary != null) {
                        ProfileMemberCard(
                            summary = state.summary,
                            showTripsCount = state.tripsLoadState.valueOrNull != null,
                            onEditProfile = onEditProfile,
                        )
                        ProfileYourTripsSection(
                            summary = state.summary,
                            tripsLoadState = state.tripsLoadState,
                            now = now,
                            onTripClick = onOpenTrip,
                            onSeeAllTrips = onSeeAllTrips,
                            onSeeOpenEvents = onSeeOpenEvents,
                            onRetryTrips = onRetryTrips,
                        )
                    } else if (state.showSignIn) {
                        GuestSignInPrompt(onSignIn = onSignIn)
                    }

                    ProfileSettingsGroup(
                        isSignedIn = state.isSignedIn,
                        hasMessengerLink = state.hasMessengerLink,
                        onOpenNotifications = onOpenNotifications,
                        onOpenPrivacy = onOpenPrivacy,
                        onMessageCrossDrive = onMessageCrossDrive,
                        onOpenAbout = onOpenAbout,
                    )

                    if (state.isSignedIn) {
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
                            ProfileSettingsRow(
                                icon = null,
                                title = stringResource(R.string.profile_sign_out),
                                trailingIcon = null,
                                enabled = !state.isSigningOut,
                                onClick = onSignOut,
                            )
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
private fun ProfileMemberCard(
    summary: ProfileSummary,
    showTripsCount: Boolean,
    onEditProfile: () -> Unit,
) {
    val displayName = summary.displayName ?: stringResource(R.string.profile_default_name)
    val tripsLine =
        if (summary.totalTrips == 0) {
            stringResource(R.string.profile_trips_none)
        } else {
            pluralStringResource(R.plurals.profile_trips_count, summary.totalTrips, summary.totalTrips)
        }

    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.md,
                        end = CrossdriveTheme.spacing.md,
                        top = CrossdriveTheme.spacing.xl,
                        bottom = CrossdriveTheme.spacing.sm,
                    ),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(CrossdriveTheme.sizes.profileAvatarSize)
                        .clip(CircleShape)
                        .background(CrossdriveTheme.extras.brandSoft)
                        .clearAndSetSemantics {},
            ) {
                if (summary.initials.isEmpty()) {
                    CDIconView(
                        icon = CDIcon.User,
                        contentDescription = null,
                        tint = CrossdriveTheme.extras.onBrandSoft,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
                    )
                } else {
                    Text(
                        text = summary.initials,
                        style = CrossdriveTheme.typography.title1,
                        color = CrossdriveTheme.extras.onBrandSoft,
                    )
                }
            }
            Text(
                text = displayName,
                style = CrossdriveTheme.typography.title2,
                color = CrossdriveTheme.colors.labelPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.sm),
            )
            if (showTripsCount) {
                Text(
                    text = tripsLine,
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = CrossdriveTheme.spacing.tiny),
                )
            }
            TextButton(
                onClick = onEditProfile,
                modifier =
                    Modifier
                        .padding(top = CrossdriveTheme.spacing.xxs)
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.profile_edit),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
private fun ProfileYourTripsSection(
    summary: ProfileSummary,
    tripsLoadState: LoadState<List<MyTrip>>,
    now: Instant,
    onTripClick: (MyTrip) -> Unit,
    onSeeAllTrips: () -> Unit,
    onSeeOpenEvents: () -> Unit,
    onRetryTrips: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = CrossdriveTheme.spacing.cardTopPadding),
        ) {
            Text(
                text = stringResource(R.string.profile_your_trips),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.labelSecondary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (summary.hasMoreTrips) {
                TextButton(
                    onClick = onSeeAllTrips,
                    modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.profile_see_all),
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            }
        }

        when (tripsLoadState) {
            LoadState.Loading -> ProfileTripsSkeleton()
            is LoadState.Loaded ->
                if (summary.trips.isEmpty()) {
                    ProfileTripsMessageCard(
                        body = stringResource(R.string.profile_trips_empty),
                        actionLabel = stringResource(R.string.profile_see_open_events),
                        onAction = onSeeOpenEvents,
                    )
                } else {
                    ProfileTripsRow(
                        trips = summary.trips,
                        now = now,
                        onTripClick = onTripClick,
                    )
                }
            LoadState.Offline,
            is LoadState.Failed,
            ->
                ProfileTripsMessageCard(
                    body = stringResource(R.string.profile_trips_error),
                    actionLabel = stringResource(R.string.state_error_retry),
                    onAction = onRetryTrips,
                )
        }
    }
}

@Composable
private fun ProfileTripsMessageCard(
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.cardTopPadding,
                        end = CrossdriveTheme.spacing.cardTopPadding,
                        top = CrossdriveTheme.spacing.sm,
                        bottom = CrossdriveTheme.spacing.xxs,
                    ),
        ) {
            Text(
                text = body,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            TextButton(
                onClick = onAction,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = actionLabel,
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
private fun GuestSignInPrompt(onSignIn: () -> Unit) {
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
            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.accent),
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

@Composable
private fun ProfileSettingsGroup(
    isSignedIn: Boolean,
    hasMessengerLink: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onMessageCrossDrive: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ProfileSettingsRow(
                icon = CDIcon.Bell,
                title = stringResource(R.string.profile_notifications),
                trailingIcon = CDIcon.ChevronRight,
                onClick = onOpenNotifications,
            )
            if (isSignedIn) {
                HorizontalDivider(
                    color = CrossdriveTheme.colors.surfacePressed,
                    modifier = Modifier.padding(start = CrossdriveTheme.spacing.xxxl),
                )
                ProfileSettingsRow(
                    icon = CDIcon.Document,
                    title = stringResource(R.string.profile_privacy),
                    trailingIcon = CDIcon.ChevronRight,
                    onClick = onOpenPrivacy,
                )
            }
            if (hasMessengerLink) {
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
                    modifier = Modifier.semantics { contentDescription = messengerHint },
                )
            }
            HorizontalDivider(
                color = CrossdriveTheme.colors.surfacePressed,
                modifier = Modifier.padding(start = CrossdriveTheme.spacing.xxxl),
            )
            ProfileSettingsRow(
                icon = CDIcon.Mission,
                title = stringResource(R.string.profile_about),
                trailingIcon = CDIcon.ChevronRight,
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun ProfileSettingsRow(
    icon: CDIcon?,
    title: String,
    trailingIcon: CDIcon?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = CrossdriveTheme.colors.surface,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.profileRowMinHeight)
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
            if (icon != null) {
                CDIconView(
                    icon = icon,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
            Text(
                text = title,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.weight(1f),
            )
            if (trailingIcon != null) {
                CDIconView(
                    icon = trailingIcon,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelTertiary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                )
            }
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

@Preview(name = "Profile Signed In Light")
@Composable
private fun ProfileSignedInLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        ProfileScreen(
            state =
                ProfileUiState.forSession(
                    authenticationOptional = true,
                    isSignedIn = true,
                    userName = "Joy Bañares",
                ),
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
