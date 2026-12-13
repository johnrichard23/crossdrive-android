package com.crossdrivemissions.crossdrive.features.profile

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDOfflineBanner
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.models.MemberProfile
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val DISABLED_ALPHA = 0.55f

/**
 * Privacy and data (S29 / iOS PrivacyDataView.swift):
 * what we keep, Request my data by email, Privacy policy, and Delete my account.
 */
@Composable
fun PrivacyDataScreen(
    state: PrivacyDataUiState,
    isOffline: Boolean,
    onBack: () -> Unit,
    onRequestData: (String) -> Unit,
    onOpenPrivacyPolicy: (String) -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
    contactEmail: String? = CONTACT_EMAIL,
    privacyPolicyUrl: String? = PRIVACY_POLICY_URL,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmsDelete by remember { mutableStateOf(false) }

    BackHandler(enabled = state.isDeleting) {
        // Leaving mid-delete would hide whether it worked.
    }

    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Scaffold(
        topBar = {
            if (!state.isDeleting) {
                ProfileSubscreenTopBar(
                    title = stringResource(R.string.profile_privacy),
                    onBack = onBack,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                        bottom = CrossdriveTheme.spacing.groupGap,
                    ),
        ) {
            if (isOffline) {
                CDOfflineBanner(message = stringResource(R.string.privacy_offline_delete))
            }
            Text(
                text = stringResource(R.string.privacy_intro),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            PrivacyDataLinksGroup(
                contactEmail = contactEmail,
                privacyPolicyUrl = privacyPolicyUrl,
                onRequestData = onRequestData,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            )
            PrivacyDeleteSection(
                isDeleting = state.isDeleting,
                deleteFailed = state.deleteFailed,
                isOffline = isOffline,
                onRequestDelete = { confirmsDelete = true },
            )
        }
    }

    if (confirmsDelete) {
        AlertDialog(
            onDismissRequest = { confirmsDelete = false },
            title = {
                Text(
                    text = stringResource(R.string.privacy_delete_confirm_title),
                    style = CrossdriveTheme.typography.title3,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.privacy_delete_confirm_body),
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmsDelete = false
                        onDeleteAccount()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.privacy_delete_action),
                        color = CrossdriveTheme.colors.destructive,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmsDelete = false }) {
                    Text(
                        text = stringResource(R.string.privacy_delete_keep),
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            },
        )
    }
}

@Composable
private fun PrivacyDataLinksGroup(
    contactEmail: String?,
    privacyPolicyUrl: String?,
    onRequestData: (String) -> Unit,
    onOpenPrivacyPolicy: (String) -> Unit,
) {
    val requestUri = remember(contactEmail) { PrivacyDataViewModel.dataRequestMailto(contactEmail) }
    val safePolicy =
        remember(privacyPolicyUrl) {
            privacyPolicyUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
        }
    if (requestUri == null && safePolicy == null) return

    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (requestUri != null) {
                val mailHint = stringResource(R.string.privacy_request_mail_hint)
                PrivacyOptionRow(
                    icon = CDIcon.Mail,
                    title = stringResource(R.string.privacy_request_data),
                    detail = stringResource(R.string.privacy_request_data_detail),
                    trailingIcon = null,
                    onClick = { onRequestData(requestUri) },
                    modifier = Modifier.semantics { stateDescription = mailHint },
                )
            }
            if (safePolicy != null) {
                if (requestUri != null) {
                    HorizontalDivider(
                        color = CrossdriveTheme.colors.surfacePressed,
                        modifier = Modifier.padding(start = CrossdriveTheme.spacing.xxxl),
                    )
                }
                val browserHint = stringResource(R.string.contact_legal_opens_browser_hint)
                PrivacyOptionRow(
                    icon = CDIcon.Document,
                    title = stringResource(R.string.contact_legal_privacy),
                    detail = null,
                    trailingIcon = CDIcon.ChevronRight,
                    onClick = { onOpenPrivacyPolicy(safePolicy) },
                    modifier = Modifier.semantics { stateDescription = browserHint },
                )
            }
        }
    }
}

