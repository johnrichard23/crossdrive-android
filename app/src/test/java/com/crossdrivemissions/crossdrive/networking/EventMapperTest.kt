package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class EventMapperTest {
    private val mapper = EventMapper()

    @Test
    fun `model drops events missing id title or valid startsAt`() {
        val cases =
            listOf(
                validDto().copy(id = null),
                validDto().copy(id = " "),
                validDto().copy(title = null),
                validDto().copy(title = ""),
                validDto().copy(startsAt = null),
                validDto().copy(startsAt = "not-a-date"),
            )

        for (dto in cases) {
            assertNull(mapper.model(dto))
        }
    }

    @Test
    fun `model maps fields drops non-https image urls and defaults unknown kind to trip`() {
        val dto =
            validDto().copy(
                kind = "conference",
                heroImageURL = "http://insecure.example.com/photo.jpg",
                status = "full",
            )

        val mapped = mapper.model(dto)

        assertEquals(EventKind.Trip, mapped?.kind)
        assertNull(mapped?.heroImageUrl)
        assertTrue(mapped?.isFull == true)
        assertTrue(mapped?.isClosed == true)
        assertEquals(Money(150_000L, "PHP"), mapped?.fee)
    }

    @Test
    fun `model treats closed status as closed but not full`() {
        val mapped = mapper.model(validDto().copy(status = "closed"))

        assertTrue(mapped?.isClosed == true)
        assertFalse(mapped?.isFull == true)
    }

    @Test
    fun `model normalizes currency and sanitizes non-positive capacity and negative counts`() {
        val trimmedPhp =
            validDto().copy(
                fee = MoneyDto(amountMinor = 50_000L, currency = " php "),
                capacity = 0,
                registeredCount = -4,
            )
        val blankCurrency =
            validDto().copy(
                fee = MoneyDto(amountMinor = 50_000L, currency = ""),
                capacity = -10,
                registeredCount = 3,
            )
        val invalidCurrency =
            validDto().copy(
                fee = MoneyDto(amountMinor = 50_000L, currency = "PESO"),
            )

        val mappedTrimmed = mapper.model(trimmedPhp)
        val mappedBlank = mapper.model(blankCurrency)
        val mappedInvalid = mapper.model(invalidCurrency)

        assertEquals(Money(50_000L, "PHP"), mappedTrimmed?.fee)
        assertNull(mappedTrimmed?.capacity)
        assertEquals(0, mappedTrimmed?.registeredCount)
        assertEquals(Money(50_000L, "PHP"), mappedBlank?.fee)
        assertNull(mappedBlank?.capacity)
        assertEquals(3, mappedBlank?.registeredCount)
        assertEquals(Money(50_000L, "PHP"), mappedInvalid?.fee)
    }

    @Test
    fun `models skips invalid entries and sorts soonest first`() {
        val later = validDto().copy(id = "camp", startsAt = "2027-02-19T22:00:00Z")
        val invalid = validDto().copy(id = null)
        val sooner = validDto().copy(id = "behia", startsAt = "2026-12-11T22:00:00Z")

        val result = mapper.models(listOf(later, invalid, sooner))

        assertEquals(listOf("behia", "camp"), result.map { it.id })
        assertEquals(Instant.parse("2026-12-11T22:00:00Z"), result.first().startsAt)
    }

    private fun validDto(): EventDto =
        EventDto(
            id = "behia",
            kind = "trip",
            title = "Behia Mission Trip",
            place = "Bagatao Island",
            startsAt = "2026-12-11T22:00:00Z",
            endsAt = "2026-12-14T10:00:00Z",
            travelTime = "1 hr by boat",
            fee = MoneyDto(amountMinor = 150_000L, currency = "PHP"),
            capacity = 34,
            registeredCount = 22,
            status = "open",
            heroImageURL = "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg",
        )
}
