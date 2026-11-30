package com.example.eventia

import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.EventVenue
import com.example.eventia.ui.screens.map.MapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapViewModelTest {

    @Test
    fun hasValidCoordinates_validatesRangesAndNulls() {
        assertTrue(MapViewModel.hasValidCoordinates(-17.3935, -66.1571))
        assertFalse(MapViewModel.hasValidCoordinates(null, -66.1571))
        assertFalse(MapViewModel.hasValidCoordinates(-17.3935, null))
        assertFalse(MapViewModel.hasValidCoordinates(95.0, -66.1571))
        assertFalse(MapViewModel.hasValidCoordinates(-17.3935, 190.0))
        assertFalse(MapViewModel.hasValidCoordinates(Double.NaN, -66.1571))
        assertFalse(MapViewModel.hasValidCoordinates(0.0, 0.0))
    }

    @Test
    fun filterMapEvents_ignoresInvalidCoordinatesAndFiltersByCategory() {
        val events = listOf(
            sampleEvent(id = 1, categoryId = 1, lat = -17.39, lng = -66.15),
            sampleEvent(id = 2, categoryId = 1, lat = null, lng = null),
            sampleEvent(id = 3, categoryId = 2, lat = -17.40, lng = -66.16)
        )

        val allValid = MapViewModel.filterMapEvents(events, categoryId = null)
        assertEquals(listOf(1, 3), allValid.map { it.id })

        val onlyCategory1 = MapViewModel.filterMapEvents(events, categoryId = 1)
        assertEquals(listOf(1), onlyCategory1.map { it.id })
    }

    private fun sampleEvent(id: Int, categoryId: Int, lat: Double?, lng: Double?): Event {
        return Event(
            id = id,
            title = "Evento $id",
            summary = null,
            description = null,
            startsAt = "2026-12-01T18:00:00-04:00",
            endsAt = null,
            category = Category(id = categoryId, name = "Cat $categoryId"),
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
