package com.crossdrivemissions.crossdrive.models

import com.crossdrivemissions.crossdrive.features.pray.PraySampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class PrayFeedTest {
    @Test
    fun `empty pray feed reports isEmpty true`() {
        val feed = PrayFeed()

        assertTrue(feed.isEmpty)
    }

    @Test
    fun `markPrayed increments matching item once and records id`() {
        val base = PraySampleData.guestFeed(now = Instant.parse("2026-12-12T08:00:00Z"))
        val today = requireNotNull(base.today)
        val targetId = today.id
        val initialCount = today.prayedCount

        val afterFirst = base.markPrayed(targetId)
        val afterSecond = afterFirst.markPrayed(targetId)

        assertTrue(afterFirst.hasPrayed(targetId))
        assertEquals(initialCount + 1, afterFirst.today?.prayedCount)
        assertEquals(initialCount + 1, afterSecond.today?.prayedCount)
    }

    @Test
    fun `markPrayed updates nation prayed count`() {
        val base = PraySampleData.guestFeed(now = Instant.parse("2026-12-12T08:00:00Z"))
        val nation = requireNotNull(base.nation)
        val nationId = nation.id
        val initialCount = nation.prayedCount

        val updated = base.markPrayed(nationId)

        assertTrue(updated.hasPrayed(nationId))
        assertEquals(initialCount + 1, updated.nation?.prayedCount)
    }

    @Test
    fun `nation formats population in millions and thousands`() {
        val million =
            NationToPray(
                id = "n1",
                name = "Tausug",
                country = "Philippines",
                population = 1_300_000,
                prayedCount = 12,
            )
        val exactMillion = million.copy(population = 2_000_000)
        val thousands = million.copy(population = 12_500)

        assertEquals("1.3 million", million.formattedPopulation)
        assertEquals("2 million", exactMillion.formattedPopulation)
        assertEquals("12,500", thousands.formattedPopulation)
    }

    @Test
    fun `nation followersLine classifies very few versus percent`() {
        val base =
            NationToPray(
                id = "n1",
                name = "Tausug",
                country = "Philippines",
                population = 1_300_000,
                prayedCount = 12,
            )

        assertEquals(NationFollowers.VeryFew, base.copy(percentEvangelical = 0.1).followersLine)
        assertEquals(
            NationFollowers.AboutInHundred(3),
            base.copy(percentEvangelical = 2.7).followersLine,
        )
        assertNull(base.copy(percentEvangelical = null).followersLine)
    }

    @Test
    fun `nation hides unlicensed or non-https photo url`() {
        val base =
            NationToPray(
                id = "n1",
                name = "Tausug",
                country = "Philippines",
                population = 1_300_000,
                photoUrl = "https://joshuaproject.net/photo.jpg",
                photoLicensed = false,
                readMoreUrl = "http://insecure.example.com",
                prayedCount = 12,
            )

        assertNull(base.displayPhotoUrl)
        assertNull(base.safeReadMoreUrl)
        assertEquals(
            "https://joshuaproject.net/photo.jpg",
            base.copy(photoLicensed = true).displayPhotoUrl,
        )
    }

    @Test
    fun `nation facts omits blank fields`() {
        val nation =
            NationToPray(
                id = "n1",
                name = "Tausug",
                country = "Philippines",
                population = 1_300_000,
                prayedCount = 12,
                religion = "Islam",
                language = "   ",
                bibleStatus = null,
            )

        assertEquals(
            listOf(
                NationFact(NationFactKind.Population, "1.3 million"),
                NationFact(NationFactKind.Country, "Philippines"),
                NationFact(NationFactKind.Religion, "Islam"),
            ),
            nation.facts,
        )
    }

    @Test
    fun `prayer item computes relative posted age`() {
        val now = Instant.parse("2026-12-12T12:00:00Z")
        val item = PrayerItem(id = "p1", body = "Pray", prayedCount = 1)

        assertEquals(
            PrayerPostedAge.Today,
            item.copy(postedAt = now.minus(Duration.ofHours(2))).postedAge(now),
        )
        assertEquals(
            PrayerPostedAge.Yesterday,
            item.copy(postedAt = now.minus(Duration.ofDays(1))).postedAge(now),
        )
        assertEquals(
            PrayerPostedAge.DaysAgo(3),
            item.copy(postedAt = now.minus(Duration.ofDays(3))).postedAge(now),
        )
        assertEquals(
            PrayerPostedAge.WeeksAgo(2),
            item.copy(postedAt = now.minus(Duration.ofDays(14))).postedAge(now),
        )
        assertFalse(PraySampleData.guestFeed(now).isEmpty)
    }
}
