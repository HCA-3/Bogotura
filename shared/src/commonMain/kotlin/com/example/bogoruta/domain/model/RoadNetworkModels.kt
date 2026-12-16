package com.example.bogoruta.domain.model

/**
 * Jerarquía funcional de la malla vial de Bogotá D.C. (POT Decreto 555 de 2021).
 */
enum class RoadHierarchy(val label: String, val defaultSpeedKmh: Int) {
    ARTERIAL_PRINCIPAL("V-0 / V-1 Arterial Principal", 50),
    ARTERIAL_COMPLEMENTARIA("V-2 Arterial Complementaria", 50),
    INTERMEDIA("V-3 / V-4 Malla Intermedia", 40),
    LOCAL_CONECTOR("V-5 / Local Conector", 30),
}

/**
 * Vértice del grafo dirigido de transporte urbano en Bogotá D.C.
 */
data class RoadNode(
    val id: String,
    val name: String,
    val shortName: String,
    val locality: String,
    val zone: String,
    val location: GeoPoint,
    val isLandmark: Boolean = true,
    val nearestTransMilenio: String = "",
)

/**
 * Arco dirigido vial enriquecido con variables topológicas, de tráfico BPR,
 * estado de pavimento ICP, riesgo IPAT y fiscalización por Cámaras Salvavidas.
 */
data class RoadSegment(
    val id: String,
    val fromId: String,
    val toId: String,
    val corridorName: String,
    val hierarchy: RoadHierarchy,
    val lengthMeters: Double,
    val lanes: Int,
    val speedLimitKmh: Int,
    val baseCapacityVehHr: Int,
    val baseVolumeRatio: Double,
    val peakMultiplier: Double,
    val slopePercent: Double,
    val pciScore: Int,
    val crashRisk: Double,
    val crashCountNearby: Int,
    val cameraCount: Int,
    val cameraSpeedLimitKmh: Int,
    val hasCicloviaSunday: Boolean,
    val hasRoadWorkPmt: Boolean,
    val roadWorkCapacityFactor: Double = 1.0,
    val nightLightingScore: Double = 0.85,
    val tollCostCop: Int = 0,
    val maxWeightTons: Double = 30.0,
)
