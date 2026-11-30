package com.example.eventia.data.remote.mapper

import com.example.eventia.data.remote.dto.CategoryDto
import com.example.eventia.data.remote.dto.EventDto
import com.example.eventia.data.remote.dto.EventVenueDto
import com.example.eventia.data.remote.dto.UserDto
import com.example.eventia.data.remote.dto.VenueDto
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.EventVenue
import com.example.eventia.domain.model.User
import com.example.eventia.domain.model.Venue

fun CategoryDto.toDomain(): Category = Category(
    id = id,
    name = name
)

fun EventVenueDto.toDomain(): EventVenue = EventVenue(
    id = id,
    name = name,
    address = address,
    lat = lat,
    lng = lng
)

fun VenueDto.toDomain(): Venue = Venue(
    id = id,
    name = name,
    address = address,
    description = description,
    openingHours = openingHours,
    imageUrl = imageUrl,
    lat = lat,
    lng = lng,
    upcomingEventsCount = upcomingEventsCount
)

fun EventDto.toDomain(): Event = Event(
    id = id,
    title = title,
    summary = summary,
    description = description,
    startsAt = startsAt,
    endsAt = endsAt,
    category = category.toDomain(),
    imageUrl = imageUrl,
    venue = venue.toDomain(),
    capacity = capacity,
    availableSpots = availableSpots,
    isAttending = isAttending
)

fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    email = email
)
