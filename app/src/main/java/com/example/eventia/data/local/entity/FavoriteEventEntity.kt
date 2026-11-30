package com.example.eventia.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "favorite_events")
data class FavoriteEventEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val summary: String?,
    val description: String?,
    val startsAt: String,
    val endsAt: String?,
    val categoryId: Int,
    val categoryName: String,
    val imageUrl: String?,
    val venueId: Int,
    val venueName: String,
    val venueAddress: String?,
    val venueLat: Double?,
    val venueLng: Double?,
    val capacity: Int,
    val availableSpots: Int,
    val isAttending: Boolean?,
    val savedAt: Long
)
