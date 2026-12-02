package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDPasswordField
import com.crossdrivemissions.crossdrive.components.CDTextField
import com.crossdrivemissions.crossdrive.components.SecureScreenEffect
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrySheet(
    state: EntryUiState,
    trip: GateTripContext?,
    onDismiss: () -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitEmail: () -> Unit,
    onBackToEmail: () -> Unit,
    onSubmitPassword: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreenEffect()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = CrossdriveTheme.colors
    val sizes = CrossdriveTheme.sizes

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = sizes.sheetCornerRadius,
            topEnd = sizes.sheetCornerRadius,
        ),
        containerColor = colors.background,
        contentColor = colors.labelPrimary,
        dragHandle = { EntryDragHandle() },
        modifier = modifier,
    ) {
        EntrySheetContent(
            state = state,
            trip = trip,
            onDismiss = onDismiss,
            onEmailChanged = onEmailChanged,
            onPasswordChanged = onPasswordChanged,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
            onSubmitEmail = onSubmitEmail,
            onBackToEmail = onBackToEmail,
            onSubmitPassword = onSubmitPassword,
            onCreateAccount = onCreateAccount,
            onForgotPassword = onForgotPassword,
            onDismissToast = onDismissToast,
        )
    }
}

@Composable
internal fun EntrySheetContent(
    state: EntryUiState,
    trip: GateTripContext?,
    onDismiss: () -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitEmail: () -> Unit,
    onBackToEmail: () -> Unit,
    onSubmitPassword: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CrossdriveTheme.spacing
    val motion = CrossdriveTheme.motion
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenMargin)
                .padding(bottom = spacing.xl),
    ) {
        EntryTopBar(
            showBack = state.step == EntryStep.Password,
            onBack = {
                keyboard?.hide()
                onBackToEmail()
            },
            onCancel = {
                keyboard?.hide()
                onDismiss()
            },
        )

        if (trip != null) {
            EntryTripChip(trip = trip)
        }

        if (state.isOffline) {
            EntryOfflineBanner()
        }

        if (state.toast != null) {
            EntryToastBanner(
                toast = state.toast,
                onDismiss = onDismissToast,
            )
        }

        Crossfade(
            targetState = state.step,
            animationSpec = motion.enterSpec(),
            label = "entryStepCrossfade",
        ) { step ->
            when (step) {
                EntryStep.Email -> {
                    EntryEmailStep(
                        state = state,
                        tripTitle = trip?.title,
                        onEmailChanged = onEmailChanged,
                        onContinue = {
                            keyboard?.hide()
                            onSubmitEmail()
                        },
                        onCreateAccount = onCreateAccount,
                    )
                }

                EntryStep.Password -> {
                    EntryPasswordStep(
                        state = state,
                        onPasswordChanged = onPasswordChanged,
                        onTogglePasswordVisibility = onTogglePasswordVisibility,
                        onSignIn = {
                            keyboard?.hide()
                            onSubmitPassword()
                        },
                        onForgotPassword = onForgotPassword,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryDragHandle() {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = spacing.xs, bottom = spacing.xxs),
    ) {
        Box(
            modifier =
                Modifier
                    .size(
                        width = sizes.sheetGrabberWidth,
                        height = sizes.sheetGrabberHeight,
                    )
                    .clip(RoundedCornerShape(radius.pill))
                    .background(colors.separator),
        )
    }
}

@Composable
private fun EntryEmailStep(
    state: EntryUiState,
    tripTitle: String?,
    onEmailChanged: (String) -> Unit,
    onContinue: () -> Unit,
    onCreateAccount: () -> Unit,
) {
    val spacing = CrossdriveTheme.spacing
    val subtitle =
        if (tripTitle != null) {
            stringResource(R.string.entry_email_subtitle_trip, tripTitle)
        } else {
            stringResource(R.string.entry_email_subtitle_generic)
        }
    val emailErrorText =
        when (state.emailError) {
            EmailValidationError.Empty -> stringResource(R.string.entry_email_error_empty)
            EmailValidationError.InvalidFormat -> stringResource(R.string.entry_email_error_invalid)
            null -> null
        }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_email_title),
            subtitle = subtitle,
        )

        CDTextField(
            label = stringResource(R.string.entry_email_label),
            value = state.email,
            onValueChange = onEmailChanged,
            placeholder = stringResource(R.string.entry_email_placeholder),
            errorMessage = emailErrorText,
            enabled = !state.isSubmitting,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            onImeAction = onContinue,
        )

        Spacer(modifier = Modifier.height(spacing.xxs))

        EntryPrimaryButton(
            label = stringResource(R.string.entry_continue),
            enabled = !state.isOffline,
            isLoading = false,
            loadingLabel = stringResource(R.string.entry_continue),
            onClick = onContinue,
        )

        EntryOrDivider()

        EntrySecondaryButton(
            label = stringResource(R.string.entry_create_account),
            enabled = !state.isSubmitting,
            onClick = onCreateAccount,
        )
    }
}

@Composable
private fun EntryPasswordStep(
    state: EntryUiState,
    onPasswordChanged: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    val passwordErrorText =
        when (state.passwordError) {
            PasswordValidationError.Empty -> stringResource(R.string.entry_password_error_empty)
            is PasswordValidationError.TooShort -> null
            null -> null
        }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_password_title),
            subtitle = stringResource(R.string.entry_password_subtitle, state.email.trim()),
        )

        if (state.lockedMinutes != null) {
            EntryErrorCallout(
                message =
                    pluralStringResource(
                        R.plurals.entry_lockout_message,
                        state.lockedMinutes,
                        state.lockedMinutes,
                    ),
                actionLabel = stringResource(R.string.entry_reset_my_password),
                onAction = onForgotPassword,
            )
        } else if (state.showInvalidCredentials) {
            EntryErrorCallout(
                message = stringResource(R.string.entry_invalid_credentials),
                actionLabel = stringResource(R.string.entry_reset_my_password),
                onAction = onForgotPassword,
            )
        }

        CDPasswordField(
            label = stringResource(R.string.entry_password_label),
            value = state.password,
            onValueChange = onPasswordChanged,
            placeholder = stringResource(R.string.entry_password_placeholder),
            passwordVisible = state.passwordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            errorMessage = passwordErrorText,
            enabled = !state.isSubmitting,
            imeAction = ImeAction.Done,
            onImeAction = onSignIn,
        )

        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(
                        enabled = !state.isSubmitting,
                        role = Role.Button,
                        onClick = onForgotPassword,
                    ),
        ) {
            Text(
                text = stringResource(R.string.entry_forgot_password),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }

        EntryPrimaryButton(
            label = stringResource(R.string.entry_sign_in),
            enabled = !state.isOffline,
            isLoading = state.isSubmitting,
            loadingLabel = stringResource(R.string.entry_signing_in),
            onClick = onSignIn,
        )
    }
}

@Composable
private fun EntryToastBanner(
    toast: EntryToast,
    onDismiss: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(sizes.tripChipRadius)

    val message =
        when (toast) {
            EntryToast.CreateAccountComingSoon ->
                stringResource(R.string.entry_toast_create_account_soon)
            EntryToast.ResetPasswordComingSoon ->
                stringResource(R.string.entry_toast_forgot_password_soon)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfacePressed)
                .padding(start = spacing.sm, end = spacing.xs)
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = message,
            style = typography.footnote,
            color = colors.labelPrimary,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(vertical = spacing.sm),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .defaultMinSize(
                        minWidth = sizes.minTouchTarget,
                        minHeight = sizes.minTouchTarget,
                    )
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.cd_dismiss),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }
    }
}
