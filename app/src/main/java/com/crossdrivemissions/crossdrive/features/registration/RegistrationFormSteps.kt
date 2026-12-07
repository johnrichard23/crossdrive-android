package com.crossdrivemissions.crossdrive.features.registration

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.net.toUri
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDTextField
import com.crossdrivemissions.crossdrive.features.entry.EntryPrimaryButton
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
private val SIGNATURE_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@Composable
internal fun RegistrationDetailsStep(
    state: RegistrationUiState,
    onAction: (RegistrationAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val enabled = state.sendState != RegistrationSendState.Sending
    val errors = state.errors

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Text(
            text = stringResource(R.string.reg_details_heading),
            style = typography.title2,
            color = colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )

        CDTextField(
            label = stringResource(R.string.reg_phone_label),
            value = state.form.phone,
            onValueChange = { onAction(RegistrationAction.PhoneChanged(it)) },
            placeholder = stringResource(R.string.reg_phone_placeholder),
            helperMessage = stringResource(R.string.reg_phone_helper),
            errorMessage = registrationFieldErrorText(errors[RegistrationField.Phone]),
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
        )

        CDTextField(
            label = stringResource(R.string.reg_messenger_label),
            value = state.form.messenger,
            onValueChange = { onAction(RegistrationAction.MessengerChanged(it)) },
            placeholder = stringResource(R.string.reg_messenger_placeholder),
            helperMessage = stringResource(R.string.reg_messenger_helper),
            enabled = enabled,
            imeAction = ImeAction.Next,
        )

        if (state.detail.event.kind == EventKind.Trip) {
            DetailsMinorToggleRow(
                checked = state.form.isMinor,
                enabled = enabled,
                onToggle = { onAction(RegistrationAction.ToggleMinor(it)) },
            )
        }

        DetailsEmergencyCard(
            emergencyName = state.form.emergencyName,
            emergencyPhone = state.form.emergencyPhone,
            nameError = registrationFieldErrorText(errors[RegistrationField.EmergencyName]),
            phoneError = registrationFieldErrorText(errors[RegistrationField.EmergencyPhone]),
            enabled = enabled,
            onNameChange = { onAction(RegistrationAction.EmergencyNameChanged(it)) },
            onPhoneChange = { onAction(RegistrationAction.EmergencyPhoneChanged(it)) },
        )

        CDTextField(
            label = stringResource(R.string.reg_notes_label),
            value = state.form.notes,
            onValueChange = { onAction(RegistrationAction.NotesChanged(it)) },
            placeholder = stringResource(R.string.reg_notes_placeholder),
            helperMessage = stringResource(R.string.reg_notes_helper),
            enabled = enabled,
            imeAction = ImeAction.Done,
            onImeAction = { onAction(RegistrationAction.Continue) },
        )
    }
}

