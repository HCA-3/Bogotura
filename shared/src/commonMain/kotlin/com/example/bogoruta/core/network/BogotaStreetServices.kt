package com.example.bogoruta.core.network

import com.example.bogoruta.domain.model.GeoPoint

/**
 * Resultado de geocodificación real de una dirección o lugar dentro de Bogotá D.C.
 */
data class GeocodedPlace(
    val displayName: String,
    val shortName: String,
    val location: GeoPoint,
)

/**
 * Servicios geoespaciales HTTPS con respaldo silencioso offline:
 * 1. Geometría real calle por calle (OSRM público HTTPS) respetando los waypoints BSRE.
 * 2. Búsqueda de direcciones reales en Bogotá D.C. (Nominatim OpenStreetMap HTTPS).
 */
expect object BogotaStreetServices {
    /**
     * Obtiene la polilínea detallada siguiendo las calles reales entre los waypoints BSRE.
     * Si no hay internet o falla la red, devuelve null para usar la polilínea arterial offline.
     */
    suspend fun fetchStreetGeometry(waypoints: List<GeoPoint>): List<GeoPoint>?

    /**
     * Geocodifica una dirección o punto de interés en Bogotá D.C. dentro de la geovalla WGS84.
     */
    suspend fun searchBogotaAddresses(query: String): List<GeocodedPlace>
}
