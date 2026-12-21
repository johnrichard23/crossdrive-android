package com.crossdrivemissions.crossdrive.features.giving

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.SecureScreenEffect
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.features.entry.EntryDragHandle
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.networking.GivingApi
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.util.UUID

private const val GIVE_SHEET_HEIGHT_FRACTION = 0.92f

/**
 * Give modal sheet (S09 / iOS GiveView.swift): Amount -> Pledge -> Salamat.
 * Uses FLAG_SECURE to keep payment reference numbers out of recents/screenshots.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiveSheet(
    state: GiveUiState,
    userName: String?,
    onSelectFrequency: (com.crossdrivemissions.crossdrive.models.GiftFrequency) -> Unit,
    onChoosePreset: (Int) -> Unit,
    onCustomAmount: (String) -> Boolean,
    onContinue: () -> Unit,
    onMarkSent: () -> Unit,
    onToggleBank: () -> Unit,
    onToggleRemind: (Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onDismissToast: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreenEffect()
    val snackbarHostState = remember { SnackbarHostState() }
    val minimumText = remember { Money(GiveUiState.MINIMUM_PESOS * 100L).formatted }
    val toastText =
        when (state.toast) {
            GiveToast.Copied -> stringResource(R.string.give_copied)
            GiveToast.OfflineToSave -> stringResource(R.string.give_offline_save)
            GiveToast.OfflineToSend -> stringResource(R.string.give_offline_send)
            GiveToast.InvalidAmount -> stringResource(R.string.give_invalid_amount, minimumText)
            GiveToast.SaveFailed -> stringResource(R.string.give_save_failed)
            null -> null
        }

    LaunchedEffect(toastText) {
        val message = toastText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    val isSending by rememberUpdatedState(state.isSending)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = remember { { target: SheetValue -> target != SheetValue.Hidden || !isSending } },
        )

    ModalBottomSheet(
        onDismissRequest = { if (!state.isSending) onClose() },
        sheetState = sheetState,
        properties =
            ModalBottomSheetProperties(
                securePolicy = SecureFlagPolicy.SecureOn,
                shouldDismissOnBackPress = !state.isSending,
            ),
        shape =
            RoundedCornerShape(
                topStart = CrossdriveTheme.sizes.sheetCornerRadius,
                topEnd = CrossdriveTheme.sizes.sheetCornerRadius,
            ),
        containerColor = CrossdriveTheme.colors.background,
        contentColor = CrossdriveTheme.colors.labelPrimary,
        dragHandle = { EntryDragHandle() },
        modifier = modifier,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(GIVE_SHEET_HEIGHT_FRACTION)
                    .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                if (state.step != GiveStep.Thanks) {
                    GiveTopBar(
                        title = state.ministry.name,
                        enabled = !state.isSending,
                        onCancel = onClose,
                    )
                    HorizontalDivider(color = CrossdriveTheme.colors.separator)
                }
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                ) {
                    Crossfade(
                        targetState = state.step,
                        animationSpec = CrossdriveTheme.motion.enterSpec(),
                        label = "giveStepCrossfade",
                    ) { step ->
                        when (step) {
                            GiveStep.Amount ->
                                Box(modifier = Modifier.padding(CrossdriveTheme.spacing.screenMargin)) {
                                    GiveAmountStep(
                                        state = state,
                                        onSelectFrequency = onSelectFrequency,
                                        onChoosePreset = onChoosePreset,
                                        onCustomAmount = onCustomAmount,
                                    )
                                }
                            GiveStep.Pledge ->
                                Box(modifier = Modifier.padding(CrossdriveTheme.spacing.screenMargin)) {
                                    GivePledgeStep(
                                        state = state,
                                        onCopy = onCopy,
                                        onToggleRemind = onToggleRemind,
                                    )
                                }
                            GiveStep.Thanks ->
                                GiveThanksStep(state = state, userName = userName)
                        }
                    }
                }
                GiveBottomBar(
                    state = state,
                    onContinue = onContinue,
                    onMarkSent = onMarkSent,
                    onToggleBank = onToggleBank,
                    onClose = onClose,
                )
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
}

@Composable
private fun GiveTopBar(
    title: String,
    enabled: Boolean,
    onCancel: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = CrossdriveTheme.spacing.screenMargin),
    ) {
        Text(
            text = title,
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        TextButton(
            onClick = onCancel,
            enabled = enabled,
            modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            Text(
                text = stringResource(R.string.give_cancel),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.accent,
            )
        }
    }
}

@Composable
private fun GiveBottomBar(
    state: GiveUiState,
    onContinue: () -> Unit,
    onMarkSent: () -> Unit,
    onToggleBank: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.screenMargin,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
    ) {
        val labelRes =
            when (state.step) {
                GiveStep.Amount -> R.string.give_continue
                GiveStep.Pledge -> R.string.give_ive_sent_it
                GiveStep.Thanks -> R.string.give_done
            }
        val action =
            when (state.step) {
                GiveStep.Amount -> onContinue
                GiveStep.Pledge -> onMarkSent
                GiveStep.Thanks -> onClose
            }
        Button(
            onClick = action,
            enabled = !state.isSending,
            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = CrossdriveTheme.colors.accent,
                    contentColor = CrossdriveTheme.colors.onAccent,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight),
        ) {
            if (state.isSending) {
                CircularProgressIndicator(
                    strokeWidth = CrossdriveTheme.sizes.entrySpinnerStroke,
                    color = CrossdriveTheme.colors.onAccent,
                    modifier = Modifier.size(CrossdriveTheme.sizes.entrySpinnerSize),
                )
            } else {
                Text(
                    text = stringResource(labelRes),
                    style = CrossdriveTheme.typography.buttonLabel,
                )
            }
        }
        if (state.step == GiveStep.Pledge && state.pledge?.bank != null) {
            TextButton(
                onClick = onToggleBank,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text =
                        stringResource(
                            if (state.paysByBank) R.string.give_pay_gcash_instead else R.string.give_pay_bank_instead,
                        ),
                    style = CrossdriveTheme.typography.buttonLabel,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
fun GiveSheetHost(
    ministry: Ministry,
    isOffline: Boolean,
    userName: String?,
    dispatchers: DispatcherProvider,
    onClose: () -> Unit,
    givingApi: GivingApi? = null,
) {
    val context = LocalContext.current
    val sheetKey = rememberSaveable(ministry.id) { "give_${ministry.id}_${UUID.randomUUID()}" }
    val vm: GiveViewModel =
        viewModel(
            key = sheetKey,
            factory =
                if (givingApi != null) {
                    GiveViewModel.factory(
                        ministry = ministry,
                        dispatchers = dispatchers,
                        initialOffline = isOffline,
                        createPledge = { gift, ministryId, key ->
                            givingApi.createPledge(ministryId = ministryId, gift = gift, idempotencyKey = key)
                        },
                        markGiftSent = { reference, remind ->
                            givingApi.markGiftSent(reference = reference, remindMonthly = remind)
                        },
                    )
                } else {
                    GiveViewModel.factory(
                        ministry = ministry,
                        dispatchers = dispatchers,
                        initialOffline = isOffline,
                    )
                },
        )
    val state by vm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(vm, isOffline) {
        vm.setOffline(isOffline)
    }

    GiveSheet(
        state = state,
        userName = userName,
        onSelectFrequency = vm::setFrequency,
        onChoosePreset = vm::choosePreset,
        onCustomAmount = vm::setCustomAmount,
        onContinue = vm::savePledge,
        onMarkSent = vm::markSent,
        onToggleBank = vm::toggleBankPayment,
        onToggleRemind = vm::setRemindMonthly,
        onCopy = { value ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("gift", value))
                vm.showToast(GiveToast.Copied)
            }
        },
        onDismissToast = vm::consumeToast,
        onClose = onClose,
    )
}
