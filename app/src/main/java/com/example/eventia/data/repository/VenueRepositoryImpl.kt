package com.example.eventia.data.repository

import com.example.eventia.data.remote.EventiaApiService
import com.example.eventia.data.remote.mapper.toDomain
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue
import com.example.eventia.domain.repository.VenueRepository
import javax.inject.Inject

class VenueRepositoryImpl @Inject constructor(
    private val apiService: EventiaApiService
) : VenueRepository {

    override suspend fun getVenues(): List<Venue> {
        return apiService.getVenues().map { it.toDomain() }
    }

    override suspend fun getVenueById(id: Int): Venue {
        return apiService.getVenueById(id).toDomain()
    }

    override suspend fun getVenueEvents(venueId: Int): List<Event> {
        return apiService.getVenueEvents(venueId).map { it.toDomain() }
    }
}
