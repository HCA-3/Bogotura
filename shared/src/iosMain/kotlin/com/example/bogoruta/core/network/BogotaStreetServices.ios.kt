package com.example.bogoruta.core.network

import com.example.bogoruta.domain.model.GeoPoint

actual object BogotaStreetServices {
    actual suspend fun fetchStreetGeometry(waypoints: List<GeoPoint>): List<GeoPoint>? = null
    actual suspend fun searchBogotaAddresses(query: String): List<GeocodedPlace> = emptyList()
}
