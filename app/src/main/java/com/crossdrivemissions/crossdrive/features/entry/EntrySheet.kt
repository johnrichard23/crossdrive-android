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
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.SecureFlagPolicy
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
    onAction: (EntryAction) -> Unit,
    modifier: Modifier = Modifier,
    onGoogle: (() -> Unit)? = null,
    onFacebook: (() -> Unit)? = null,
) {
    SecureScreenEffect()

    val isSubmitting by rememberUpdatedState(state.isSubmitting)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = remember { { !isSubmitting } },
        )
    val colors = CrossdriveTheme.colors
    val sizes = CrossdriveTheme.sizes

    ModalBottomSheet(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        sheetState = sheetState,
        properties =
            ModalBottomSheetProperties(
                securePolicy = SecureFlagPolicy.SecureOn,
                shouldDismissOnBackPress = !state.isSubmitting,
            ),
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
            onAction = onAction,
            onGoogle = onGoogle,
            onFacebook = onFacebook,
        )
    }
}

@Composable
internal fun EntrySheetContent(
    state: EntryUiState,
    trip: GateTripContext?,
    onDismiss: () -> Unit,
    onAction: (EntryAction) -> Unit,
    modifier: Modifier = Modifier,
    onGoogle: (() -> Unit)? = null,
    onFacebook: (() -> Unit)? = null,
) {
    val spacing = CrossdriveTheme.spacing
    val keyboard = LocalSoftwareKeyboardController.current
    val backLabel =
        when (state.step) {
            EntryStep.Password, EntryStep.CreateAccount ->
                stringResource(R.string.entry_back_email)
            EntryStep.ResetPassword -> stringResource(R.string.entry_back_sign_in)
            EntryStep.Email, EntryStep.CheckEmail -> null
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = spacing.screenMargin),
    ) {
        EntryTopBar(
            backLabel = backLabel,
            enabled = !state.isSubmitting,
            onBack = {
                keyboard?.hide()
                val backAction =
                    if (state.step == EntryStep.ResetPassword) {
                        EntryAction.BackToSignIn
                    } else {
                        EntryAction.BackToEmail
                    }
                onAction(backAction)
            },
            onCancel = {
                keyboard?.hide()
                if (!state.isSubmitting) onDismiss()
            },
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = spacing.xl),
        ) {
            if (trip != null && state.step.showsTripChip()) {
                EntryTripChip(trip = trip)
            }
            if (state.toast != null) {
                EntryToastBanner(
                    toast = state.toast,
                    onDismiss = { onAction(EntryAction.ConsumeToast) },
                )
            }
            EntryStepBody(
                state = state,
                hasTrip = trip != null,
                onAction = onAction,
                onGoogle = onGoogle,
                onFacebook = onFacebook,
            )
        }
    }
}

@Composable
private fun EntryStepBody(
    state: EntryUiState,
    hasTrip: Boolean,
    onAction: (EntryAction) -> Unit,
    onGoogle: (() -> Unit)?,
    onFacebook: (() -> Unit)?,
) {
    val motion = CrossdriveTheme.motion
    val keyboard = LocalSoftwareKeyboardController.current
    val hideKeyboardAndAct: (EntryAction) -> Unit = { action ->
        keyboard?.hide()
        onAction(action)
    }

    Crossfade(
        targetState = state.step,
        animationSpec = motion.enterSpec(),
        label = "entryStepCrossfade",
    ) { step ->
        when (step) {
            EntryStep.Email ->
                EntryEmailStep(
                    state = state,
                    hasTrip = hasTrip,
                    onAction = onAction,
                    onSubmitAction = hideKeyboardAndAct,
                    onGoogle = onGoogle?.withKeyboardHidden(keyboard),
                    onFacebook = onFacebook?.withKeyboardHidden(keyboard),
                )
            EntryStep.Password ->
                EntryPasswordStep(
                    state = state,
                    onAction = onAction,
                    onSubmitAction = hideKeyboardAndAct,
                )
            EntryStep.CreateAccount ->
                EntryCreateAccountStep(
                    state = state,
                    onAction = { action ->
                        if (action is EntryAction.SubmitCreateAccount) keyboard?.hide()
                        onAction(action)
                    },
                )
            EntryStep.CheckEmail -> EntryCheckEmailStep(state = state, onAction = onAction)
            EntryStep.ResetPassword ->
                EntryResetPasswordStep(
                    state = state,
                    onAction = { action ->
                        if (action is EntryAction.SubmitResetPassword) keyboard?.hide()
                        onAction(action)
                    },
                )
        }
    }
}

