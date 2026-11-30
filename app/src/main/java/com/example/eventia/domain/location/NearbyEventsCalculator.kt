package com.example.eventia.domain.location

import com.example.eventia.domain.model.Event
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class UserLocation(
    val latitude: Double,
    val longitude: Double
)

data class NearbyEvent(
    val event: Event,
    val distanceMeters: Double
) {
    val formattedDistance: String
        get() = NearbyEventsCalculator.formatDistance(distanceMeters)
}

object NearbyEventsCalculator {

    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun hasValidCoordinates(lat: Double?, lng: Double?): Boolean {
        if (lat == null || lng == null) return false
        if (!lat.isFinite() || !lng.isFinite()) return false
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return false
        if (lat == 0.0 && lng == 0.0) return false
        return true
    }

    /**
     * Calcula la distancia en metros entre dos coordenadas geográficas usando la fórmula de Haversine.
     */
    fun calculateDistanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun formatDistance(distanceMeters: Double): String {
        val safeMeters = distanceMeters.coerceAtLeast(0.0)
        return if (safeMeters < 999.5) {
            "${safeMeters.roundToInt()} m"
        } else {
            val km = safeMeters / 1000.0
            String.format(Locale.US, "%.1f km", km)
        }
    }

    fun sortEventsByDistance(
        events: List<Event>,
        userLocation: UserLocation
    ): List<NearbyEvent> {
        if (!hasValidCoordinates(userLocation.latitude, userLocation.longitude)) {
            return emptyList()
        }

        return events
            .mapNotNull { event ->
                val lat = event.venue.lat
                val lng = event.venue.lng
                if (!hasValidCoordinates(lat, lng)) {
                    null
                } else {
                    val distance = calculateDistanceMeters(
                        lat1 = userLocation.latitude,
                        lng1 = userLocation.longitude,
                        lat2 = lat!!,
                        lng2 = lng!!
                    )
                    NearbyEvent(event = event, distanceMeters = distance)
                }
            }
            .sortedWith(compareBy<NearbyEvent> { it.distanceMeters }.thenBy { it.event.id })
    }
}
