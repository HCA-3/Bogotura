package com.example.bogoruta.domain.model

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Coordenada geográfica WGS84 (EPSG:4326) con cálculo geodésico Haversine.
 */
data class GeoPoint(
    val lat: Double,
    val lon: Double,
) {
    fun distanceMetersTo(other: GeoPoint): Double {
        val r = 6371000.0
        val dLat = (other.lat - lat) * PI / 180.0
        val dLon = (other.lon - lon) * PI / 180.0
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat * PI / 180.0) * cos(other.lat * PI / 180.0) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}

/**
 * Cámara Salvavidas oficial de la Secretaría Distrital de Movilidad (SDM / SIMUR).
 */
data class SpeedCamera(
    val id: String,
    val address: String,
    val corridor: String,
    val localityCode: String,
    val speedLimitKmh: Int,
    val cameraType: String,
    val infractions: String,
    val status: String,
    val location: GeoPoint,
)

/**
 * Estación troncal o portal del sistema TransMilenio (GIS oficial TransMilenio S.A.).
 */
data class TransitStation(
    val code: String,
    val name: String,
    val address: String,
    val trunkLine: String,
    val wagons: Int,
    val hasBikeParking: Boolean,
    val bikeCapacity: Int,
    val location: GeoPoint,
)

/**
 * Punto de aforo vehicular del Centro de Gestión de Tránsito (CGT / SDM).
 */
data class TrafficSensor(
    val siteId: Int,
    val name: String,
    val address: String,
    val locality: String,
    val location: GeoPoint,
)

/**
 * Clúster espacial crítico de siniestralidad vial calculado sobre los 199.143 registros IPAT (SDM).
 */
data class CrashHotspot(
    val id: String,
    val name: String,
    val locality: String,
    val totalCrashes: Int,
    val injuredCrashes: Int,
    val fatalCrashes: Int,
    val riskScore: Double, // Normalizado [0.0, 1.0]
    val location: GeoPoint,
)

/**
 * Estadísticas consolidadas de siniestralidad IPAT por localidad en Bogotá D.C.
 */
data class LocalityCrashStat(
    val locality: String,
    val totalCrashes: Int,
    val injuredCrashes: Int,
    val fatalCrashes: Int,
)

/**
 * Tramo de la Ciclovía Recreativa (IDRD / IDU) activa domingos y festivos 7:00 - 14:00.
 */
data class CicloviaCorridor(
    val id: String,
    val name: String,
    val direction: String,
    val schedule: String,
    val status: String,
    val polyline: List<GeoPoint>,
)

/**
 * Frente de obra o Plan de Manejo de Tránsito (PMT) activo en Bogotá (Metro L1 / IDU).
 */
data class RoadWorkPmt(
    val id: String,
    val name: String,
    val corridor: String,
    val entity: String,
    val impactLevel: String,
    val capacityReductionFactor: Double,
    val description: String,
    val location: GeoPoint,
)