@Composable
private fun PrivacyOptionRow(
    icon: CDIcon,
    title: String,
    detail: String?,
    trailingIcon: CDIcon?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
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
                    vertical = CrossdriveTheme.spacing.gridGap,
                ),
        ) {
            CDIconView(
                icon = icon,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelSecondary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            }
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
private fun PrivacyDeleteSection(
    isDeleting: Boolean,
    deleteFailed: Boolean,
    isOffline: Boolean,
    onRequestDelete: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.gridGap),
    ) {
        Surface(
            shape = RoundedCornerShape(CrossdriveTheme.radius.card),
            color = CrossdriveTheme.colors.surface,
            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isDeleting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.profileRowMinHeight)
                            .padding(horizontal = CrossdriveTheme.spacing.cardTopPadding)
                            .semantics(mergeDescendants = true) {},
                ) {
                    CircularProgressIndicator(
                        strokeWidth = CrossdriveTheme.sizes.entrySpinnerStroke,
                        color = CrossdriveTheme.colors.labelSecondary,
                        modifier = Modifier.size(CrossdriveTheme.sizes.entrySpinnerSize),
                    )
                    Text(
                        text = stringResource(R.string.privacy_deleting),
                        style = CrossdriveTheme.typography.body,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            } else {
                Surface(
                    onClick = onRequestDelete,
                    enabled = !isOffline,
                    color = CrossdriveTheme.colors.surface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.profileRowMinHeight)
                            .alpha(if (isOffline) DISABLED_ALPHA else 1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier.padding(
                                start = CrossdriveTheme.sizes.privacyDeleteIndent,
                                end = CrossdriveTheme.spacing.cardTopPadding,
                            ),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_delete_action),
                            style = CrossdriveTheme.typography.body,
                            color = CrossdriveTheme.colors.destructive,
                        )
                    }
                }
            }
        }
        if (deleteFailed) {
            Text(
                text = stringResource(R.string.privacy_delete_failed),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.destructive,
                modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.xxs),
            )
        }
    }
}

@Composable
fun ProfileTabHost(
    authenticationOptional: Boolean,
    signedInUser: AuthUser?,
    tripsLoadState: LoadState<List<MyTrip>>,
    isSigningOut: Boolean,
    isOffline: Boolean,
    dispatchers: DispatcherProvider,
    onSignIn: () -> Unit,
    onOpenNotifications: () -> Unit,
    onMessageCrossDrive: (() -> Unit) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    onOpenTrip: (MyTrip) -> Unit,
    onSeeAllTrips: () -> Unit,
    onSeeOpenEvents: () -> Unit,
    onRetryTrips: () -> Unit,
) {
    var profileToast by remember { mutableStateOf<String?>(null) }
    var isEditingProfile by remember { mutableStateOf(false) }
    var savedProfile by remember(signedInUser?.id) {
        mutableStateOf(
            MemberProfile(
                name = signedInUser?.name.orEmpty(),
                mobile = "",
                email = "joy@example.com",
                emergencyName = "",
                emergencyMobile = "",
            ),
        )
    }
    val noBrowserMessage = stringResource(R.string.profile_toast_no_browser)

    ProfileScreen(
        state =
            ProfileUiState.forSession(
                authenticationOptional = authenticationOptional,
                isSignedIn = signedInUser != null,
                userName = savedProfile.name.ifBlank { signedInUser?.name },
                tripsLoadState = tripsLoadState,
                isSigningOut = isSigningOut,
            ),
        onSignIn = onSignIn,
        onOpenNotifications = onOpenNotifications,
        onMessageCrossDrive = { onMessageCrossDrive { profileToast = noBrowserMessage } },
        onEditProfile = { isEditingProfile = true },
        onOpenPrivacy = onOpenPrivacy,
        onOpenAbout = onOpenAbout,
        onSignOut = onSignOut,
        onOpenTrip = onOpenTrip,
        onSeeAllTrips = onSeeAllTrips,
        onSeeOpenEvents = onSeeOpenEvents,
        onRetryTrips = onRetryTrips,
        toastMessage = profileToast,
        onDismissToast = { profileToast = null },
    )
    if (isEditingProfile && signedInUser != null) {
        ProfileEditSheetHost(
            userId = signedInUser.id,
            initialProfile = savedProfile,
            isOffline = isOffline,
            dispatchers = dispatchers,
            onSaved = { updated -> savedProfile = updated.normalized },
            onDismiss = { isEditingProfile = false },
        )
    }
}

@Composable
fun ProfilePrivacyContent(
    isOffline: Boolean,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    onDeleteAccount: suspend () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: PrivacyDataViewModel =
        viewModel(
            factory =
                PrivacyDataViewModel.factory(
                    deleteAccountAction = onDeleteAccount,
                    dispatchers = dispatchers,
                ),
        )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val mailFallback = stringResource(R.string.privacy_request_mail_fallback, CONTACT_EMAIL)
    val noBrowserMessage = stringResource(R.string.contact_legal_no_browser)

    PrivacyDataScreen(
        state = state,
        isOffline = isOffline,
        onBack = onBack,
        onRequestData = { mailtoUri ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, mailtoUri.toUri())) }
                .onFailure { toastMessage = mailFallback }
        },
        onOpenPrivacyPolicy = { url ->
            openProfileExternalUrl(context, url) { toastMessage = noBrowserMessage }
        },
        onDeleteAccount = viewModel::deleteAccount,
        toastMessage = toastMessage,
        onDismissToast = { toastMessage = null },
    )
}

@Preview(name = "Privacy Data Light")
@Composable
private fun PrivacyDataScreenPreview() {
    CrossdriveTheme(darkTheme = false) {
        PrivacyDataScreen(
            state = PrivacyDataUiState(),
            isOffline = false,
            onBack = {},
            onRequestData = {},
            onOpenPrivacyPolicy = {},
            onDeleteAccount = {},
        )
    }
}
