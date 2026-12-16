package com.example.bogoruta.domain.engine

import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleRouteAssignment
import com.example.bogoruta.domain.repository.BogotaMobilityRepository
import kotlin.math.roundToInt

/**
 * Motor de Coordinación de Flotas Multi-Vehículo con Capacidad de Carga (CVRP + BSRE).
 *
 * Resuelve la asignación de múltiples entregas con demanda en kg sobre una flota heterogénea:
 * 1. Verifica restricciones normativas de Pico y Placa Bogotá por cada vehículo.
 * 2. Asigna paradas mediante heurística Nearest-Neighbor Capacitada usando costos BSRE reales.
 * 3. Garantiza que ningún vehículo supere su capacidad máxima de almacenamiento (kg).
 * 4. Calcula el retorno al depósito (bodega/centro de distribución) y consolida KPIs de flota.
 */
class FleetCvrpEngine(
    private val repository: BogotaMobilityRepository,
    private val routingEngine: BsreRoutingEngine,
) {
    fun optimizeFleet(
        depotNodeId: String,
        vehicles: List<FleetVehicle>,
        stops: List<DeliveryStop>,
        profile: RoutingProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): FleetOptimizationResult? {
        val depot = repository.nodesById[depotNodeId] ?: return null
        val remainingStops = stops.filter { it.demandKg > 0 && it.nodeId in repository.nodesById }.toMutableList()
        val assignments = mutableListOf<VehicleRouteAssignment>()

        // Priorizar vehículos habilitados (no restringidos por Pico y Placa) y de mayor capacidad primero
        val sortedVehicles = vehicles.sortedByDescending { it.capacityKg }

        for (fleetVeh in sortedVehicles) {
            val vProfile = VehicleProfile(
                plateLastDigit = fleetVeh.plateLastDigit,
                vehicleType = fleetVeh.vehicleType,
                hasPicoYPlacaSolidario = fleetVeh.hasPicoYPlacaSolidario,
            )
            val pyp = PicoYPlacaEvaluator.evaluate(vProfile, scenario)

            if (pyp.isRestricted) {
                assignments += VehicleRouteAssignment(
                    vehicle = fleetVeh,
                    depotNode = depot,
                    assignedStops = emptyList(),
                    legs = emptyList(),
                    totalLoadKg = 0,
                    capacityUtilizationPct = 0,
                    totalDistanceKm = 0.0,
                    totalDurationMin = 0.0,
                    totalCo2Kg = 0.0,
                    isPicoYPlacaBlocked = true,
                    statusNote = "Bloqueado por Pico y Placa (placa ${fleetVeh.plateLastDigit}) en ${scenario.shortLabel}.",
                )
                continue
            }

            var currentNodeId = depotNodeId
            var remainingCap = fleetVeh.capacityKg.coerceAtLeast(0)
            val assignedStops = mutableListOf<DeliveryStop>()
            val legs = mutableListOf<RouteResult>()

            while (true) {
                val feasible = remainingStops.filter { it.demandKg <= remainingCap }
                if (feasible.isEmpty()) break

                // Seleccionar la parada factible con menor costo generalizado BSRE desde la posición actual
                var bestStop: DeliveryStop? = null
                var bestLeg: RouteResult? = null
                var bestCost = Double.POSITIVE_INFINITY

                for (candidate in feasible) {
                    val leg = routingEngine.calculateRoute(
                        originId = currentNodeId,
                        destinationId = candidate.nodeId,
                        profile = profile,
                        vehicle = vProfile,
                        scenario = scenario,
                        activeIncidents = activeIncidents,
                    ) ?: continue
                    if (leg.totalGeneralizedCost < bestCost) {
                        bestCost = leg.totalGeneralizedCost
                        bestStop = candidate
                        bestLeg = leg
                    }
                }

                if (bestStop == null || bestLeg == null) break

                assignedStops += bestStop
                legs += bestLeg
                remainingCap -= bestStop.demandKg
                currentNodeId = bestStop.nodeId
                remainingStops.remove(bestStop)
            }

            // Tramo de retorno al centro de distribución (depósito) si atendió entregas
            if (assignedStops.isNotEmpty() && currentNodeId != depotNodeId) {
                routingEngine.calculateRoute(
                    originId = currentNodeId,
                    destinationId = depotNodeId,
                    profile = profile,
                    vehicle = vProfile,
                    scenario = scenario,
                    activeIncidents = activeIncidents,
                )?.let { returnLeg -> legs += returnLeg }
            }

            val totalLoad = assignedStops.sumOf { it.demandKg }
            val utilPct = if (fleetVeh.capacityKg > 0) {
                ((totalLoad.toDouble() / fleetVeh.capacityKg) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            val totalDist = legs.sumOf { it.totalDistanceKm }
            val totalDur = legs.sumOf { it.totalDurationMin }
            val totalCo2 = legs.sumOf { it.co2Kg }

            val note = when {
                assignedStops.isEmpty() -> "Disponible en depósito (sin entregas pendientes asignadas)."
                else -> "${assignedStops.size} entrega(s) · $totalLoad/${fleetVeh.capacityKg} kg ($utilPct% ocupación) + retorno a depósito."
            }

            assignments += VehicleRouteAssignment(
                vehicle = fleetVeh,
                depotNode = depot,
                assignedStops = assignedStops,
                legs = legs,
                totalLoadKg = totalLoad,
                capacityUtilizationPct = utilPct,
                totalDistanceKm = totalDist,
                totalDurationMin = totalDur,
                totalCo2Kg = totalCo2,
                isPicoYPlacaBlocked = false,
                statusNote = note,
            )
        }

        val totalAssignedLoad = assignments.sumOf { it.totalLoadKg }
        val activeCapacity = assignments.filter { !it.isPicoYPlacaBlocked }.sumOf { it.vehicle.capacityKg }
        val fleetUtil = if (activeCapacity > 0) {
            ((totalAssignedLoad.toDouble() / activeCapacity) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        return FleetOptimizationResult(
            depotNode = depot,
            assignments = assignments,
            unassignedStops = remainingStops.toList(),
            totalDistanceKm = assignments.sumOf { it.totalDistanceKm },
            totalDurationMin = assignments.sumOf { it.totalDurationMin },
            totalLoadAssignedKg = totalAssignedLoad,
            totalFleetCapacityKg = activeCapacity,
            fleetUtilizationPct = fleetUtil,
        )
    }
}
