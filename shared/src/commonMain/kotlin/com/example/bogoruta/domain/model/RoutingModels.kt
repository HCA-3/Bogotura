package com.example.bogoruta.domain.model

enum class VehicleType(
    val label: String,
    val shortLabel: String,
    val exemptPicoYPlaca: Boolean,
    val baseEnergyPerKm: Double,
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
        co2KgPerUnit = 0.126,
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
    val dayOfMonth: Int,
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
        weights = BsreWeights(0.42, 0.13, 0.20, 0.10, 0.08, 0.07),
    ),
    SAFE_DRIVING(
        title = "Ruta Segura (Safe Routing)",
        shortTitle = "Segura",
        subtitle = "Minimiza exposición a puntos críticos IPAT/ANSV y prioriza corredores iluminados",
        weights = BsreWeights(0.18, 0.07, 0.55, 0.08, 0.07, 0.05),
    ),
    PAVEMENT_CARE(
        title = "Protección Mecánica",
        shortTitle = "Pavimento",
        subtitle = "Evita vías con bajo Índice de Condición de Pavimento (ICP) y obras PMT severas",
        weights = BsreWeights(0.22, 0.08, 0.12, 0.48, 0.05, 0.05),
    ),
    ZERO_FINES(
        title = "Cero Infracciones",
        shortTitle = "Sin Multas",
        subtitle = "Minimiza paso por Cámaras Salvavidas y aplica control estricto de velocidad/Pico y Placa",
        weights = BsreWeights(0.20, 0.08, 0.16, 0.06, 0.45, 0.05),
    ),
    ECO_ELECTRIC(
        title = "Eco / Vehículo Eléctrico",
        shortTitle = "Eco / EV",
        subtitle = "Minimiza consumo (L o kWh), CO₂ y pendientes pronunciadas hacia Cerros Orientales",
        weights = BsreWeights(0.18, 0.15, 0.10, 0.07, 0.05, 0.45),
    ),
    FASTEST_CONVENTIONAL(
        title = "Solo Tiempo (Referencia)",
        shortTitle = "Rápida",
        subtitle = "Modelo tradicional unidimensional centrado exclusivamente en minimizar tiempo",
        weights = BsreWeights(0.92, 0.08, 0.0, 0.0, 0.0, 0.0),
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
    val safetyScore: Int,
    val pavementScore: Int,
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
