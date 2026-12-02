package com.crossdrivemissions.crossdrive.features.entry

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDPasswordField
import com.crossdrivemissions.crossdrive.components.CDTextField
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun EntryCreateAccountStep(
    state: EntryUiState,
    onAction: (EntryAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val email = state.email.trim()
    val nameErrorText =
        when (state.nameError) {
            NameValidationError.Empty -> stringResource(R.string.entry_name_error_empty)
            null -> null
        }
    val pwErrorText = passwordErrorText(state.passwordError)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_create_title),
            subtitle =
                highlightedEmailSubtitle(
                    template = stringResource(R.string.entry_create_subtitle, email),
                    email = email,
                ),
        )

        CDTextField(
            label = stringResource(R.string.entry_name_label),
            value = state.name,
            onValueChange = { onAction(EntryAction.NameChanged(it)) },
            placeholder = stringResource(R.string.entry_name_placeholder),
            errorMessage = nameErrorText,
            enabled = !state.isSubmitting,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next,
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            CDPasswordField(
                label = stringResource(R.string.entry_create_password_label),
                value = state.password,
                onValueChange = { onAction(EntryAction.PasswordChanged(it)) },
                placeholder = stringResource(R.string.entry_password_placeholder),
                passwordVisible = state.passwordVisible,
                onToggleVisibility = { onAction(EntryAction.TogglePasswordVisibility) },
                errorMessage = pwErrorText,
                enabled = !state.isSubmitting,
                imeAction = ImeAction.Done,
                onImeAction = { onAction(EntryAction.SubmitCreateAccount) },
            )
            if (pwErrorText == null) {
                Text(
                    text = stringResource(R.string.entry_password_help),
                    style = typography.footnote,
                    color = colors.labelSecondary,
                )
            }
        }

        EntryPrivacyCheckbox(
            checked = state.agreedToPrivacy,
            hasError = state.privacyError,
            enabled = !state.isSubmitting,
            onToggle = { onAction(EntryAction.TogglePrivacyAgreement) },
            onPrivacyClick = { onAction(EntryAction.ShowPrivacyInfo) },
        )

        if (state.isOffline) {
            EntryStatusLine(
                iconRes = R.drawable.ic_cd_globe,
                text = stringResource(R.string.entry_offline_line),
            )
        }

        EntryPrimaryButton(
            label = stringResource(R.string.entry_create_continue),
            enabled = !state.isOffline,
            isLoading = state.isSubmitting,
            loadingLabel = stringResource(R.string.entry_creating_account),
            onClick = { onAction(EntryAction.SubmitCreateAccount) },
        )
    }
}

@Composable
internal fun EntryCheckEmailStep(
    state: EntryUiState,
    onAction: (EntryAction) -> Unit,
) {
    val spacing = CrossdriveTheme.spacing
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val email = state.email.trim()

    DisposableEffect(lifecycleOwner) {
        // LifecycleRegistry replays catch-up ON_RESUME on initial attach; only auto-resume after leaving foreground.
        var pausedWhileWaiting = false
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> pausedWhileWaiting = true
                    Lifecycle.Event.ON_RESUME -> {
                        if (pausedWhileWaiting) {
                            pausedWhileWaiting = false
                            onAction(EntryAction.ResumeAfterVerification)
                        }
                    }
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_check_email_title),
            subtitle =
                highlightedEmailSubtitle(
                    template = stringResource(R.string.entry_check_email_subtitle, email),
                    email = email,
                ),
        )

        EntryPrimaryButton(
            label = stringResource(R.string.entry_open_mail),
            enabled = true,
            isLoading = false,
            loadingLabel = stringResource(R.string.entry_open_mail),
            onClick = {
                val mailIntent =
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_EMAIL)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                runCatching { context.startActivity(mailIntent) }
                    .onFailure { onAction(EntryAction.NoMailApp) }
            },
        )

        EntryOutlineButton(
            label = stringResource(R.string.entry_send_again),
            enabled = !state.isOffline && !state.isSubmitting,
            isLoading = state.isSubmitting,
            onClick = { onAction(EntryAction.ResendVerification) },
        )
    }
}

@Composable
internal fun EntryResetPasswordStep(
    state: EntryUiState,
    onAction: (EntryAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        EntryHeader(
            title = stringResource(R.string.entry_reset_title),
            subtitle = AnnotatedString(stringResource(R.string.entry_reset_subtitle)),
        )

        CDTextField(
            label = stringResource(R.string.entry_email_label),
            value = state.resetEmail,
            onValueChange = { onAction(EntryAction.ResetEmailChanged(it)) },
            placeholder = stringResource(R.string.entry_email_placeholder),
            errorMessage = emailErrorText(state.resetEmailError),
            enabled = !state.isSubmitting,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            onImeAction = { onAction(EntryAction.SubmitResetPassword) },
        )

        val noticeEmail = state.resetNoticeEmail
        if (noticeEmail != null) {
            EntryStatusLine(
                iconRes = R.drawable.ic_cd_check,
                text = stringResource(R.string.entry_reset_notice, noticeEmail),
            )
        }

        if (state.isOffline) {
            EntryStatusLine(
                iconRes = R.drawable.ic_cd_globe,
                text = stringResource(R.string.entry_offline_line),
            )
        }

        EntryPrimaryButton(
            label = stringResource(R.string.entry_send_reset_link),
            enabled = !state.isOffline,
            isLoading = state.isSubmitting,
            loadingLabel = stringResource(R.string.entry_sending_reset_link),
            onClick = { onAction(EntryAction.SubmitResetPassword) },
        )

        Text(
            text = stringResource(R.string.entry_reset_spam_hint),
            style = typography.footnote,
            color = colors.labelSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun emailErrorText(error: EmailValidationError?): String? =
    when (error) {
        EmailValidationError.Empty -> stringResource(R.string.entry_email_error_empty)
        EmailValidationError.InvalidFormat -> stringResource(R.string.entry_email_error_invalid)
        null -> null
    }

@Composable
internal fun passwordErrorText(
    error: PasswordValidationError?,
    lockedMinutes: Int? = null,
    showInvalidCredentials: Boolean = false,
): String? =
    when {
        lockedMinutes != null ->
            pluralStringResource(R.plurals.entry_lockout_message, lockedMinutes, lockedMinutes)
        showInvalidCredentials -> stringResource(R.string.entry_invalid_credentials)
        error == PasswordValidationError.Empty ->
            stringResource(R.string.entry_password_error_empty)
        error is PasswordValidationError.TooShort ->
            stringResource(R.string.entry_password_too_short, error.length)
        else -> null
    }

@Composable
internal fun highlightedEmailSubtitle(
    template: String,
    email: String,
): AnnotatedString {
    val labelPrimary = CrossdriveTheme.colors.labelPrimary
    val startIndex = if (email.isNotEmpty()) template.indexOf(email) else -1
    return buildAnnotatedString {
        append(template)
        if (startIndex >= 0) {
            addStyle(
                style = SpanStyle(fontWeight = FontWeight.SemiBold, color = labelPrimary),
                start = startIndex,
                end = startIndex + email.length,
            )
        }
    }
}