@Composable
private fun DetailsMinorToggleRow(
    checked: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = sizes.minTouchTarget)
                .clip(RoundedCornerShape(radius.control))
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onToggle,
                )
                .padding(vertical = spacing.xs),
    ) {
        Text(
            text = stringResource(R.string.reg_minor_toggle),
            style = typography.body,
            color = colors.labelPrimary,
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}

@Composable
private fun DetailsEmergencyCard(
    emergencyName: String,
    emergencyPhone: String,
    nameError: String?,
    phoneError: String?,
    enabled: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .padding(spacing.md),
    ) {
        Text(
            text = stringResource(R.string.reg_emergency_heading),
            style = typography.headline,
            color = colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        CDTextField(
            label = stringResource(R.string.reg_emergency_name_label),
            value = emergencyName,
            onValueChange = onNameChange,
            placeholder = stringResource(R.string.reg_emergency_name_placeholder),
            errorMessage = nameError,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        CDTextField(
            label = stringResource(R.string.reg_emergency_phone_label),
            value = emergencyPhone,
            onValueChange = onPhoneChange,
            placeholder = stringResource(R.string.reg_phone_placeholder),
            errorMessage = phoneError,
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
        )
    }
}

@Composable
internal fun RegistrationWaiverStep(
    state: RegistrationUiState,
    onAction: (RegistrationAction) -> Unit,
) {
    if (state.sendState == RegistrationSendState.LastSlotTaken) {
        RegistrationLastSlotTaken(
            isOffline = state.isOffline,
            onJoinWaitlist = { onAction(RegistrationAction.JoinWaitingList) },
        )
        return
    }

    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val isCamp = state.detail.event.kind == EventKind.Camp
    val showGuardian = isCamp || state.form.isMinor
    val enabled = state.sendState != RegistrationSendState.Sending
    val errors = state.errors

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Text(
            text =
                stringResource(
                    if (isCamp) R.string.reg_waiver_heading_camp else R.string.reg_waiver_heading,
                ),
            style = typography.title2,
            color = colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )

        WaiverTextBox(state = state)

        val pdfUrl = state.detail.waiver?.pdfUrl
        if (!pdfUrl.isNullOrBlank()) {
            WaiverPdfLink(pdfUrl = pdfUrl)
        }

        RegistrationSignatureField(
            value = state.form.signature,
            isCamp = isCamp,
            errorMessage = registrationFieldErrorText(errors[RegistrationField.Signature]),
            enabled = enabled,
            imeAction = if (showGuardian) ImeAction.Next else ImeAction.Done,
            onValueChange = { onAction(RegistrationAction.SignatureChanged(it)) },
            onImeAction = { if (!showGuardian) onAction(RegistrationAction.Continue) },
        )

        if (showGuardian) {
            RegistrationGuardianCard(
                isCamp = isCamp,
                guardianName = state.form.guardianName,
                guardianPhone = state.form.guardianPhone,
                nameError = registrationFieldErrorText(errors[RegistrationField.GuardianName]),
                phoneError = registrationFieldErrorText(errors[RegistrationField.GuardianPhone]),
                enabled = enabled,
                onNameChange = { onAction(RegistrationAction.GuardianNameChanged(it)) },
                onPhoneChange = { onAction(RegistrationAction.GuardianPhoneChanged(it)) },
                onDone = { onAction(RegistrationAction.Continue) },
            )
        }

        val sendState = state.sendState
        if (sendState is RegistrationSendState.Failed && !sendState.isOffline) {
            Text(
                text = stringResource(R.string.reg_send_failed),
                style = typography.footnoteEmphasized,
                color = colors.destructive,
            )
        }
    }
}

@Composable
private fun WaiverTextBox(state: RegistrationUiState) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)
    val event = state.detail.event
    val header = "${event.title} · ${event.dateRangeLabel}"
    val body = state.detail.waiver?.text ?: stringResource(R.string.reg_waiver_fallback)
    val a11yLabel = stringResource(R.string.reg_waiver_text_a11y)

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(sizes.waiverBoxHeight)
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .semantics { contentDescription = a11yLabel }
                .verticalScroll(rememberScrollState())
                .padding(spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = header,
                style = typography.footnoteEmphasized,
                color = colors.labelPrimary,
            )
            Text(
                text = body,
                style = typography.subheadline,
                color = colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun WaiverPdfLink(pdfUrl: String) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val context = LocalContext.current

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .defaultMinSize(minHeight = sizes.minTouchTarget)
                .clip(RoundedCornerShape(radius.control))
                .clickable(role = Role.Button) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, pdfUrl.toUri()))
                    }
                },
    ) {
        Text(
            text = stringResource(R.string.reg_waiver_pdf),
            style = typography.footnoteEmphasized,
            color = colors.accent,
        )
    }
}

