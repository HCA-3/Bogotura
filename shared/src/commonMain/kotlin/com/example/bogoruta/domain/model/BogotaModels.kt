package com.example.bogoruta.domain.model

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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
    val impactLevel: String, // "Alto", "Crítico", "Moderado"
    val capacityReductionFactor: Double, // Ej. 0.45 = 45% menos capacidad vial
    val description: String,
    val location: GeoPoint,
)

enum class RoadHierarchy(val label: String, val defaultSpeedKmh: Int) {
    ARTERIAL_PRINCIPAL("V-0 / V-1 Arterial Principal", 50),
    ARTERIAL_COMPLEMENTARIA("V-2 Arterial Complementaria", 50),
    INTERMEDIA("V-3 / V-4 Malla Intermedia", 40),
    LOCAL_CONECTOR("V-5 / Local Conector", 30),
}

data class RoadNode(
    val id: String,
    val name: String,
    val shortName: String,
    val locality: String,
    val zone: String, // Norte, Centro, Occidente, Sur, Noroccidente, Suroccidente
    val location: GeoPoint,
    val isLandmark: Boolean = true,
    val nearestTransMilenio: String = "",
)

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
    val baseVolumeRatio: Double, // V/C base en hora valle
    val peakMultiplier: Double,  // Incremento de saturación en hora pico
    val slopePercent: Double,    // Pendiente longitudinal (%) positiva = subida, negativa = bajada
    val pciScore: Int,           // Índice de Condición de Pavimento ICP/PCI [0..100]
    val crashRisk: Double,       // S_riesgo [0.0..1.0] calculado con IPAT SDM real
    val crashCountNearby: Int,   // Siniestros IPAT reales en el buffer del corredor
    val cameraCount: Int,        // Cámaras Salvavidas SDM reales sobre el tramo
    val cameraSpeedLimitKmh: Int,
    val hasCicloviaSunday: Boolean,
    val hasRoadWorkPmt: Boolean,
    val roadWorkCapacityFactor: Double = 1.0, // <1.0 si hay obra Metro/IDU
    val nightLightingScore: Double = 0.85,    // [0..1] iluminación nocturna
    val tollCostCop: Int = 0,
    val maxWeightTons: Double = 30.0,
)

enum class VehicleType(
    val label: String,
    val shortLabel: String,
    val exemptPicoYPlaca: Boolean,
    val baseEnergyPerKm: Double, // L/km o kWh/km
    val energyUnit: String,
    val co2KgPerUnit: Double,
    val weightTons: Double,
    val isElectric: Boolean = false,
) {
    GASOLINE_CAR(
        label = "Automóvil Gasolina",
        shortLabel = "Gasolina",
        exemptPicoYPlaca = false,
        baseEnergyPerKm = 0.088,
        energyUnit = "L",
        co2KgPerUnit = 2.31,
        weightTons = 1.4,
    ),
    DIESEL_CAR(
        label = "Camioneta Diésel",
        shortLabel = "Diésel",
        exemptPicoYPlaca = false,
        baseEnergyPerKm = 0.075,
        energyUnit = "L",
        co2KgPerUnit = 2.68,
        weightTons = 2.1,
    ),
    HYBRID_CAR(
        label = "Vehículo Híbrido",
        shortLabel = "Híbrido",
        exemptPicoYPlaca = true,
        baseEnergyPerKm = 0.048,
        energyUnit = "L",
        co2KgPerUnit = 2.31,
        weightTons = 1.55,
    ),
    ELECTRIC_CAR(
        label = "Vehículo Eléctrico",
        shortLabel = "Eléctrico",
        exemptPicoYPlaca = true,
        baseEnergyPerKm = 0.165,
        energyUnit = "kWh",
        co2KgPerUnit = 0.126, // Matriz eléctrica Colombia (predominantemente hidroeléctrica)
        weightTons = 1.75,
        isElectric = true,
    ),
    MOTORCYCLE(
        label = "Motocicleta",
        shortLabel = "Moto",
        exemptPicoYPlaca = true,
        baseEnergyPerKm = 0.032,
        energyUnit = "L",
        co2KgPerUnit = 2.31,
        weightTons = 0.2,
    ),
    CARGO_TRUCK(
        label = "Carga Urbana / Camión",
        shortLabel = "Carga",
        exemptPicoYPlaca = false,
        baseEnergyPerKm = 0.24,
        energyUnit = "L",
        co2KgPerUnit = 2.68,
        weightTons = 8.5,
    ),
}

