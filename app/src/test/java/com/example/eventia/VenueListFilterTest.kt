package com.example.eventia

import com.example.eventia.domain.model.Venue
import com.example.eventia.ui.screens.venues.VenueListViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VenueListFilterTest {

    private val sampleVenues = listOf(
        sampleVenue(id = 1, name = "Centro Cultural Santa Cruz"),
        sampleVenue(id = 2, name = "Teatro René Moreno"),
        sampleVenue(id = 3, name = "Museo de Arte Contemporáneo")
    )

    @Test
    fun filterVenuesByName_emptyOrBlankQuery_returnsAllVenues() {
        assertEquals(sampleVenues, VenueListViewModel.filterVenuesByName(sampleVenues, ""))
        assertEquals(sampleVenues, VenueListViewModel.filterVenuesByName(sampleVenues, "   "))
    }

    @Test
    fun filterVenuesByName_ignoresCaseAndMatchesPartialName() {
        val result = VenueListViewModel.filterVenuesByName(sampleVenues, "teatro")
        assertEquals(listOf(2), result.map { it.id })

        val resultUpper = VenueListViewModel.filterVenuesByName(sampleVenues, "SANTA CRUZ")
        assertEquals(listOf(1), resultUpper.map { it.id })
    }

    @Test
    fun filterVenuesByName_noMatches_returnsEmptyList() {
        val result = VenueListViewModel.filterVenuesByName(sampleVenues, "estadio")
        assertTrue(result.isEmpty())
    }

    private fun sampleVenue(id: Int, name: String): Venue {
        return Venue(
            id = id,
            name = name,
            address = "Dirección $id",
            description = null,
            openingHours = null,
            imageUrl = null,
            lat = -17.78,
            lng = -63.18,
            upcomingEventsCount = 2
        )
    }
}
