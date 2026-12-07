package com.crossdrivemissions.crossdrive.features.registration

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.SecureScreenEffect
import com.crossdrivemissions.crossdrive.features.entry.EntryDragHandle
import com.crossdrivemissions.crossdrive.features.entry.EntryPrimaryButton
import com.crossdrivemissions.crossdrive.features.entry.EntryStatusLine
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val REGISTRATION_SHEET_HEIGHT_FRACTION = 0.92f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationSheet(
    state: RegistrationUiState,
    payState: PayTripUiState?,
    onAction: (RegistrationAction) -> Unit,
    onPayMarkSent: () -> Unit,
    onPayShowAgain: () -> Unit,
    onPayRevealGCash: () -> Unit,
    onPayCopied: () -> Unit,
    onPayDismissToast: () -> Unit,
    onClose: (registered: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreenEffect()

    val isSending = state.sendState == RegistrationSendState.Sending
    val blockDismiss = state.hasUnsavedChanges || isSending
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { target -> target != SheetValue.Hidden || !blockDismiss },
        )
    val colors = CrossdriveTheme.colors
    val sizes = CrossdriveTheme.sizes

    ModalBottomSheet(
        onDismissRequest = {
            when {
                isSending -> Unit
                state.hasUnsavedChanges -> onAction(RegistrationAction.RequestCancel)
                else -> onClose(state.result != null)
            }
        },
        sheetState = sheetState,
        properties =
            ModalBottomSheetProperties(
                securePolicy = SecureFlagPolicy.SecureOn,
                shouldDismissOnBackPress = false,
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
        BackHandler(enabled = !isSending) {
            if (state.hasUnsavedChanges) {
                onAction(RegistrationAction.RequestCancel)
            } else {
                onClose(state.result != null)
            }
        }
        RegistrationSheetBody(
            state = state,
            payState = payState,
            onAction = onAction,
            onPayMarkSent = onPayMarkSent,
            onPayShowAgain = onPayShowAgain,
            onPayRevealGCash = onPayRevealGCash,
            onPayCopied = onPayCopied,
            onPayDismissToast = onPayDismissToast,
            onClose = onClose,
            modifier = Modifier.fillMaxHeight(REGISTRATION_SHEET_HEIGHT_FRACTION),
        )
    }

    if (state.showDiscardDialog) {
        RegistrationDiscardDialog(
            onKeepGoing = { onAction(RegistrationAction.DismissCancelDialog) },
            onDiscard = {
                onAction(RegistrationAction.DismissCancelDialog)
                onClose(false)
            },
        )
    }
}

@Composable
private fun RegistrationDiscardDialog(
    onKeepGoing: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val radius = CrossdriveTheme.radius

    AlertDialog(
        onDismissRequest = onKeepGoing,
        shape = RoundedCornerShape(radius.card),
        containerColor = colors.surface,
        titleContentColor = colors.labelPrimary,
        textContentColor = colors.labelSecondary,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(stringResource(R.string.reg_discard_title), style = typography.title3) },
        text = { Text(stringResource(R.string.reg_discard_body), style = typography.body) },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text(
                    text = stringResource(R.string.reg_discard_leave),
                    style = typography.buttonLabel,
                    color = colors.destructive,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepGoing) {
                Text(
                    text = stringResource(R.string.reg_discard_keep),
                    style = typography.buttonLabel,
                    color = colors.accent,
                )
            }
        },
    )
}

@Composable
internal fun RegistrationSheetBody(
    state: RegistrationUiState,
    payState: PayTripUiState?,
    onAction: (RegistrationAction) -> Unit,
    onPayMarkSent: () -> Unit,
    onPayShowAgain: () -> Unit,
    onPayRevealGCash: () -> Unit,
    onPayCopied: () -> Unit,
    onPayDismissToast: () -> Unit,
    onClose: (registered: Boolean) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val spacing = CrossdriveTheme.spacing
    val keyboard = LocalSoftwareKeyboardController.current
    val isSending = state.sendState == RegistrationSendState.Sending
    val title =
        stringResource(
            if (state.detail.event.kind == EventKind.Camp) {
                R.string.reg_title_camp
            } else {
                R.string.reg_title_trip
            },
        )
    val backLabel =
        if (state.showPayScreen) {
            stringResource(R.string.reg_step_done)
        } else {
            state.previousStep?.let { registrationStepLabel(it) }
        }
    val backDescription = backLabel?.let { stringResource(R.string.reg_back_to, it) }
    val scrollState = rememberScrollState()

    LaunchedEffect(state.stepIndex, state.showPayScreen) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
    ) {
        RegistrationTopBar(
            title = if (state.showPayScreen) "" else title,
            backLabel = backLabel,
            backContentDescription = backDescription,
            showCancel = !state.isDone && !state.showPayScreen,
            enabled = !isSending,
            onBack = {
                keyboard?.hide()
                onAction(if (state.showPayScreen) RegistrationAction.ClosePay else RegistrationAction.Back)
            },
            onCancel = {
                keyboard?.hide()
                if (state.hasUnsavedChanges) {
                    onAction(RegistrationAction.RequestCancel)
                } else {
                    onClose(false)
                }
            },
            modifier = Modifier.padding(horizontal = spacing.screenMargin),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.sm),
        ) {
            val result = state.result
            if (state.showPayScreen && result != null && payState != null) {
                PayTripScreen(
                    detail = state.detail,
                    registration = result,
                    state = payState,
                    onShowAgain = onPayShowAgain,
                    onRevealGCash = onPayRevealGCash,
                    onCopied = onPayCopied,
                    onDismissToast = onPayDismissToast,
                )
            } else {
                RegistrationFlowBody(state = state, onAction = onAction)
            }
        }

        SheetFooterBar(
            state = state,
            payState = payState,
            isSending = isSending,
            onContinue = {
                keyboard?.hide()
                onAction(RegistrationAction.Continue)
            },
            onPayMarkSent = onPayMarkSent,
            onPayLater = {
                keyboard?.hide()
                onAction(RegistrationAction.ClosePay)
            },
            onClose = onClose,
        )
    }
}

