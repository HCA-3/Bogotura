package com.example.bogoruta.domain.model

/**
 * Tipología de reportes ciudadanos en tiempo real (crowdsourcing verificado, Sección 6.2 Tesis).
 */
enum class IncidentType(
    val label: String,
    val shortLabel: String,
    val timeDelayMultiplier: Double,
    val safetyPenalty: Double,
    val pavementPenalty: Double,
    val detourBarrier: Double,
) {
    POTHOLE(
        label = "Hueco / Daño de Pavimento",
        shortLabel = "Hueco",
        timeDelayMultiplier = 1.18,
        safetyPenalty = 0.20,
        pavementPenalty = 0.55,
        detourBarrier = 3.5,
    ),
    ACCIDENT(
        label = "Siniestro / Choque en Vía",
        shortLabel = "Choque",
        timeDelayMultiplier = 1.65,
        safetyPenalty = 0.45,
        pavementPenalty = 0.10,
        detourBarrier = 8.0,
    ),
    FLOODING(
        label = "Encharcamiento / Inundación",
        shortLabel = "Inundación",
        timeDelayMultiplier = 1.55,
        safetyPenalty = 0.35,
        pavementPenalty = 0.35,
        detourBarrier = 10.0,
    ),
    ROAD_CLOSURE(
        label = "Cierre Vial Total / Manifestación",
        shortLabel = "Cierre",
        timeDelayMultiplier = 2.40,
        safetyPenalty = 0.50,
        pavementPenalty = 0.25,
        detourBarrier = 28.0,
    ),
}

data class CitizenIncident(
    val id: String,
    val nodeId: String,
    val nodeName: String,
    val type: IncidentType,
    val note: String = "",
)

/**
 * Lugar favorito de acceso en un toque (REQ-UX-02).
 */
data class SavedPlace(
    val id: String,
    val label: String,
    val nodeId: String,
)

/**
 * Vehículo de flota logística con capacidad 2D (peso kg + volumen m³),
 * tarifa horaria en COP y color distintivo para trazado en mapa.
 */
data class FleetVehicle(
    val id: String,
    val name: String,
    val plateLastDigit: Int,
    val capacityKg: Int,
    val capacityVolumeM3: Double = 10.0,
    val vehicleType: VehicleType = VehicleType.CARGO_TRUCK,
    val hasPicoYPlacaSolidario: Boolean = false,
    val hourlyOperatingCostCop: Int = 42_000,
    val routeColorArgb: Long = 0xFF0A1D37,
)

/**
 * Parada de entrega en Bogotá con demanda 2D (kg + m³) y ventana horaria [windowStartHour..windowEndHour].
 */
data class DeliveryStop(
    val id: String,
    val nodeId: String,
    val clientName: String,
    val demandKg: Int,
    val demandVolumeM3: Double = 1.5,
    val windowStartHour: Int = 7,
    val windowEndHour: Int = 18,
    val serviceMinutes: Int = 15,
)

/**
 * Programación horaria estimada para una entrega asignada a un vehículo.
 */
data class ScheduledStop(
    val stop: DeliveryStop,
    val arrivalTimeFormatted: String,
    val departureTimeFormatted: String,
    val withinTimeWindow: Boolean,
    val waitMinutes: Int,
)

/**
 * Trazado de ruta de un vehículo de flota listo para dibujarse en color propio sobre el mapa.
 */
data class FleetMapOverlayRoute(
    val vehicleId: String,
    val vehicleName: String,
    val colorArgb: Long,
    val nodes: List<RoadNode>,
)

/**
 * Asignación completa CVRPTW (capacidad kg + m³, ventanas horarias y costo operativo en COP).
 */
data class VehicleRouteAssignment(
    val vehicle: FleetVehicle,
    val depotNode: RoadNode,
    val assignedStops: List<DeliveryStop>,
    val scheduledStops: List<ScheduledStop>,
    val legs: List<RouteResult>,
    val totalLoadKg: Int,
    val capacityUtilizationPct: Int,
    val totalVolumeM3: Double,
    val volumeUtilizationPct: Int,
    val totalDistanceKm: Double,
    val totalDurationMin: Double,
    val totalCo2Kg: Double,
    val energyCostCop: Int,
    val timeOperatingCostCop: Int,
    val tollsCostCop: Int,
    val totalOperatingCostCop: Int,
    val twoOptDistanceSavedKm: Double = 0.0,
    val isPicoYPlacaBlocked: Boolean,
    val statusNote: String,
)

/**
 * Resultado consolidado del optimizador de flota CVRPTW + BSRE.
 */
data class FleetOptimizationResult(
    val depotNode: RoadNode,
    val assignments: List<VehicleRouteAssignment>,
    val unassignedStops: List<DeliveryStop>,
    val overlayRoutes: List<FleetMapOverlayRoute>,
    val totalDistanceKm: Double,
    val totalDurationMin: Double,
    val totalLoadAssignedKg: Int,
    val totalFleetCapacityKg: Int,
    val fleetUtilizationPct: Int,
    val totalVolumeAssignedM3: Double,
    val totalFleetVolumeM3: Double,
    val fleetVolumeUtilizationPct: Int,
    val totalFleetCostCop: Int,
    val totalTwoOptSavedKm: Double = 0.0,
)
