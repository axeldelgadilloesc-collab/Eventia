package com.example.eventia.domain.repository

import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue

interface VenueRepository {
    suspend fun getVenues(): List<Venue>

    suspend fun getVenueById(id: Int): Venue

    suspend fun getVenueEvents(venueId: Int): List<Event>
}
