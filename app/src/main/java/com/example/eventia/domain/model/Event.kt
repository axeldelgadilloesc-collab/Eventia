package com.example.eventia.domain.model

data class Event(
    val id: Int,
    val title: String,
    val summary: String?,
    val description: String?,
    val startsAt: String,
    val endsAt: String?,
    val category: Category,
    val imageUrl: String?,
    val venue: EventVenue,
    val capacity: Int,
    val availableSpots: Int,
    val isAttending: Boolean? = null
)
