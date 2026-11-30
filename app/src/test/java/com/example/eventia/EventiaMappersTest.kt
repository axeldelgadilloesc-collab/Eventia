package com.example.eventia

import com.example.eventia.data.remote.dto.CategoryDto
import com.example.eventia.data.remote.dto.EventDto
import com.example.eventia.data.remote.dto.EventVenueDto
import com.example.eventia.data.remote.dto.VenueDto
import com.example.eventia.data.remote.mapper.toDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventiaMappersTest {

    @Test
    fun eventDtoToDomain_mapsFieldsIncludingNulls() {
        val dto = EventDto(
            id = 21,
            title = "Meetup Android",
            summary = "Charlas de Kotlin",
            description = null,
            startsAt = "2026-11-30T18:30:00-04:00",
            endsAt = null,
            category = CategoryDto(id = 7, name = "Tecnología"),
            imageUrl = null,
            venue = EventVenueDto(
                id = 5,
                name = "Centro de Convenciones",
                address = "Av. Petrolera km 2",
                lat = -17.406,
                lng = -66.165
            ),
            capacity = 80,
            availableSpots = 79,
            isAttending = null
        )

        val domain = dto.toDomain()

        assertEquals(21, domain.id)
        assertEquals("Meetup Android", domain.title)
        assertEquals("Tecnología", domain.category.name)
        assertEquals("Centro de Convenciones", domain.venue.name)
        assertNull(domain.imageUrl)
        assertNull(domain.description)
        assertEquals(79, domain.availableSpots)
    }

    @Test
    fun venueDtoToDomain_mapsOptionalFieldsSafely() {
        val dto = VenueDto(
            id = 8,
            name = "Cancha Barrial",
            address = "Zona Las Cuadras",
            description = "Cancha comunitaria",
            openingHours = null,
            imageUrl = null,
            lat = null,
            lng = null,
            upcomingEventsCount = 1
        )

        val domain = dto.toDomain()

        assertEquals(8, domain.id)
        assertEquals("Cancha Barrial", domain.name)
        assertEquals(1, domain.upcomingEventsCount)
        assertNull(domain.openingHours)
        assertNull(domain.lat)
    }
}