data class VehicleProfile(
    val plateLastDigit: Int = 4,
    val vehicleType: VehicleType = VehicleType.GASOLINE_CAR,
    val hasPicoYPlacaSolidario: Boolean = false,
    val avoidTolls: Boolean = false,
)

enum class TimeScenario(
    val label: String,
    val shortLabel: String,
    val hour24: Int,
    val dayOfMonth: Int, // Par o impar para simular Pico y Placa Bogotá
    val isWeekday: Boolean,
    val isSundayOrHoliday: Boolean,
    val isNight: Boolean,
    val trafficFactor: Double,
    val description: String,
) {
    PEAK_MORNING(
        label = "Hora Pico Mañana (07:30 · Día Par)",
        shortLabel = "Pico AM",
        hour24 = 7,
        dayOfMonth = 16,
        isWeekday = true,
        isSundayOrHoliday = false,
        isNight = false,
        trafficFactor = 1.38,
        description = "Alta saturación hacia el centro y norte. Pico y Placa activo (placas 1-5 restringidas).",
    ),
    OFF_PEAK_MIDDAY(
        label = "Hora Valle (11:30 · Día Impar)",
        shortLabel = "Valle",
        hour24 = 11,
        dayOfMonth = 17,
        isWeekday = true,
        isSundayOrHoliday = false,
        isNight = false,
        trafficFactor = 0.85,
        description = "Flujo moderado en arterias principales. Pico y Placa activo (placas 6-0 restringidas).",
    ),
    PEAK_EVENING(
        label = "Hora Pico Tarde (18:00 · Día Par)",
        shortLabel = "Pico PM",
        hour24 = 18,
        dayOfMonth = 16,
        isWeekday = true,
        isSundayOrHoliday = false,
        isNight = false,
        trafficFactor = 1.48,
        description = "Máxima congestión de retorno en Autonorte, Boyacá, NQS y Cali. Pico y Placa activo.",
    ),
    NIGHT_SAFE(
        label = "Nocturno (22:00 · Sin Pico y Placa)",
        shortLabel = "Noche",
        hour24 = 22,
        dayOfMonth = 16,
        isWeekday = true,
        isSundayOrHoliday = false,
        isNight = true,
        trafficFactor = 0.55,
        description = "Tráfico fluido, sin Pico y Placa. Mayor peso a corredores iluminados y seguros.",
    ),
    SUNDAY_CICLOVIA(
        label = "Domingo Ciclovía (10:00 · 127 km)",
        shortLabel = "Ciclovía",
        hour24 = 10,
        dayOfMonth = 20,
        isWeekday = false,
        isSundayOrHoliday = true,
        isNight = false,
        trafficFactor = 0.78,
        description = "Cierres temporales por Ciclovía Recreativa (Cra 7, Boyacá, Calle 26, Calle 116) 7:00-14:00.",
    ),
}

/**
 * Pesos normalizados de la función de costo multicriterio BSRE:
 * C(e, t, v) = w_t*T + w_d*D + w_seg*S_riesgo + w_pav*P_deterioro + w_cam*C_camara + w_eco*E_consumo + R_pyp
 */
data class BsreWeights(
    val wTime: Double,
    val wDistance: Double,
    val wSafety: Double,
    val wPavement: Double,
    val wCameras: Double,
    val wEco: Double,
) {
    fun normalized(): BsreWeights {
        val sum = (wTime + wDistance + wSafety + wPavement + wCameras + wEco).coerceAtLeast(0.01)
        return BsreWeights(
            wTime = wTime / sum,
            wDistance = wDistance / sum,
            wSafety = wSafety / sum,
            wPavement = wPavement / sum,
            wCameras = wCameras / sum,
            wEco = wEco / sum,
        )
    }
}

