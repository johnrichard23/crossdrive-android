package com.crossdrivemissions.crossdrive.features.giving

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.Gift
import com.crossdrivemissions.crossdrive.models.GiftFrequency
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.Pledge
import com.crossdrivemissions.crossdrive.models.PledgeBank
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class GiveStep {
    Amount,
    Pledge,
    Thanks,
}

enum class GiveToast {
    Copied,
    OfflineToSave,
    OfflineToSend,
    InvalidAmount,
    SaveFailed,
}

enum class SchoolShare {
    Part,
    One,
    MoreThanOne,
}

@Immutable
data class GiveUiState(
    val ministry: Ministry,
    val step: GiveStep = GiveStep.Amount,
    val frequency: GiftFrequency = GiftFrequency.Monthly,
    val pesos: Int = DEFAULT_PESOS,
    val pledge: Pledge? = null,
    val remindMonthly: Boolean = true,
    val paysByBank: Boolean = false,
    val isSending: Boolean = false,
    val isOffline: Boolean = false,
    val toast: GiveToast? = null,
) {
    val gift: Gift
        get() = Gift(frequency = frequency, pesos = pesos)

    val savedGift: Gift
        get() = pledge?.gift ?: gift

    val monthsPerYear: Int
        get() = if (ministry.kind == MinistryKind.School) SCHOOL_MONTHS else YEAR_MONTHS

    val presets: List<Int>
        get() =
            if (frequency == GiftFrequency.Yearly) {
                MONTHLY_PRESETS.map { it * monthsPerYear }
            } else {
                MONTHLY_PRESETS
            }

    val yearMinor: Long
        get() =
            gift.amount.amountMinor *
                if (frequency == GiftFrequency.Monthly) SCHOOL_MONTHS.toLong() else 1L

    val schoolKidMonthMinor: Long?
        get() =
            ministry.fund
                ?.takeIf { ministry.kind == MinistryKind.School }
                ?.costs
                ?.sumOf { it.amount.amountMinor }
                ?.takeIf { it > 0L }

    val coversWholeKid: Boolean
        get() {
            val kidMonth = schoolKidMonthMinor ?: return false
            return yearMinor >= kidMonth * SCHOOL_MONTHS
        }

    val schoolShare: SchoolShare?
        get() {
            val kidMonth = schoolKidMonthMinor ?: return null
            val kidYear = kidMonth * SCHOOL_MONTHS
            return when {
                yearMinor < kidYear -> SchoolShare.Part
                yearMinor == kidYear -> SchoolShare.One
                else -> SchoolShare.MoreThanOne
            }
        }

    val yearTotalMoney: Money
        get() = Money(amountMinor = yearMinor, currency = "PHP")

    companion object {
        const val MINIMUM_PESOS = 300
        const val MAXIMUM_PESOS = 10_000_000
        const val DEFAULT_PESOS = 800
        const val SCHOOL_MONTHS = 10
        const val YEAR_MONTHS = 12
        val MONTHLY_PRESETS: List<Int> = listOf(300, 500, 800, 1200)
    }
}

/**
 * ViewModel for the Give sheet (matches iOS GiveViewModel.swift).
 * The app never holds or takes money; CrossDrive confirms gifts externally.
 */
