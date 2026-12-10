package com.crossdrivemissions.crossdrive.models

import com.crossdrivemissions.crossdrive.features.ministries.MinistryDetailSampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class MinistryDetailTest {
    @Test
    fun `MinistryUpdate formats postedAt in Asia Manila locale`() {
        val update =
            MinistryUpdate(
                id = "u1",
                text = "Study complete",
                postedAt = Instant.parse("2026-11-09T02:00:00Z"),
            )
        val noDate = MinistryUpdate(id = "u2", text = "No date")

        assertEquals("Nov 9", update.dateLabel)
        assertNull(noDate.dateLabel)
    }

    @Test
    fun `MinistryNeed fraction handles normal, zero goal, clamped, and mismatched currencies`() {
        val normal =
            MinistryNeed(
                title = "Bibles",
                raised = Money(amountMinor = 1_200_000L),
                goal = Money(amountMinor = 3_000_000L),
            )
        val zeroGoal =
            MinistryNeed(
                title = "Zero",
                raised = Money(amountMinor = 100L),
                goal = Money(amountMinor = 0L),
            )
        val exceeded =
            MinistryNeed(
                title = "Exceeded",
                raised = Money(amountMinor = 500_000L),
                goal = Money(amountMinor = 100_000L),
            )
        val mismatched =
            MinistryNeed(
                title = "Mismatch",
                raised = Money(amountMinor = 100_000L, currency = "USD"),
                goal = Money(amountMinor = 200_000L, currency = "PHP"),
            )

        assertEquals(0.4f, normal.fraction, 0.001f)
        assertEquals(0f, zeroGoal.fraction, 0.001f)
        assertEquals(1f, exceeded.fraction, 0.001f)
        assertEquals(0f, mismatched.fraction, 0.001f)
    }

    @Test
    fun `MinistryDetailSampleData resolves known ministry ids and returns null for unknown`() {
        val known = MinistryDetailSampleData.detailFor("bible-studies")
        val school = MinistryDetailSampleData.detailFor("school-fund")
        val unknown = MinistryDetailSampleData.detailFor("non-existent")

        assertNotNull(known)
        assertEquals("Gatbo", known?.ministry?.name)
        assertNotNull(school?.ministry?.fund)
        assertNull(unknown)
    }
}
