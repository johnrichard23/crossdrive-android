package com.crossdrivemissions.crossdrive.models

import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.ministries.MinistriesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MinistrySectionTest {
    @Test
    fun `kinds returns present kinds in fixed display order`() {
        val list =
            listOf(
                Ministry(id = "s1", name = "Farming", kind = MinistryKind.Skill),
                Ministry(id = "b1", name = "Gatbo", kind = MinistryKind.BibleStudy),
                Ministry(id = "f1", name = "School fund", kind = MinistryKind.School),
            )

        assertEquals(
            listOf(MinistryKind.BibleStudy, MinistryKind.School, MinistryKind.Skill),
            MinistrySection.kinds(list),
        )
    }

    @Test
    fun `sections filters to selected kind when provided`() {
        val list =
            listOf(
                Ministry(id = "b1", name = "Gatbo", kind = MinistryKind.BibleStudy),
                Ministry(id = "s1", name = "Farming", kind = MinistryKind.Skill),
            )

        val sections = MinistrySection.sections(from = list, showing = MinistryKind.Skill)

        assertEquals(1, sections.size)
        assertEquals(MinistryKind.Skill, sections.first().kind)
        assertEquals(listOf("s1"), sections.first().ministries.map { it.id })
    }

    @Test
    fun `sharedSchedule returns common schedule for multi-place bible studies`() {
        val section =
            MinistrySection(
                kind = MinistryKind.BibleStudy,
                ministries =
                    listOf(
                        Ministry(id = "b1", name = "Gatbo", schedule = "Every week", kind = MinistryKind.BibleStudy),
                        Ministry(
                            id = "b2",
                            name = "San Isidro",
                            schedule = "Every week",
                            kind = MinistryKind.BibleStudy,
                        ),
                    ),
            )

        assertEquals("Every week", section.sharedSchedule)
    }

    @Test
    fun `sharedSchedule is null when schedules differ or only one community exists`() {
        val differing =
            MinistrySection(
                kind = MinistryKind.BibleStudy,
                ministries =
                    listOf(
                        Ministry(id = "b1", name = "Gatbo", schedule = "Every week", kind = MinistryKind.BibleStudy),
                        Ministry(
                            id = "b2",
                            name = "San Isidro",
                            schedule = "Every Sunday",
                            kind = MinistryKind.BibleStudy,
                        ),
                    ),
            )
        val single =
            MinistrySection(
                kind = MinistryKind.BibleStudy,
                ministries =
                    listOf(
                        Ministry(id = "b1", name = "Gatbo", schedule = "Every week", kind = MinistryKind.BibleStudy),
                    ),
            )

        assertNull(differing.sharedSchedule)
        assertNull(single.sharedSchedule)
    }

    @Test
    fun `MinistryFund computes kidsFraction, raised fraction, toGo, and kidMonthMinor safely`() {
        val fund =
            MinistryFund(
                kidsPaid = 12,
                kidsGoal = 20,
                raised = Money(9_600_000L),
                goal = Money(16_000_000L),
                costs =
                    listOf(
                        MinistryFundCost("School fees", Money(45_000L)),
                        MinistryFundCost("Jeepney fare", Money(25_000L)),
                        MinistryFundCost("Notebooks", Money(10_000L)),
                    ),
            )
        val emptyFund = MinistryFund(kidsPaid = 0, kidsGoal = 0)

        assertEquals(0.6f, fund.kidsFraction, 0.001f)
        assertEquals(0.6f, fund.fraction, 0.001f)
        assertEquals(Money(6_400_000L), fund.toGo)
        assertEquals(80_000L, fund.kidMonthMinor)
        assertEquals(0f, emptyFund.kidsFraction, 0.001f)
        assertEquals(0f, emptyFund.fraction, 0.001f)
        assertNull(emptyFund.toGo)
        assertNull(emptyFund.kidMonthMinor)
    }

    @Test
    fun `MinistryFund ignores mismatched currencies in fraction and toGo`() {
        val mismatched =
            MinistryFund(
                kidsPaid = 5,
                kidsGoal = 10,
                raised = Money(amountMinor = 500_000L, currency = "USD"),
                goal = Money(amountMinor = 1_000_000L, currency = "PHP"),
            )

        assertEquals(0f, mismatched.fraction, 0.001f)
        assertNull(mismatched.toGo)
    }

    @Test
    fun `MinistriesUiState falls back to all sections when selectedKind is not present`() {
        val list = listOf(Ministry(id = "b1", name = "Gatbo", kind = MinistryKind.BibleStudy))
        val state =
            MinistriesUiState(
                loadState = LoadState.Loaded(list),
                selectedKind = MinistryKind.Skill,
            )

        assertNull(state.effectiveKind)
        assertEquals(1, state.sections.size)
        assertEquals(MinistryKind.BibleStudy, state.sections.first().kind)
    }
}