@Composable
private fun RegistrationSignatureField(
    value: String,
    isCamp: Boolean,
    errorMessage: String?,
    enabled: Boolean,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    onImeAction: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val label = stringResource(R.string.reg_signature_label)
    val signedDate = remember { SIGNATURE_DATE_FMT.format(LocalDate.now(MANILA_ZONE)) }
    val helperText =
        stringResource(
            if (isCamp) R.string.reg_signed_date else R.string.reg_signed_minor_hint,
            signedDate,
        )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
        Text(
            text = label,
            style = typography.footnoteEmphasized,
            color = colors.labelPrimary,
        )

        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = sizes.signatureFieldMinHeight),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = typography.title2.copy(color = colors.labelPrimary),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = false,
                        imeAction = imeAction,
                    ),
                keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.sm)
                        .semantics {
                            contentDescription = label
                            if (errorMessage != null) {
                                error(errorMessage)
                            }
                        },
            )
            HorizontalDivider(
                thickness = spacing.borderEmphasis,
                color = if (errorMessage != null) colors.destructive else colors.labelPrimary,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        Text(
            text = errorMessage ?: helperText,
            style = if (errorMessage != null) typography.footnoteEmphasized else typography.footnote,
            color = if (errorMessage != null) colors.destructive else colors.labelSecondary,
        )
    }
}

@Composable
private fun RegistrationGuardianCard(
    isCamp: Boolean,
    guardianName: String,
    guardianPhone: String,
    nameError: String?,
    phoneError: String?,
    enabled: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .padding(spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.tiny)) {
            Text(
                text =
                    stringResource(
                        if (isCamp) R.string.reg_guardian_heading_camp else R.string.reg_guardian_heading,
                    ),
                style = typography.headline,
                color = colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text =
                    stringResource(
                        if (isCamp) R.string.reg_guardian_sub_camp else R.string.reg_guardian_sub,
                    ),
                style = typography.footnote,
                color = colors.labelSecondary,
            )
        }

        CDTextField(
            label =
                stringResource(
                    if (isCamp) {
                        R.string.reg_guardian_name_optional
                    } else {
                        R.string.reg_guardian_name_label
                    },
                ),
            value = guardianName,
            onValueChange = onNameChange,
            placeholder = stringResource(R.string.reg_emergency_name_placeholder),
            errorMessage = nameError,
            enabled = enabled,
            imeAction = ImeAction.Next,
        )
        CDTextField(
            label = stringResource(R.string.reg_guardian_phone_label),
            value = guardianPhone,
            onValueChange = onPhoneChange,
            placeholder = stringResource(R.string.reg_phone_placeholder),
            errorMessage = phoneError,
            enabled = enabled,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
            onImeAction = onDone,
        )
    }
}

@Composable
private fun RegistrationLastSlotTaken(
    isOffline: Boolean,
    onJoinWaitlist: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = stringResource(R.string.reg_last_slot_title),
                style = typography.title2,
                color = colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.reg_last_slot_body),
                style = typography.callout,
                color = colors.labelSecondary,
            )
        }
        EntryPrimaryButton(
            label = stringResource(R.string.reg_join_waitlist),
            enabled = !isOffline,
            isLoading = false,
            loadingLabel = stringResource(R.string.reg_sending),
            onClick = onJoinWaitlist,
        )
    }
}

@Composable
internal fun registrationFieldErrorText(error: RegistrationFieldError?): String? =
    when (error) {
        RegistrationFieldError.EmptyPhone -> stringResource(R.string.reg_err_phone_empty)
        RegistrationFieldError.InvalidPhone,
        RegistrationFieldError.InvalidEmergencyPhone,
        RegistrationFieldError.InvalidGuardianPhone,
        -> stringResource(R.string.reg_err_phone_invalid)
        RegistrationFieldError.EmptyEmergencyName ->
            stringResource(R.string.reg_err_emergency_name)
        RegistrationFieldError.EmptyEmergencyPhone ->
            stringResource(R.string.reg_err_emergency_phone_empty)
        RegistrationFieldError.EmptySignature -> stringResource(R.string.reg_err_signature)
        RegistrationFieldError.EmptyGuardianName ->
            stringResource(R.string.reg_err_guardian_name)
        RegistrationFieldError.EmptyGuardianPhone ->
            stringResource(R.string.reg_err_guardian_phone_empty)
        null -> null
    }
