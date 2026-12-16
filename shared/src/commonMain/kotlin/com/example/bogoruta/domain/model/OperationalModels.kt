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
 * Vehículo perteneciente a una flota logística con capacidad de almacenamiento en kilogramos (CVRP).
 */
data class FleetVehicle(
    val id: String,
    val name: String,
    val plateLastDigit: Int,
    val capacityKg: Int,
    val vehicleType: VehicleType = VehicleType.CARGO_TRUCK,
    val hasPicoYPlacaSolidario: Boolean = false,
)

/**
 * Parada de entrega o recolección en Bogotá con demanda de carga en kilogramos.
 */
data class DeliveryStop(
    val id: String,
    val nodeId: String,
    val clientName: String,
    val demandKg: Int,
)

/**
 * Asignación de entregas y rutas BSRE calculadas para un vehículo específico de la flota.
 */
data class VehicleRouteAssignment(
    val vehicle: FleetVehicle,
    val depotNode: RoadNode,
    val assignedStops: List<DeliveryStop>,
    val legs: List<RouteResult>,
    val totalLoadKg: Int,
    val capacityUtilizationPct: Int,
    val totalDistanceKm: Double,
    val totalDurationMin: Double,
    val totalCo2Kg: Double,
    val isPicoYPlacaBlocked: Boolean,
    val statusNote: String,
)

/**
 * Resultado consolidado del optimizador de flota multi-vehículo con capacidad (CVRP + BSRE).
 */
data class FleetOptimizationResult(
    val depotNode: RoadNode,
    val assignments: List<VehicleRouteAssignment>,
    val unassignedStops: List<DeliveryStop>,
    val totalDistanceKm: Double,
    val totalDurationMin: Double,
    val totalLoadAssignedKg: Int,
    val totalFleetCapacityKg: Int,
    val fleetUtilizationPct: Int,
)
