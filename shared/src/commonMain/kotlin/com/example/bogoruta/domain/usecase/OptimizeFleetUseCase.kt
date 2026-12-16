package com.example.bogoruta.domain.usecase

import com.example.bogoruta.domain.engine.FleetCvrpEngine
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario

/**
 * Caso de uso: optimizar rutas de una flota multi-vehículo con capacidad de almacenamiento (CVRP).
 */
class OptimizeFleetUseCase(
    private val fleetEngine: FleetCvrpEngine,
) {
    operator fun invoke(
        depotNodeId: String,
        vehicles: List<FleetVehicle>,
        stops: List<DeliveryStop>,
        profile: RoutingProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): FleetOptimizationResult? = fleetEngine.optimizeFleet(
        depotNodeId = depotNodeId,
        vehicles = vehicles,
        stops = stops,
        profile = profile,
        scenario = scenario,
        activeIncidents = activeIncidents,
    )
}
