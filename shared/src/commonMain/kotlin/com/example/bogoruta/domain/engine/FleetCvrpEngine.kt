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
 * Motor de Coordinación de Flotas Multi-Vehículo con Capacidad 2D, Ventanas Horarias,
 * Refinamiento Local 2-Opt y Costos Operativos en COP (CVRPTW + 2-Opt + BSRE).
 */
class FleetCvrpEngine(
    private val repository: BogotaMobilityRepository,
    private val routingEngine: BsreRoutingEngine,
) {
    companion object {
        const val GASOLINE_COP_PER_LITER = 16_000.0
        const val DIESEL_COP_PER_LITER = 10_800.0
        const val ELECTRIC_COP_PER_KWH = 920.0
    }

    private data class SequenceEvaluation(
        val stops: List<DeliveryStop>,
        val scheduledStops: List<ScheduledStop>,
        val legs: List<RouteResult>,
        val combinedNodes: List<RoadNode>,
        val totalDistanceKm: Double,
        val totalGeneralizedCost: Double,
        val allWithinWindow: Boolean,
    )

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
        val dispatchMinute = (scenario.hour24.coerceIn(6, 20)) * 60.0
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
                    twoOptDistanceSavedKm = 0.0,
                    isPicoYPlacaBlocked = true,
                    statusNote = "Bloqueado por Pico y Placa (placa ••${fleetVeh.plateLastDigit}) en ${scenario.shortLabel}.",
                )
                continue
            }

            // Fase 1: Construcción heurística Nearest-Neighbor Capacitada (kg + m³ + ventanas)
            var currentNodeId = depotNodeId
            var remainingKg = fleetVeh.capacityKg.coerceAtLeast(0)
            var remainingM3 = fleetVeh.capacityVolumeM3.coerceAtLeast(0.0)
            var clockMinute = dispatchMinute
            val initialStops = mutableListOf<DeliveryStop>()

            while (true) {
                val feasibleByCapacity = remainingStops.filter {
                    it.demandKg <= remainingKg && it.demandVolumeM3 <= remainingM3 + 1e-6
                }
                if (feasibleByCapacity.isEmpty()) break

                var bestStop: DeliveryStop? = null
                var bestScore = Double.POSITIVE_INFINITY
                var bestDepartureMin = clockMinute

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
                    val isLate = rawArrival > winEnd
                    if (isLate && scenario.hour24 < candidate.windowEndHour) continue

                    val waitMin = (winStart - rawArrival).coerceAtLeast(0.0)
                    val urgencyPenalty = (candidate.windowEndHour - scenario.hour24).coerceAtLeast(0) * 1.4
                    val score = leg.totalGeneralizedCost + (waitMin * 0.25) + urgencyPenalty + (if (isLate) 80.0 else 0.0)

                    if (score < bestScore) {
                        bestScore = score
                        bestStop = candidate
                        bestDepartureMin = rawArrival + waitMin + candidate.serviceMinutes
                    }
                }

                if (bestStop == null) break

                initialStops += bestStop
                remainingKg -= bestStop.demandKg
                remainingM3 = (remainingM3 - bestStop.demandVolumeM3).coerceAtLeast(0.0)
                clockMinute = bestDepartureMin
                currentNodeId = bestStop.nodeId
                remainingStops.remove(bestStop)
            }

            // Fase 2: Evaluación y Refinamiento Local 2-Opt preservando ventanas horarias
            val baseEval = evaluateStopSequence(depot, initialStops, dispatchMinute, profile, vProfile, scenario, activeIncidents)
            val bestEval = if (initialStops.size >= 3) {
                improveWithTwoOpt(depot, baseEval, dispatchMinute, profile, vProfile, scenario, activeIncidents)
            } else {
                baseEval
            }

            val savedKm = (baseEval.totalDistanceKm - bestEval.totalDistanceKm).coerceAtLeast(0.0)
            val assignedStops = bestEval.stops
            val scheduledStops = bestEval.scheduledStops
            val legs = bestEval.legs
            val combinedNodes = bestEval.combinedNodes

            val totalLoadKg = assignedStops.sumOf { it.demandKg }
            val totalVolM3 = assignedStops.sumOf { it.demandVolumeM3 }
            val kgPct = if (fleetVeh.capacityKg > 0) ((totalLoadKg.toDouble() / fleetVeh.capacityKg) * 100.0).roundToInt().coerceIn(0, 100) else 0
            val volPct = if (fleetVeh.capacityVolumeM3 > 0.0) ((totalVolM3 / fleetVeh.capacityVolumeM3) * 100.0).roundToInt().coerceIn(0, 100) else 0

            val totalDistKm = bestEval.totalDistanceKm
            val drivingDurationMin = legs.sumOf { it.totalDurationMin }
            val serviceDurationMin = assignedStops.sumOf { it.serviceMinutes }.toDouble()
            val totalDurationMin = drivingDurationMin + serviceDurationMin
            val totalEnergy = legs.sumOf { it.totalEnergy }
            val totalCo2 = legs.sumOf { it.co2Kg }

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
            val totalOperatingCostCop = energyCostCop + timeOperatingCostCop

            val onTimeCount = scheduledStops.count { it.withinTimeWindow }
            val note = if (assignedStops.isEmpty()) {
                "Disponible en depósito (sin entregas asignadas)."
            } else {
                "${assignedStops.size} entrega(s) ($onTimeCount/${assignedStops.size} en ventana) · 2-Opt optimizado."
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
                tollsCostCop = 0,
                totalOperatingCostCop = totalOperatingCostCop,
                twoOptDistanceSavedKm = savedKm,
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
            totalTwoOptSavedKm = assignments.sumOf { it.twoOptDistanceSavedKm },
        )
    }

    /**
     * Búsqueda local 2-Opt: intenta invertir sub-secuencias [i..j] para eliminar cruces
     * en la ruta de cada vehículo siempre que mantenga cumplimiento de ventanas horarias.
     */
    private fun improveWithTwoOpt(
        depot: RoadNode,
        initial: SequenceEvaluation,
        dispatchMinute: Double,
        profile: RoutingProfile,
        vProfile: VehicleProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident>,
    ): SequenceEvaluation {
        var best = initial
        var improved = true
        var passes = 0

        while (improved && passes < 4) {
            improved = false
            passes++
            val n = best.stops.size
            for (i in 0 until n - 1) {
                for (j in i + 1 until n) {
                    val candidateStops = best.stops.toMutableList()
                    var l = i
                    var r = j
                    while (l < r) {
                        val tmp = candidateStops[l]
                        candidateStops[l] = candidateStops[r]
                        candidateStops[r] = tmp
                        l++
                        r--
                    }
                    val eval = evaluateStopSequence(
                        depot, candidateStops, dispatchMinute, profile, vProfile, scenario, activeIncidents
                    )
                    val windowSafe = eval.allWithinWindow || !best.allWithinWindow
                    if (windowSafe && eval.totalGeneralizedCost + 0.05 < best.totalGeneralizedCost) {
                        best = eval
                        improved = true
                    }
                }
            }
        }
        return best
    }

    private fun evaluateStopSequence(
        depot: RoadNode,
        stops: List<DeliveryStop>,
        dispatchMinute: Double,
        profile: RoutingProfile,
        vProfile: VehicleProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident>,
    ): SequenceEvaluation {
        if (stops.isEmpty()) {
            return SequenceEvaluation(
                stops = emptyList(),
                scheduledStops = emptyList(),
                legs = emptyList(),
                combinedNodes = listOf(depot),
                totalDistanceKm = 0.0,
                totalGeneralizedCost = 0.0,
                allWithinWindow = true,
            )
        }

        val scheduled = mutableListOf<ScheduledStop>()
        val legs = mutableListOf<RouteResult>()
        val combinedNodes = mutableListOf(depot)
        var currentId = depot.id
        var clock = dispatchMinute
        var allOnTime = true

        for (stop in stops) {
            val leg = routingEngine.calculateRoute(
                originId = currentId,
                destinationId = stop.nodeId,
                profile = profile,
                vehicle = vProfile,
                scenario = scenario,
                activeIncidents = activeIncidents,
            )
            if (leg != null) {
                legs += leg
                if (leg.nodes.size > 1) combinedNodes.addAll(leg.nodes.drop(1))
                val rawArrival = clock + leg.totalDurationMin
                val winStart = stop.windowStartHour * 60.0
                val winEnd = stop.windowEndHour * 60.0
                val waitMin = (winStart - rawArrival).coerceAtLeast(0.0)
                val arrival = rawArrival + waitMin
                val departure = arrival + stop.serviceMinutes
                val onTime = arrival <= winEnd + 1.0
                if (!onTime) allOnTime = false
                scheduled += ScheduledStop(
                    stop = stop,
                    arrivalTimeFormatted = formatClock(arrival),
                    departureTimeFormatted = formatClock(departure),
                    withinTimeWindow = onTime,
                    waitMinutes = waitMin.roundToInt(),
                )
                clock = departure
                currentId = stop.nodeId
            }
        }

        if (currentId != depot.id) {
            routingEngine.calculateRoute(
                originId = currentId,
                destinationId = depot.id,
                profile = profile,
                vehicle = vProfile,
                scenario = scenario,
                activeIncidents = activeIncidents,
            )?.let { returnLeg ->
                legs += returnLeg
                if (returnLeg.nodes.size > 1) combinedNodes.addAll(returnLeg.nodes.drop(1))
            }
        }

        return SequenceEvaluation(
            stops = stops,
            scheduledStops = scheduled,
            legs = legs,
            combinedNodes = combinedNodes,
            totalDistanceKm = legs.sumOf { it.totalDistanceKm },
            totalGeneralizedCost = legs.sumOf { it.totalGeneralizedCost },
            allWithinWindow = allOnTime,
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
