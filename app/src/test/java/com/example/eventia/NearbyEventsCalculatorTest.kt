package com.example.eventia

import com.example.eventia.domain.location.NearbyEventsCalculator
import com.example.eventia.domain.location.UserLocation
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.EventVenue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyEventsCalculatorTest {

    @Test
    fun calculateDistanceMeters_samePoint_returnsZero() {
        val distance = NearbyEventsCalculator.calculateDistanceMeters(
            lat1 = -17.7833,
            lng1 = -63.1821,
            lat2 = -17.7833,
            lng2 = -63.1821
        )
        assertEquals(0.0, distance, 0.01)
    }

    @Test
    fun calculateDistanceMeters_knownPoints_returnsExpectedApproximateDistance() {
        // Dos puntos en Santa Cruz separados aproximadamente 1.11 km (0.01 grados de latitud)
        val distance = NearbyEventsCalculator.calculateDistanceMeters(
            lat1 = -17.7800,
            lng1 = -63.1800,
            lat2 = -17.7900,
            lng2 = -63.1800
        )
        assertTrue("Se esperaba ~1111 m, fue $distance", distance in 1100.0..1125.0)
    }

    @Test
    fun formatDistance_formatsMetersAndKilometersProperly() {
        assertEquals("0 m", NearbyEventsCalculator.formatDistance(0.0))
        assertEquals("450 m", NearbyEventsCalculator.formatDistance(450.2))
        assertEquals("999 m", NearbyEventsCalculator.formatDistance(999.4))
        assertEquals("1.0 km", NearbyEventsCalculator.formatDistance(1000.0))
        assertEquals("2.4 km", NearbyEventsCalculator.formatDistance(2380.0))
    }

    @Test
    fun hasValidCoordinates_filtersNullOutOfRangeZeroAndNaN() {
        assertTrue(NearbyEventsCalculator.hasValidCoordinates(-17.7833, -63.1821))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(null, -63.1821))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(-17.7833, null))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(0.0, 0.0))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(91.0, -63.1821))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(-17.7833, -181.0))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(Double.NaN, -63.1821))
        assertFalse(NearbyEventsCalculator.hasValidCoordinates(-17.7833, Double.POSITIVE_INFINITY))
    }

    @Test
    fun sortEventsByDistance_ordersClosestFirstAndIgnoresInvalidCoordinates() {
        val userLocation = UserLocation(latitude = -17.7800, longitude = -63.1800)
        val events = listOf(
            sampleEvent(id = 1, lat = -17.8200, lng = -63.1800), // ~4.45 km
            sampleEvent(id = 2, lat = null, lng = null),         // inválida -> ignorada
            sampleEvent(id = 3, lat = -17.7820, lng = -63.1800), // ~222 m (más cercano)
            sampleEvent(id = 4, lat = 0.0, lng = 0.0),           // inválida -> ignorada
            sampleEvent(id = 5, lat = -17.7900, lng = -63.1800)  // ~1.11 km (segundo)
        )

        val sorted = NearbyEventsCalculator.sortEventsByDistance(events, userLocation)

        assertEquals(listOf(3, 5, 1), sorted.map { it.event.id })
        assertTrue(sorted[0].distanceMeters < sorted[1].distanceMeters)
        assertTrue(sorted[1].distanceMeters < sorted[2].distanceMeters)
        assertTrue(sorted[0].formattedDistance.endsWith("m"))
        assertTrue(sorted[1].formattedDistance.endsWith("km"))
    }

    @Test
    fun sortEventsByDistance_emptyOrNoValidEvents_returnsEmptyList() {
        val userLocation = UserLocation(latitude = -17.7800, longitude = -63.1800)

        assertTrue(NearbyEventsCalculator.sortEventsByDistance(emptyList(), userLocation).isEmpty())

        val onlyInvalid = listOf(
            sampleEvent(id = 1, lat = null, lng = null),
            sampleEvent(id = 2, lat = 0.0, lng = 0.0),
            sampleEvent(id = 3, lat = 95.0, lng = -63.18)
        )
        assertTrue(NearbyEventsCalculator.sortEventsByDistance(onlyInvalid, userLocation).isEmpty())
    }

    private fun sampleEvent(id: Int, lat: Double?, lng: Double?): Event {
        return Event(
            id = id,
            title = "Evento $id",
            summary = null,
            description = null,
            startsAt = "2026-12-01T18:00:00-04:00",
            endsAt = null,
            category = Category(id = 1, name = "Cultura"),
            imageUrl = null,
            venue = EventVenue(
                id = id,
                name = "Lugar $id",
                address = null,
                lat = lat,
                lng = lng
            ),
            capacity = 50,
            availableSpots = 20
        )
    }
}