class GiveViewModel(
    ministry: Ministry,
    private val createPledge: suspend (Gift, String, String) -> Pledge,
    private val markGiftSent: suspend (String, Boolean) -> Unit,
    private val dispatchers: DispatcherProvider,
    initialOffline: Boolean = false,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GiveUiState(ministry = ministry, isOffline = initialOffline))
    val uiState: StateFlow<GiveUiState> = _uiState.asStateFlow()

    private val idempotencyKey: String = UUID.randomUUID().toString()

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun setFrequency(newFrequency: GiftFrequency) {
        _uiState.update { current ->
            if (current.isSending || current.frequency == newFrequency) {
                current
            } else {
                val nextPesos =
                    when {
                        newFrequency == GiftFrequency.Yearly -> current.pesos * current.monthsPerYear
                        current.frequency == GiftFrequency.Yearly ->
                            (current.pesos / current.monthsPerYear).coerceAtLeast(GiveUiState.MINIMUM_PESOS)
                        else -> current.pesos
                    }
                current.copy(frequency = newFrequency, pesos = nextPesos)
            }
        }
    }

    fun choosePreset(amountPesos: Int) {
        _uiState.update { current ->
            if (current.isSending) {
                current
            } else {
                current.copy(pesos = amountPesos.coerceAtLeast(GiveUiState.MINIMUM_PESOS))
            }
        }
    }

    fun setCustomAmount(raw: String): Boolean {
        val cleaned = raw.filter { !it.isWhitespace() && it != ',' && it != '₱' }
        val amount = cleaned.toIntOrNull()
        val valid = amount != null && amount in GiveUiState.MINIMUM_PESOS..GiveUiState.MAXIMUM_PESOS
        _uiState.update { current ->
            when {
                current.isSending -> current
                !valid -> current.copy(toast = GiveToast.InvalidAmount)
                else -> current.copy(pesos = amount)
            }
        }
        return valid
    }

    fun toggleBankPayment() {
        _uiState.update { it.copy(paysByBank = !it.paysByBank) }
    }

    fun setRemindMonthly(remind: Boolean) {
        _uiState.update { if (it.isSending) it else it.copy(remindMonthly = remind) }
    }

    fun showToast(toast: GiveToast) {
        _uiState.update { it.copy(toast = toast) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun savePledge() {
        val current = _uiState.value
        if (current.isSending || current.step != GiveStep.Amount) return
        if (current.isOffline) {
            _uiState.update { it.copy(toast = GiveToast.OfflineToSave) }
            return
        }
        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch(dispatchers.main) {
            try {
                val saved = createPledge(current.gift, current.ministry.id, idempotencyKey)
                _uiState.update { it.copy(pledge = saved, step = GiveStep.Pledge, isSending = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (
                @Suppress("TooGenericExceptionCaught")
                _: Throwable,
            ) {
                _uiState.update { it.copy(isSending = false, toast = GiveToast.SaveFailed) }
            }
        }
    }

    fun markSent() {
        val current = _uiState.value
        val pledge = current.pledge
        if (pledge == null || current.isSending || current.step != GiveStep.Pledge) return
        if (current.isOffline) {
            _uiState.update { it.copy(toast = GiveToast.OfflineToSend) }
            return
        }
        _uiState.update { it.copy(isSending = true) }
        viewModelScope.launch(dispatchers.main) {
            try {
                val remind = pledge.gift.frequency == GiftFrequency.Monthly && current.remindMonthly
                markGiftSent(pledge.reference, remind)
                _uiState.update { it.copy(step = GiveStep.Thanks, isSending = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (
                @Suppress("TooGenericExceptionCaught")
                _: Throwable,
            ) {
                _uiState.update { it.copy(isSending = false, toast = GiveToast.SaveFailed) }
            }
        }
    }

    companion object {
        fun stubPledge(gift: Gift): Pledge =
            Pledge(
                reference = "CD-GIFT-0142",
                gift = gift,
                gcashNumber = "0917 000 0000",
                accountName = "CrossDrive Missions",
                bank = PledgeBank(name = "BDO", account = "0012 3456 7890"),
            )

        fun factory(
            ministry: Ministry,
            dispatchers: DispatcherProvider,
            initialOffline: Boolean = false,
            createPledge: suspend (Gift, String, String) -> Pledge = { gift, _, _ -> stubPledge(gift) },
            markGiftSent: suspend (String, Boolean) -> Unit = { _, _ -> },
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GiveViewModel(
                        ministry = ministry,
                        createPledge = createPledge,
                        markGiftSent = markGiftSent,
                        dispatchers = dispatchers,
                        initialOffline = initialOffline,
                    ) as T
            }
    }
}
