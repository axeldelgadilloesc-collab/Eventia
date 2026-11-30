package com.example.eventia.data.remote.dto

import com.google.gson.annotations.SerializedName

data class EventVenueDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("address") val address: String?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?
)

data class VenueDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("address") val address: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("openingHours") val openingHours: String?,
    @SerializedName("imageUrl") val imageUrl: String?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?,
    @SerializedName("upcomingEventsCount") val upcomingEventsCount: Int
)
