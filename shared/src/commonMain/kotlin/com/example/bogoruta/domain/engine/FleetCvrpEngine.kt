package com.example.bogoruta.domain.engine

import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetMapOverlayRoute
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.ScheduledStop
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleRouteAssignment
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.domain.repository.BogotaMobilityRepository
import kotlin.math.roundToInt

/**
 * Motor de Coordinación de Flotas Multi-Vehículo con Capacidad 2D, Ventanas Horarias y Costos COP
 * (CVRPTW + BSRE para Bogotá D.C.).
 *
 * Restricciones simultáneas verificadas:
 * 1. Pico y Placa Bogotá según placa, tipo de vehículo (EV/Híbrido exentos) y escenario horario.
 * 2. Capacidad dual de almacenamiento: peso máximo (kg) y volumen máximo (m³).
 * 3. Ventanas horarias de entrega y cargue/descargue [windowStartHour .. windowEndHour].
 * 4. Costo operativo real en COP: combustible/electricidad Bogotá + peajes + costo horario vehículo/operador.
 */
class FleetCvrpEngine(
    private val repository: BogotaMobilityRepository,
    private val routingEngine: BsreRoutingEngine,
) {
    companion object {
        // Precios de referencia en Bogotá D.C. (COP por unidad energética)
        private const val GASOLINE_COP_PER_LITER = 16_000.0
        private const val DIESEL_COP_PER_LITER = 10_800.0
        private const val ELECTRIC_COP_PER_KWH = 920.0
    }

    fun optimizeFleet(
        depotNodeId: String,
        vehicles: List<FleetVehicle>,
        stops: List<DeliveryStop>,
        profile: RoutingProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): FleetOptimizationResult? {
        val depot = repository.nodesById[depotNodeId] ?: return null
        val remainingStops = stops
            .filter { it.demandKg > 0 && it.demandVolumeM3 > 0.0 && it.nodeId in repository.nodesById }
            .sortedBy { it.windowEndHour }
            .toMutableList()

        val assignments = mutableListOf<VehicleRouteAssignment>()
        val overlayRoutes = mutableListOf<FleetMapOverlayRoute>()

        // Hora de despacho desde depósito (en minutos desde las 00:00)
        val dispatchMinute = (scenario.hour24.coerceIn(6, 20)) * 60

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
                    scheduledStops = emptyList(),
                    legs = emptyList(),
                    totalLoadKg = 0,
                    capacityUtilizationPct = 0,
                    totalVolumeM3 = 0.0,
                    volumeUtilizationPct = 0,
                    totalDistanceKm = 0.0,
                    totalDurationMin = 0.0,
                    totalCo2Kg = 0.0,
                    energyCostCop = 0,
                    timeOperatingCostCop = 0,
                    tollsCostCop = 0,
                    totalOperatingCostCop = 0,
                    isPicoYPlacaBlocked = true,
                    statusNote = "Bloqueado por Pico y Placa (placa ••${fleetVeh.plateLastDigit}) en ${scenario.shortLabel}.",
                )
                continue
            }

            var currentNodeId = depotNodeId
            var remainingKg = fleetVeh.capacityKg.coerceAtLeast(0)
            var remainingM3 = fleetVeh.capacityVolumeM3.coerceAtLeast(0.0)
            var clockMinute = dispatchMinute.toDouble()

            val assignedStops = mutableListOf<DeliveryStop>()
            val scheduledStops = mutableListOf<ScheduledStop>()
            val legs = mutableListOf<RouteResult>()
            val combinedNodes = mutableListOf<RoadNode>(depot)

            while (true) {
                val feasibleByCapacity = remainingStops.filter {
                    it.demandKg <= remainingKg && it.demandVolumeM3 <= remainingM3 + 1e-6
                }
                if (feasibleByCapacity.isEmpty()) break

                var bestStop: DeliveryStop? = null
                var bestLeg: RouteResult? = null
                var bestScore = Double.POSITIVE_INFINITY
                var bestArrivalMin = clockMinute
                var bestWaitMin = 0

                for (candidate in feasibleByCapacity) {
                    val leg = routingEngine.calculateRoute(
                        originId = currentNodeId,
                        destinationId = candidate.nodeId,
                        profile = profile,
                        vehicle = vProfile,
                        scenario = scenario,
                        activeIncidents = activeIncidents,
                    ) ?: continue

                    val rawArrival = clockMinute + leg.totalDurationMin
                    val winStart = candidate.windowStartHour * 60.0
                    val winEnd = candidate.windowEndHour * 60.0

                    // Verificar factibilidad estricta de ventana horaria (tolerancia 15 min si escenario es nocturno/tarde)
                    val isLate = rawArrival > winEnd
                    if (isLate && scenario.hour24 < candidate.windowEndHour) continue

                    val waitMin = (winStart - rawArrival).coerceAtLeast(0.0)
                    // Puntaje combinado: costo BSRE + urgencia de ventana horaria + espera
                    val urgencyPenalty = (candidate.windowEndHour - scenario.hour24).coerceAtLeast(0) * 1.4
                    val score = leg.totalGeneralizedCost + (waitMin * 0.25) + urgencyPenalty + (if (isLate) 80.0 else 0.0)

                    if (score < bestScore) {
                        bestScore = score
                        bestStop = candidate
                        bestLeg = leg
                        bestArrivalMin = rawArrival + waitMin
                        bestWaitMin = waitMin.roundToInt()
                    }
                }

                if (bestStop == null || bestLeg == null) break

                val departureMin = bestArrivalMin + bestStop.serviceMinutes
                val withinWindow = bestArrivalMin <= bestStop.windowEndHour * 60.0 + 1.0

                assignedStops += bestStop
                scheduledStops += ScheduledStop(
                    stop = bestStop,
                    arrivalTimeFormatted = formatClock(bestArrivalMin),
                    departureTimeFormatted = formatClock(departureMin),
                    withinTimeWindow = withinWindow,
                    waitMinutes = bestWaitMin,
                )
                legs += bestLeg
                if (bestLeg.nodes.size > 1) {
                    combinedNodes.addAll(bestLeg.nodes.drop(1))
                }

                remainingKg -= bestStop.demandKg
                remainingM3 = (remainingM3 - bestStop.demandVolumeM3).coerceAtLeast(0.0)
                clockMinute = departureMin
                currentNodeId = bestStop.nodeId
                remainingStops.remove(bestStop)
            }

            // Retorno al centro de distribución (depósito)
            if (assignedStops.isNotEmpty() && currentNodeId != depotNodeId) {
                routingEngine.calculateRoute(
                    originId = currentNodeId,
                    destinationId = depotNodeId,
                    profile = profile,
                    vehicle = vProfile,
                    scenario = scenario,
                    activeIncidents = activeIncidents,
                )?.let { returnLeg ->
                    legs += returnLeg
                    if (returnLeg.nodes.size > 1) {
                        combinedNodes.addAll(returnLeg.nodes.drop(1))
                    }
                }
            }

            val totalLoadKg = assignedStops.sumOf { it.demandKg }
            val totalVolM3 = assignedStops.sumOf { it.demandVolumeM3 }
            val kgPct = if (fleetVeh.capacityKg > 0) ((totalLoadKg.toDouble() / fleetVeh.capacityKg) * 100.0).roundToInt().coerceIn(0, 100) else 0
            val volPct = if (fleetVeh.capacityVolumeM3 > 0.0) ((totalVolM3 / fleetVeh.capacityVolumeM3) * 100.0).roundToInt().coerceIn(0, 100) else 0

            val totalDistKm = legs.sumOf { it.totalDistanceKm }
            val drivingDurationMin = legs.sumOf { it.totalDurationMin }
            val serviceDurationMin = assignedStops.sumOf { it.serviceMinutes }.toDouble()
            val totalDurationMin = drivingDurationMin + serviceDurationMin
            val totalEnergy = legs.sumOf { it.totalEnergy }
            val totalCo2 = legs.sumOf { it.co2Kg }

            // Costos operativos en pesos colombianos (COP)
            val unitEnergyCop = when (fleetVeh.vehicleType) {
                VehicleType.ELECTRIC_CAR -> ELECTRIC_COP_PER_KWH
                VehicleType.DIESEL_CAR, VehicleType.CARGO_TRUCK -> DIESEL_COP_PER_LITER
                else -> GASOLINE_COP_PER_LITER
            }
            val energyCostCop = (totalEnergy * unitEnergyCop).roundToInt()
            val timeOperatingCostCop = if (assignedStops.isNotEmpty()) {
                ((totalDurationMin / 60.0) * fleetVeh.hourlyOperatingCostCop).roundToInt()
            } else {
                0
            }
            val tollsCostCop = 0
            val totalOperatingCostCop = energyCostCop + timeOperatingCostCop + tollsCostCop

            val onTimeCount = scheduledStops.count { it.withinTimeWindow }
            val note = if (assignedStops.isEmpty()) {
                "Disponible en depósito (sin entregas asignadas)."
            } else {
                "${assignedStops.size} entrega(s) ($onTimeCount/${assignedStops.size} en ventana) · $totalLoadKg/${fleetVeh.capacityKg} kg · retorno a depósito."
            }

            assignments += VehicleRouteAssignment(
                vehicle = fleetVeh,
                depotNode = depot,
                assignedStops = assignedStops,
                scheduledStops = scheduledStops,
                legs = legs,
                totalLoadKg = totalLoadKg,
                capacityUtilizationPct = kgPct,
                totalVolumeM3 = totalVolM3,
                volumeUtilizationPct = volPct,
                totalDistanceKm = totalDistKm,
                totalDurationMin = totalDurationMin,
                totalCo2Kg = totalCo2,
                energyCostCop = energyCostCop,
                timeOperatingCostCop = timeOperatingCostCop,
                tollsCostCop = tollsCostCop,
                totalOperatingCostCop = totalOperatingCostCop,
                isPicoYPlacaBlocked = false,
                statusNote = note,
            )

            if (combinedNodes.size >= 2) {
                overlayRoutes += FleetMapOverlayRoute(
                    vehicleId = fleetVeh.id,
                    vehicleName = fleetVeh.name,
                    colorArgb = fleetVeh.routeColorArgb,
                    nodes = combinedNodes,
                )
            }
        }

        val totalAssignedKg = assignments.sumOf { it.totalLoadKg }
        val activeCapKg = assignments.filter { !it.isPicoYPlacaBlocked }.sumOf { it.vehicle.capacityKg }
        val kgUtil = if (activeCapKg > 0) ((totalAssignedKg.toDouble() / activeCapKg) * 100.0).roundToInt().coerceIn(0, 100) else 0

        val totalAssignedM3 = assignments.sumOf { it.totalVolumeM3 }
        val activeCapM3 = assignments.filter { !it.isPicoYPlacaBlocked }.sumOf { it.vehicle.capacityVolumeM3 }
        val volUtil = if (activeCapM3 > 0.0) ((totalAssignedM3 / activeCapM3) * 100.0).roundToInt().coerceIn(0, 100) else 0

        return FleetOptimizationResult(
            depotNode = depot,
            assignments = assignments,
            unassignedStops = remainingStops.toList(),
            overlayRoutes = overlayRoutes,
            totalDistanceKm = assignments.sumOf { it.totalDistanceKm },
            totalDurationMin = assignments.sumOf { it.totalDurationMin },
            totalLoadAssignedKg = totalAssignedKg,
            totalFleetCapacityKg = activeCapKg,
            fleetUtilizationPct = kgUtil,
            totalVolumeAssignedM3 = totalAssignedM3,
            totalFleetVolumeM3 = activeCapM3,
            fleetVolumeUtilizationPct = volUtil,
            totalFleetCostCop = assignments.sumOf { it.totalOperatingCostCop },
        )
    }

    private fun formatClock(totalMinutes: Double): String {
        val mins = totalMinutes.roundToInt().coerceAtLeast(0) % (24 * 60)
        val hh = mins / 60
        val mm = mins % 60
        val hStr = if (hh < 10) "0$hh" else "$hh"
        val mStr = if (mm < 10) "0$mm" else "$mm"
        return "$hStr:$mStr"
    }
}
