package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDOfflineBanner
import com.crossdrivemissions.crossdrive.components.SecureScreenEffect
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.entry.EntryDragHandle
import com.crossdrivemissions.crossdrive.models.MemberProfile
import com.crossdrivemissions.crossdrive.models.MemberProfileError
import com.crossdrivemissions.crossdrive.models.MemberProfileField
import com.crossdrivemissions.crossdrive.models.ProfileSummary
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val EDIT_SHEET_HEIGHT_FRACTION = 0.92f
private const val EDIT_LARGE_FONT_SCALE = 1.5f
private const val EDIT_SKELETON_ROWS = 4

/**
 * Edit profile sheet (S26 / iOS EditProfileView.swift):
 * Cancel/Done bar, initials avatar, label-left hairline rows, and discard confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileSheet(
    state: EditProfileUiState,
    isOffline: Boolean,
    onUpdateDraft: ((MemberProfile) -> MemberProfile) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreenEffect()
    var confirmsDiscard by remember { mutableStateOf(false) }

    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) onDismiss()
    }

    val blockDismiss by rememberUpdatedState(state.hasChanges || state.isSaving)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = remember { { target: SheetValue -> target != SheetValue.Hidden || !blockDismiss } },
        )

    ModalBottomSheet(
        onDismissRequest = {
            when {
                state.isSaving -> Unit
                state.hasChanges -> confirmsDiscard = true
                else -> onDismiss()
            }
        },
        sheetState = sheetState,
        properties =
            ModalBottomSheetProperties(
                securePolicy = SecureFlagPolicy.SecureOn,
                shouldDismissOnBackPress = !state.isSaving && !state.hasChanges,
            ),
        shape =
            RoundedCornerShape(
                topStart = CrossdriveTheme.sizes.sheetCornerRadius,
                topEnd = CrossdriveTheme.sizes.sheetCornerRadius,
            ),
        containerColor = CrossdriveTheme.colors.surface,
        contentColor = CrossdriveTheme.colors.labelPrimary,
        dragHandle = { EntryDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(EDIT_SHEET_HEIGHT_FRACTION)
                    .navigationBarsPadding()
                    .imePadding(),
        ) {
            EditProfileTopBar(
                canSave = state.hasChanges && !isOffline && state.loadState is LoadState.Loaded,
                isSaving = state.isSaving,
                onCancel = {
                    if (state.hasChanges) confirmsDiscard = true else onDismiss()
                },
                onDone = onSave,
            )
            HorizontalDivider(
                thickness = CrossdriveTheme.spacing.hairline,
                color = CrossdriveTheme.colors.separator,
            )
            EditProfileContent(
                state = state,
                isOffline = isOffline,
                onUpdateDraft = onUpdateDraft,
                onRetry = onRetry,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (confirmsDiscard) {
        AlertDialog(
            onDismissRequest = { confirmsDiscard = false },
            title = {
                Text(
                    text = stringResource(R.string.edit_profile_discard_title),
                    style = CrossdriveTheme.typography.title3,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmsDiscard = false
                        onDismiss()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.edit_profile_discard_confirm),
                        color = CrossdriveTheme.colors.destructive,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmsDiscard = false }) {
                    Text(
                        text = stringResource(R.string.edit_profile_discard_keep),
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            },
        )
    }
}

@Composable
private fun EditProfileTopBar(
    canSave: Boolean,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val savingA11y = stringResource(R.string.edit_profile_saving_a11y)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CrossdriveTheme.spacing.xs),
    ) {
        TextButton(
            onClick = onCancel,
            enabled = !isSaving,
            modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            Text(
                text = stringResource(R.string.edit_profile_cancel),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.accent,
            )
        }
        Text(
            text = stringResource(R.string.edit_profile_title),
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (isSaving) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .defaultMinSize(
                            minWidth = CrossdriveTheme.sizes.minTouchTarget,
                            minHeight = CrossdriveTheme.sizes.minTouchTarget,
                        ).semantics { contentDescription = savingA11y },
            ) {
                CircularProgressIndicator(
                    strokeWidth = CrossdriveTheme.sizes.entrySpinnerStroke,
                    color = CrossdriveTheme.colors.accent,
                    modifier = Modifier.size(CrossdriveTheme.sizes.entrySpinnerSize),
                )
            }
        } else {
            TextButton(
                onClick = onDone,
                enabled = canSave,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.edit_profile_done),
                    style = CrossdriveTheme.typography.headline,
                    color =
                        if (canSave) {
                            CrossdriveTheme.colors.accent
                        } else {
                            CrossdriveTheme.colors.labelTertiary
                        },
                )
            }
        }
    }
}

@Composable
private fun EditProfileContent(
    state: EditProfileUiState,
    isOffline: Boolean,
    onUpdateDraft: ((MemberProfile) -> MemberProfile) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state.loadState) {
        LoadState.Loading -> EditProfileSkeleton(modifier = modifier)
        LoadState.Offline ->
            EditProfileProblem(
                message = stringResource(R.string.edit_profile_offline_load),
                onRetry = onRetry,
                modifier = modifier,
            )
        is LoadState.Failed ->
            EditProfileProblem(
                message = stringResource(R.string.edit_profile_load_failed),
                onRetry = onRetry,
                modifier = modifier,
            )
        is LoadState.Loaded ->
            EditProfileForm(
                state = state,
                isOffline = isOffline,
                onUpdateDraft = onUpdateDraft,
                modifier = modifier,
            )
    }
}

@Composable
private fun EditProfileForm(
    state: EditProfileUiState,
    isOffline: Boolean,
    onUpdateDraft: ((MemberProfile) -> MemberProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    val initials = ProfileSummary.initialsOf(draft.name)
    val isLargeFont = LocalDensity.current.fontScale >= EDIT_LARGE_FONT_SCALE

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = CrossdriveTheme.spacing.groupGap),
    ) {
        if (isOffline) {
            CDOfflineBanner(message = stringResource(R.string.edit_profile_offline_save))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = CrossdriveTheme.spacing.lg)
                    .clearAndSetSemantics {},
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(CrossdriveTheme.sizes.editProfileAvatarSize)
                        .clip(CircleShape)
                        .background(CrossdriveTheme.extras.brandSoft),
            ) {
                if (initials.isEmpty()) {
                    CDIconView(
                        icon = CDIcon.User,
                        contentDescription = null,
                        tint = CrossdriveTheme.extras.onBrandSoft,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
                    )
                } else {
                    Text(
                        text = initials,
                        style = CrossdriveTheme.typography.title1,
                        color = CrossdriveTheme.extras.onBrandSoft,
                    )
                }
            }
        }
        HorizontalDivider(thickness = CrossdriveTheme.spacing.hairline, color = CrossdriveTheme.colors.separator)
        EditProfileFieldRow(
            label = stringResource(R.string.edit_profile_name),
            spokenLabel = stringResource(R.string.edit_profile_name),
            value = draft.name,
            onValueChange = { value -> onUpdateDraft { it.copy(name = value) } },
            placeholder = null,
            error = state.errors[MemberProfileField.Name],
            isPhone = false,
            isLargeFont = isLargeFont,
        )
        EditProfileFieldRow(
            label = stringResource(R.string.edit_profile_mobile),
            spokenLabel = stringResource(R.string.edit_profile_mobile),
            value = draft.mobile,
            onValueChange = { value -> onUpdateDraft { it.copy(mobile = value) } },
            placeholder = stringResource(R.string.edit_profile_mobile_placeholder),
            error = state.errors[MemberProfileField.Mobile],
            isPhone = true,
            isLargeFont = isLargeFont,
        )
        EditProfileReadOnlyRow(
            label = stringResource(R.string.edit_profile_email),
            value = draft.email,
            isLargeFont = isLargeFont,
        )
        Text(
            text = stringResource(R.string.edit_profile_emergency_title),
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xl,
                        bottom = CrossdriveTheme.spacing.xs,
                    ).semantics { heading() },
        )
        HorizontalDivider(thickness = CrossdriveTheme.spacing.hairline, color = CrossdriveTheme.colors.separator)
        EditProfileFieldRow(
            label = stringResource(R.string.edit_profile_name),
            spokenLabel = stringResource(R.string.edit_profile_emergency_name_a11y),
            value = draft.emergencyName,
            onValueChange = { value -> onUpdateDraft { it.copy(emergencyName = value) } },
            placeholder = null,
            error = state.errors[MemberProfileField.EmergencyName],
            isPhone = false,
            isLargeFont = isLargeFont,
        )
        EditProfileFieldRow(
            label = stringResource(R.string.edit_profile_mobile),
            spokenLabel = stringResource(R.string.edit_profile_emergency_mobile_a11y),
            value = draft.emergencyMobile,
            onValueChange = { value -> onUpdateDraft { it.copy(emergencyMobile = value) } },
            placeholder = stringResource(R.string.edit_profile_mobile_placeholder),
            error = state.errors[MemberProfileField.EmergencyMobile],
            isPhone = true,
            isLargeFont = isLargeFont,
        )
        if (state.saveFailed) {
            Text(
                text = stringResource(R.string.edit_profile_save_failed),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.destructive,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CrossdriveTheme.spacing.screenMargin,
                            vertical = CrossdriveTheme.spacing.md,
                        ),
            )
        }
    }
}

@Composable
private fun EditProfileFieldRow(
    label: String,
    spokenLabel: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String?,
    error: MemberProfileError?,
    isPhone: Boolean,
    isLargeFont: Boolean,
) {
    val errorText =
        when (error) {
            MemberProfileError.NameRequired -> stringResource(R.string.edit_profile_error_name)
            MemberProfileError.EmergencyNameRequired -> stringResource(R.string.edit_profile_error_emergency_name)
            MemberProfileError.InvalidMobile -> stringResource(R.string.edit_profile_error_mobile)
            null -> null
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
    ) {
        val fieldBox: @Composable (Modifier) -> Unit = { fieldMod ->
            Box(modifier = fieldMod) {
                if (value.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = CrossdriveTheme.typography.body,
                        color = CrossdriveTheme.colors.labelTertiary,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle =
                        CrossdriveTheme.typography.body.copy(
                            color = CrossdriveTheme.colors.labelPrimary,
                        ),
                    cursorBrush = SolidColor(CrossdriveTheme.colors.accent),
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization =
                                if (isPhone) KeyboardCapitalization.None else KeyboardCapitalization.Words,
                            keyboardType = if (isPhone) KeyboardType.Phone else KeyboardType.Text,
                            autoCorrectEnabled = false,
                        ),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = spokenLabel },
                )
            }
        }
        if (isLargeFont) {
            Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs)) {
                Text(
                    text = label,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                fieldBox(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier =
                        Modifier
                            .width(CrossdriveTheme.sizes.editProfileLabelWidth)
                            .clearAndSetSemantics {},
                )
                fieldBox(Modifier.weight(1f))
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.destructive,
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.xxs),
            )
        }
    }
    HorizontalDivider(thickness = CrossdriveTheme.spacing.hairline, color = CrossdriveTheme.colors.separator)
}

@Composable
private fun EditProfileReadOnlyRow(
    label: String,
    value: String,
    isLargeFont: Boolean,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
    ) {
        if (isLargeFont) {
            Text(
                text = label,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            Text(
                text = value,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.width(CrossdriveTheme.sizes.editProfileLabelWidth),
                )
                Text(
                    text = value,
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    HorizontalDivider(thickness = CrossdriveTheme.spacing.hairline, color = CrossdriveTheme.colors.separator)
}

@Composable
private fun EditProfileSkeleton(modifier: Modifier = Modifier) {
    val loadingA11y = stringResource(R.string.edit_profile_loading_a11y)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(CrossdriveTheme.spacing.screenMargin)
                .cdShimmer()
                .semantics { contentDescription = loadingA11y },
    ) {
        Box(
            modifier =
                Modifier
                    .size(CrossdriveTheme.sizes.editProfileAvatarSize)
                    .clip(CircleShape)
                    .background(CrossdriveTheme.colors.surfacePressed)
                    .clearAndSetSemantics {},
        )
        repeat(EDIT_SKELETON_ROWS) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.minTouchTarget)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                        .background(CrossdriveTheme.colors.surfacePressed)
                        .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun EditProfileProblem(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin),
    ) {
        Text(
            text = message,
            style = CrossdriveTheme.typography.body,
            color = CrossdriveTheme.colors.labelSecondary,
            textAlign = TextAlign.Center,
        )
        TextButton(
            onClick = onRetry,
            modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            Text(
                text = stringResource(R.string.state_error_retry),
                style = CrossdriveTheme.typography.bodyEmphasized,
                color = CrossdriveTheme.colors.accent,
            )
        }
    }
}

@Composable
fun ProfileEditSheetHost(
    userId: String,
    initialProfile: MemberProfile,
    isOffline: Boolean,
    dispatchers: DispatcherProvider,
    onSaved: (MemberProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val editViewModel: EditProfileViewModel =
        viewModel(
            key = "edit_profile_$userId",
            factory =
                EditProfileViewModel.factory(
                    fetch = { initialProfile },
                    update = { /* stub backend: saved locally until account API is wired */ },
                    onSaved = onSaved,
                    dispatchers = dispatchers,
                ),
        )
    val state by editViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(editViewModel) {
        editViewModel.load()
    }
    EditProfileSheet(
        state = state,
        isOffline = isOffline,
        onUpdateDraft = editViewModel::updateDraft,
        onSave = editViewModel::save,
        onRetry = editViewModel::load,
        onDismiss = onDismiss,
    )
}

@Preview(name = "Edit Profile Form Light")
@Composable
private fun EditProfileFormPreview() {
    val sample =
        MemberProfile(
            name = "Joy Bañares",
            mobile = "09175550142",
            email = "joy@example.com",
            emergencyName = "Liza Bañares",
            emergencyMobile = "09175550198",
        )
    CrossdriveTheme(darkTheme = false) {
        EditProfileForm(
            state = EditProfileUiState(loadState = LoadState.Loaded(sample), draft = sample),
            isOffline = false,
            onUpdateDraft = {},
        )
    }
}
