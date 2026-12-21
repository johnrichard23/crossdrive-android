package com.crossdrivemissions.crossdrive.features.giving

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.Gift
import com.crossdrivemissions.crossdrive.models.GiftFrequency
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.models.MinistryFundCost
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.Money
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GiveViewModelTest {
    private val schoolMinistry =
        Ministry(
            id = "school-fund",
            kind = MinistryKind.School,
            name = "School fund",
            summary = "School fees and notebooks",
            fund =
                MinistryFund(
                    kidsPaid = 12,
                    kidsGoal = 20,
                    raised = Money(amountMinor = 9_600_000L),
                    goal = Money(amountMinor = 16_000_000L),
                    costs =
                        listOf(
                            MinistryFundCost("School fees", Money(amountMinor = 45_000L)),
                            MinistryFundCost("Jeepney fare", Money(amountMinor = 25_000L)),
                            MinistryFundCost("Notebooks", Money(amountMinor = 10_000L)),
                        ),
                ),
        )

    private fun testDispatchers(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }

    @Test
    fun `frequency switch scales pesos by school months`() {
        val dispatcher = StandardTestDispatcher()
        val vm =
            GiveViewModel(
                ministry = schoolMinistry,
                createPledge = { gift, _, _ -> GiveViewModel.stubPledge(gift) },
                markGiftSent = { _, _ -> },
                dispatchers = testDispatchers(dispatcher),
            )

        assertEquals(800, vm.uiState.value.pesos)
        assertEquals(SchoolShare.One, vm.uiState.value.schoolShare)
        assertTrue(vm.uiState.value.coversWholeKid)

        vm.setFrequency(GiftFrequency.Yearly)
        assertEquals(8_000, vm.uiState.value.pesos)

        vm.setFrequency(GiftFrequency.Monthly)
        assertEquals(800, vm.uiState.value.pesos)
    }

    @Test
    fun `custom amount rejects below minimum and accepts formatted pesos`() {
        val dispatcher = StandardTestDispatcher()
        val vm =
            GiveViewModel(
                ministry = schoolMinistry,
                createPledge = { gift, _, _ -> GiveViewModel.stubPledge(gift) },
                markGiftSent = { _, _ -> },
                dispatchers = testDispatchers(dispatcher),
            )

        assertFalse(vm.setCustomAmount("100"))
        assertEquals(GiveToast.InvalidAmount, vm.uiState.value.toast)
        assertEquals(800, vm.uiState.value.pesos)

        assertTrue(vm.setCustomAmount("₱1,500"))
        assertEquals(1500, vm.uiState.value.pesos)
        assertEquals(150_000L, vm.uiState.value.gift.amount.amountMinor)
    }

    @Test
    fun `savePledge and markSent transition from Amount to Pledge to Thanks`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                var markedReference: String? = null
                val vm =
                    GiveViewModel(
                        ministry = schoolMinistry,
                        createPledge = { gift: Gift, _, _ -> GiveViewModel.stubPledge(gift) },
                        markGiftSent = { ref, _ -> markedReference = ref },
                        dispatchers = testDispatchers(dispatcher),
                    )

                vm.savePledge()
                advanceUntilIdle()
                assertEquals(GiveStep.Pledge, vm.uiState.value.step)

                vm.markSent()
                advanceUntilIdle()
                assertEquals(GiveStep.Thanks, vm.uiState.value.step)
                assertEquals("CD-GIFT-0142", markedReference)
            } finally {
                Dispatchers.resetMain()
            }
        }
}