enum class RoutingProfile(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val weights: BsreWeights,
) {
    BALANCED(
        title = "BSRE Equilibrada",
        shortTitle = "Equilibrada",
        subtitle = "Balance óptimo entre tiempo BPR, seguridad vial y estado del pavimento",
        weights = BsreWeights(
            wTime = 0.42,
            wDistance = 0.13,
            wSafety = 0.20,
            wPavement = 0.10,
            wCameras = 0.08,
            wEco = 0.07,
        ),
    ),
    SAFE_DRIVING(
        title = "Ruta Segura (Safe Routing)",
        shortTitle = "Segura",
        subtitle = "Minimiza exposición a puntos críticos IPAT/ANSV y prioriza corredores iluminados",
        weights = BsreWeights(
            wTime = 0.18,
            wDistance = 0.07,
            wSafety = 0.55,
            wPavement = 0.08,
            wCameras = 0.07,
            wEco = 0.05,
        ),
    ),
    PAVEMENT_CARE(
        title = "Protección Mecánica",
        shortTitle = "Pavimento",
        subtitle = "Evita vías con bajo Índice de Condición de Pavimento (ICP) y obras PMT severas",
        weights = BsreWeights(
            wTime = 0.22,
            wDistance = 0.08,
            wSafety = 0.12,
            wPavement = 0.48,
            wCameras = 0.05,
            wEco = 0.05,
        ),
    ),
    ZERO_FINES(
        title = "Cero Infracciones",
        shortTitle = "Sin Multas",
        subtitle = "Minimiza paso por Cámaras Salvavidas y aplica control estricto de velocidad/Pico y Placa",
        weights = BsreWeights(
            wTime = 0.20,
            wDistance = 0.08,
            wSafety = 0.16,
            wPavement = 0.06,
            wCameras = 0.45,
            wEco = 0.05,
        ),
    ),
    ECO_ELECTRIC(
        title = "Eco / Vehículo Eléctrico",
        shortTitle = "Eco / EV",
        subtitle = "Minimiza consumo (L o kWh), CO₂ y pendientes pronunciadas hacia Cerros Orientales",
        weights = BsreWeights(
            wTime = 0.18,
            wDistance = 0.15,
            wSafety = 0.10,
            wPavement = 0.07,
            wCameras = 0.05,
            wEco = 0.45,
        ),
    ),
    FASTEST_CONVENTIONAL(
        title = "Solo Tiempo (Referencia)",
        shortTitle = "Rápida",
        subtitle = "Modelo tradicional unidimensional centrado exclusivamente en minimizar tiempo",
        weights = BsreWeights(
            wTime = 0.92,
            wDistance = 0.08,
            wSafety = 0.0,
            wPavement = 0.0,
            wCameras = 0.0,
            wEco = 0.0,
        ),
    ),
}

data class PicoYPlacaStatus(
    val isRestricted: Boolean,
    val title: String,
    val detail: String,
    val restrictedDigits: List<Int>,
    val nextFreeWindow: String,
    val parkAndRideRecommended: Boolean,
)

data class RouteStep(
    val segmentId: String,
    val fromNode: RoadNode,
    val toNode: RoadNode,
    val corridorName: String,
    val instruction: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val effectiveSpeedKmh: Double,
    val bprCongestionRatio: Double,
    val crashRisk: Double,
    val pciScore: Int,
    val cameraCount: Int,
    val speedLimitKmh: Int,
    val hasRoadWorkPmt: Boolean,
    val hasCicloviaDetour: Boolean,
    val energyConsumed: Double,
    val energyUnit: String,
    val generalizedCost: Double,
)

data class RouteResult(
    val profile: RoutingProfile,
    val nodes: List<RoadNode>,
    val steps: List<RouteStep>,
    val totalDistanceKm: Double,
    val totalDurationMin: Double,
    val freeFlowDurationMin: Double,
    val trafficDelayMin: Double,
    val safetyScore: Int,          // 0..100 (mayor = más segura)
    val pavementScore: Int,        // 0..100 (ICP promedio ponderado)
    val totalCameras: Int,
    val roadWorkSegmentsCount: Int,
    val cicloviaDetoursAvoided: Int,
    val totalEnergy: Double,
    val energyUnit: String,
    val co2Kg: Double,
    val totalGeneralizedCost: Double,
    val picoYPlacaStatus: PicoYPlacaStatus,
    val nearestParkAndRideStation: TransitStation?,
    val warnings: List<String>,
)

data class CorridorBenchmarkItem(
    val corridorName: String,
    val originId: String,
    val destinationId: String,
    val conventionalFastest: RouteResult,
    val bsreSafe: RouteResult,
    val bsreBalanced: RouteResult,
)
