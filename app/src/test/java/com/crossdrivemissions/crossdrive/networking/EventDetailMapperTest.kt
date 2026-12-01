package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventDetailMapperTest {
    private val mapper = EventDetailMapper()

    @Test
    fun `detail returns null when nested event cannot be mapped`() {
        val dto = fullDto().copy(event = EventDto(id = "", title = "Missing", startsAt = null))

        assertNull(mapper.detail(dto))
    }

    @Test
    fun `detail drops meetup unless registration status is going`() {
        val guest = mapper.detail(fullDto(status = null))
        val waitlisted = mapper.detail(fullDto(status = "waitlisted"))
        val going = mapper.detail(fullDto(status = "going"))

        assertNull(guest?.meetup)
        assertNull(waitlisted?.meetup)
        assertEquals("Magallanes port", going?.meetup?.point)
        assertEquals("5:30 AM", going?.meetup?.time)
        assertEquals(RegistrationStatus.Going, going?.registration?.status)
    }

    @Test
    fun `detail sanitizes urls coordinates roles covers people count and bringList`() {
        val dto =
            fullDto(status = "going").copy(
                photos =
                    listOf(
                        "https://example.com/a.jpg",
                        "http://insecure.example.com/b.jpg",
                        "https:///no-host",
                    ),
                people = 0,
                location = EventDetailDto.LocationDto("Bad", "Area", latitude = 95.0, longitude = 120.0),
                roles =
                    listOf(
                        EventDetailDto.RoleDto(id = "", name = "Invalid"),
                        EventDetailDto.RoleDto(id = "kids", name = "Kids", summary = "Play", slotsLeft = -2),
                    ),
                covers =
                    listOf(
                        EventDetailDto.CoverDto(id = " ", name = "Missing id"),
                        EventDetailDto.CoverDto(id = "boat", name = "Boat", icon = "boat"),
                    ),
                bringList = listOf(" ", "Bible", " Water bottle "),
                waiver = EventDetailDto.WaiverDto(text = "Sign", pdfUrl = "http://insecure.example.com/w.pdf"),
                pay = EventDetailDto.PayDto(qrUrl = "http://insecure.example.com/qr.png", gcash = " "),
            )

        val mapped = mapper.detail(dto)

        assertEquals(listOf("https://example.com/a.jpg"), mapped?.photoUrls)
        assertNull(mapped?.peopleCount)
        assertNull(mapped?.location)
        assertEquals(listOf("kids"), mapped?.roles?.map { it.id })
        assertEquals(0, mapped?.roles?.first()?.slotsLeft)
        assertEquals(listOf("boat"), mapped?.covers?.map { it.id })
        assertEquals(listOf("Bible", "Water bottle"), mapped?.bringList)
        assertNull(mapped?.waiver?.pdfUrl)
        assertNull(mapped?.pay)
    }

    private fun fullDto(status: String? = "going"): EventDetailDto =
        EventDetailDto(
            event =
                EventDto(
                    id = "behia",
                    kind = "trip",
                    title = "Behia Mission Trip",
                    place = "Bagatao Island",
                    startsAt = "2026-12-11T22:00:00Z",
                    endsAt = "2026-12-14T10:00:00Z",
                ),
            summary = "Many families have not heard.",
            background = "Background text.",
            photos = listOf("https://example.com/hero.jpg"),
            roles = listOf(EventDetailDto.RoleDto("kids", "Kids' camp", "Songs", "kids", 3)),
            people = 1200,
            location = EventDetailDto.LocationDto("Bagatao Island", "Magallanes", 12.8075, 123.8761),
            covers = listOf(EventDetailDto.CoverDto("boat", "Boat", "boat")),
            notCovered = "snacks",
            bringList = listOf("Bible"),
            registration = status?.let { EventDetailDto.MeDto(status = it, waiverSigned = false, paid = false) },
            meetup = EventDetailDto.MeetupDto(point = "Magallanes port", time = "5:30 AM"),
            waiver = EventDetailDto.WaiverDto(text = "Waiver", pdfUrl = "https://example.com/w.pdf"),
            pay = EventDetailDto.PayDto(qrUrl = "https://example.com/qr.png", gcash = "0917 000 0000"),
        )
}
