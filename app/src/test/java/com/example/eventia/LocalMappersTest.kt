package com.example.eventia

import com.example.eventia.data.local.mapper.toCachedEntity
import com.example.eventia.data.local.mapper.toDomain
import com.example.eventia.data.local.mapper.toFavoriteEntity
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.EventVenue
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMappersTest {

    @Test
    fun favoriteEntityRoundTrip_preservesAllEventFields() {
        val original = Event(
            id = 42,
            title = "Concierto Sinfónico",
            summary = "Música clásica en vivo",
            description = "Orquesta municipal presentando repertorio clásico.",
            startsAt = "2026-12-10T20:00:00-04:00",
            endsAt = "2026-12-10T22:00:00-04:00",
            category = Category(id = 3, name = "Música"),
            imageUrl = "https://eventia.jmacboy.dev/images/42.jpg",
            venue = EventVenue(
                id = 7,
                name = "Teatro Achá",
                address = "Calle España 123",
                lat = -17.3935,
                lng = -66.1571
            ),
            capacity = 300,
            availableSpots = 45,
            isAttending = true
        )

        val mapped = original.toFavoriteEntity(savedAt = 123456L).toDomain()
        assertEquals(original, mapped)
    }

    @Test
    fun cachedEntityRoundTrip_preservesNullableFields() {
        val original = Event(
            id = 8,
            title = "Torneo Barrial",
            summary = null,
            description = null,
            startsAt = "2026-12-15T09:00:00-04:00",
            endsAt = null,
            category = Category(id = 4, name = "Deportes"),
            imageUrl = null,
            venue = EventVenue(
                id = 8,
                name = "Cancha Las Cuadras",
                address = null,
                lat = null,
                lng = null
            ),
            capacity = 80,
            availableSpots = 12,
            isAttending = null
        )

        val mapped = original.toCachedEntity(cachedAt = 999L).toDomain()
        assertEquals(original, mapped)
    }

    @Test
    fun cachedCategoryRoundTrip_preservesIdAndName() {
        val original = Category(id = 5, name = "Tecnología")
        assertEquals(original, original.toCachedEntity().toDomain())
    }
}
