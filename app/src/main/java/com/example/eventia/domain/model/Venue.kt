package com.example.eventia.domain.model

data class EventVenue(
    val id: Int,
    val name: String,
    val address: String?,
    val lat: Double?,
    val lng: Double?
)

data class Venue(
    val id: Int,
    val name: String,
    val address: String?,
    val description: String?,
    val openingHours: String?,
    val imageUrl: String?,
    val lat: Double?,
    val lng: Double?,
    val upcomingEventsCount: Int
)