@Composable
private fun SheetFooterBar(
    state: RegistrationUiState,
    payState: PayTripUiState?,
    isSending: Boolean,
    onContinue: () -> Unit,
    onPayMarkSent: () -> Unit,
    onPayLater: () -> Unit,
    onClose: (registered: Boolean) -> Unit,
) {
    if (state.showPayScreen && payState != null) {
        PayTripBottomBar(
            payState = payState,
            onMarkSent = onPayMarkSent,
            onPayLater = onPayLater,
            onDone = { onClose(true) },
        )
    } else if (state.isDone) {
        SheetFooterSurface {
            EntryPrimaryButton(
                label = stringResource(R.string.reg_done_go_my_trip),
                enabled = true,
                isLoading = false,
                loadingLabel = stringResource(R.string.reg_done_go_my_trip),
                onClick = { onClose(true) },
            )
        }
    } else {
        RegistrationBottomBar(
            state = state,
            isSending = isSending,
            onContinue = onContinue,
        )
    }
}

@Composable
private fun RegistrationBottomBar(
    state: RegistrationUiState,
    isSending: Boolean,
    onContinue: () -> Unit,
) {
    val isLastSlot = state.sendState == RegistrationSendState.LastSlotTaken
    if (!state.isOffline && isLastSlot) return

    SheetFooterSurface {
        if (state.isOffline) {
            EntryStatusLine(
                iconRes = R.drawable.ic_cd_globe,
                text = stringResource(R.string.reg_offline_line),
            )
        }
        if (!isLastSlot) {
            val ctaLabel =
                when {
                    state.step != RegistrationStep.Waiver -> stringResource(R.string.reg_continue)
                    state.sendState is RegistrationSendState.Failed -> stringResource(R.string.reg_try_again)
                    else -> stringResource(R.string.reg_sign_and_continue)
                }
            EntryPrimaryButton(
                label = ctaLabel,
                enabled = !state.isOffline || state.step != RegistrationStep.Waiver,
                isLoading = isSending,
                loadingLabel = stringResource(R.string.reg_sending),
                onClick = onContinue,
            )
        }
    }
}

@Composable
private fun PayTripBottomBar(
    payState: PayTripUiState,
    onMarkSent: () -> Unit,
    onPayLater: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    SheetFooterSurface {
        if (payState.progress == PayProgress.ToPay) {
            if (payState.isOffline) {
                EntryStatusLine(
                    iconRes = R.drawable.ic_cd_globe,
                    text = stringResource(R.string.pay_toast_offline),
                )
            }
            EntryPrimaryButton(
                label = stringResource(R.string.pay_ive_sent_it),
                enabled = !payState.isOffline,
                isLoading = payState.isSending,
                loadingLabel = stringResource(R.string.reg_sending),
                onClick = onMarkSent,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = sizes.minTouchTarget)
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(enabled = !payState.isSending, role = Role.Button, onClick = onPayLater)
                        .padding(horizontal = spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.pay_later),
                    style = typography.bodyEmphasized,
                    color = colors.accent,
                )
            }
        } else {
            EntryPrimaryButton(
                label = stringResource(R.string.reg_done_button),
                enabled = true,
                isLoading = false,
                loadingLabel = stringResource(R.string.reg_done_button),
                onClick = onDone,
            )
        }
    }
}

@Composable
private fun SheetFooterSurface(
    content: @Composable () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth().background(colors.surface),
    ) {
        HorizontalDivider(thickness = spacing.hairline, color = colors.separator)
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.sm),
        ) {
            content()
        }
    }
}

@Composable
private fun RegistrationFlowBody(
    state: RegistrationUiState,
    onAction: (RegistrationAction) -> Unit,
) {
    val motion = CrossdriveTheme.motion

    RegistrationStepBar(steps = state.steps, currentIndex = state.stepIndex)
    Crossfade(
        targetState = state.step,
        animationSpec = motion.enterSpec(),
        label = "registrationStepCrossfade",
    ) { step ->
        when (step) {
            RegistrationStep.Role -> RegistrationRoleStep(state = state, onAction = onAction)
            RegistrationStep.Details -> RegistrationDetailsStep(state = state, onAction = onAction)
            RegistrationStep.Waiver -> RegistrationWaiverStep(state = state, onAction = onAction)
            RegistrationStep.Done -> RegistrationDoneStep(state = state, onAction = onAction)
        }
    }
}
