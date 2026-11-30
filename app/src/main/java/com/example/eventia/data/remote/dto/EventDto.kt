package com.example.eventia.data.remote.dto

import com.google.gson.annotations.SerializedName

data class EventDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("summary") val summary: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("startsAt") val startsAt: String,
    @SerializedName("endsAt") val endsAt: String?,
    @SerializedName("category") val category: CategoryDto,
    @SerializedName("imageUrl") val imageUrl: String?,
    @SerializedName("venue") val venue: EventVenueDto,
    @SerializedName("capacity") val capacity: Int,
    @SerializedName("availableSpots") val availableSpots: Int,
    @SerializedName("isAttending") val isAttending: Boolean? = null
)
