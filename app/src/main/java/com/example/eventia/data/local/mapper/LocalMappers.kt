package com.example.eventia.data.local.mapper

import com.example.eventia.data.local.entity.CachedCategoryEntity
import com.example.eventia.data.local.entity.CachedEventEntity
import com.example.eventia.data.local.entity.FavoriteEventEntity
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.EventVenue

fun Event.toFavoriteEntity(savedAt: Long = System.currentTimeMillis()): FavoriteEventEntity {
    return FavoriteEventEntity(
        id = id,
        title = title,
        summary = summary,
        description = description,
        startsAt = startsAt,
        endsAt = endsAt,
        categoryId = category.id,
        categoryName = category.name,
        imageUrl = imageUrl,
        venueId = venue.id,
        venueName = venue.name,
        venueAddress = venue.address,
        venueLat = venue.lat,
        venueLng = venue.lng,
        capacity = capacity,
        availableSpots = availableSpots,
        isAttending = isAttending,
        savedAt = savedAt
    )
}

fun FavoriteEventEntity.toDomain(): Event {
    return Event(
        id = id,
        title = title,
        summary = summary,
        description = description,
        startsAt = startsAt,
        endsAt = endsAt,
        category = Category(id = categoryId, name = categoryName),
        imageUrl = imageUrl,
        venue = EventVenue(
            id = venueId,
            name = venueName,
            address = venueAddress,
            lat = venueLat,
            lng = venueLng
        ),
        capacity = capacity,
        availableSpots = availableSpots,
        isAttending = isAttending
    )
}

fun Event.toCachedEntity(cachedAt: Long = System.currentTimeMillis()): CachedEventEntity {
    return CachedEventEntity(
        id = id,
        title = title,
        summary = summary,
        description = description,
        startsAt = startsAt,
        endsAt = endsAt,
        categoryId = category.id,
        categoryName = category.name,
        imageUrl = imageUrl,
        venueId = venue.id,
        venueName = venue.name,
        venueAddress = venue.address,
        venueLat = venue.lat,
        venueLng = venue.lng,
        capacity = capacity,
        availableSpots = availableSpots,
        isAttending = isAttending,
        cachedAt = cachedAt
    )
}

fun CachedEventEntity.toDomain(): Event {
    return Event(
        id = id,
        title = title,
        summary = summary,
        description = description,
        startsAt = startsAt,
        endsAt = endsAt,
        category = Category(id = categoryId, name = categoryName),
        imageUrl = imageUrl,
        venue = EventVenue(
            id = venueId,
            name = venueName,
            address = venueAddress,
            lat = venueLat,
            lng = venueLng
        ),
        capacity = capacity,
        availableSpots = availableSpots,
        isAttending = isAttending
    )
}

fun Category.toCachedEntity(): CachedCategoryEntity {
    return CachedCategoryEntity(id = id, name = name)
}

fun CachedCategoryEntity.toDomain(): Category {
    return Category(id = id, name = name)
}