@Composable
internal fun EntryDragHandle() {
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
    hasTrip: Boolean,
    onAction: (EntryAction) -> Unit,
    onSubmitAction: (EntryAction) -> Unit,
    onGoogle: (() -> Unit)?,
    onFacebook: (() -> Unit)?,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val title =
        stringResource(if (hasTrip) R.string.entry_email_title_trip else R.string.entry_email_title)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = title,
            subtitle = AnnotatedString(stringResource(R.string.entry_email_subtitle)),
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            CDTextField(
                label = stringResource(R.string.entry_email_label),
                value = state.email,
                onValueChange = { onAction(EntryAction.EmailChanged(it)) },
                placeholder = stringResource(R.string.entry_email_placeholder),
                errorMessage = emailErrorText(state.emailError),
                enabled = !state.isSubmitting,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                onImeAction = { onSubmitAction(EntryAction.SubmitEmail) },
            )
            Text(
                text = stringResource(R.string.entry_email_privacy_note),
                style = typography.footnote,
                color = colors.labelSecondary,
            )
        }

        Spacer(modifier = Modifier.height(spacing.xxs))

        EntryPrimaryButton(
            label = stringResource(R.string.entry_continue),
            enabled = !state.isSubmitting,
            isLoading = false,
            loadingLabel = stringResource(R.string.entry_continue),
            onClick = { onSubmitAction(EntryAction.SubmitEmail) },
        )

        if (onGoogle != null || onFacebook != null) {
            EntrySocialButtons(
                enabled = !state.isSubmitting && !state.isOffline,
                onGoogle = onGoogle,
                onFacebook = onFacebook,
            )
        } else {
            EntryOrDivider()
        }

        EntrySecondaryButton(
            label = stringResource(R.string.entry_create_account),
            enabled = !state.isSubmitting,
            onClick = { onSubmitAction(EntryAction.OpenCreateAccount) },
        )
    }
}

@Composable
private fun EntryPasswordStep(
    state: EntryUiState,
    onAction: (EntryAction) -> Unit,
    onSubmitAction: (EntryAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val email = state.email.trim()
    val isLocked = state.lockedMinutes != null

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_password_title),
            subtitle =
                highlightedEmailSubtitle(
                    template = stringResource(R.string.entry_password_subtitle, email),
                    email = email,
                ),
        )

        CDPasswordField(
            label = stringResource(R.string.entry_password_label),
            value = state.password,
            onValueChange = { onAction(EntryAction.PasswordChanged(it)) },
            placeholder = stringResource(R.string.entry_password_placeholder),
            passwordVisible = state.passwordVisible,
            onToggleVisibility = { onAction(EntryAction.TogglePasswordVisibility) },
            errorMessage =
                passwordErrorText(
                    error = state.passwordError,
                    lockedMinutes = state.lockedMinutes,
                    showInvalidCredentials = state.showInvalidCredentials,
                ),
            enabled = !state.isSubmitting,
            imeAction = ImeAction.Done,
            onImeAction = { onSubmitAction(EntryAction.SubmitPassword) },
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
                        onClick = { onSubmitAction(EntryAction.OpenForgotPassword) },
                    ),
        ) {
            Text(
                text = stringResource(R.string.entry_forgot_password),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }

        if (state.isOffline) {
            EntryStatusLine(
                iconRes = R.drawable.ic_cd_globe,
                text = stringResource(R.string.entry_offline_line),
            )
        }

        val primaryLabel =
            stringResource(if (isLocked) R.string.entry_reset_my_password else R.string.entry_sign_in)
        EntryPrimaryButton(
            label = primaryLabel,
            enabled = isLocked || !state.isOffline,
            isLoading = !isLocked && state.isSubmitting,
            loadingLabel = stringResource(R.string.entry_signing_in),
            onClick = { onSubmitAction(EntryAction.SubmitPassword) },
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
            EntryToast.PrivacyInfo -> stringResource(R.string.entry_toast_privacy_info)
            EntryToast.NoMailApp -> stringResource(R.string.entry_toast_no_mail_app)
            EntryToast.VerificationResent ->
                stringResource(R.string.entry_toast_verification_resent)
            EntryToast.ServerError -> stringResource(R.string.entry_toast_server_error)
            EntryToast.SocialFailed -> stringResource(R.string.entry_toast_social_failed)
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

private fun EntryStep.showsTripChip(): Boolean =
    this == EntryStep.Email || this == EntryStep.Password

private fun (() -> Unit).withKeyboardHidden(keyboard: SoftwareKeyboardController?): () -> Unit =
    {
        keyboard?.hide()
        this()
    }
