package com.example.bogoruta.domain.engine

import com.example.bogoruta.domain.repository.BogotaMobilityRepository
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RoadSegment
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RouteStep
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.TransitStation
import com.example.bogoruta.domain.model.VehicleProfile
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Motor de Ruteo Inteligente de Bogotá — Bogotá Smart Routing Engine (BSRE).
 *
 * Implementa la función de costo generalizado multicriterio del trabajo de grado:
 * C(e, t, v) = w_t * T(e, t) + w_d * D(e) + w_seg * S_riesgo(e) + w_pav * P_deterioro(e)
 *              + w_cam * C_camara(e, v) + w_eco * E_consumo(e, v) + R_pyp(e, t, v)
 *
 * Con curva BPR de congestión: T(e, t) = T_0 * [1 + alpha * (V / C_eff)^beta]
 */
class BsreRoutingEngine(
    private val repository: BogotaMobilityRepository,
) {
    private val nodes: List<RoadNode> = repository.nodes
    private val segments: List<RoadSegment> = repository.segments
    private val transitStations: List<TransitStation> = repository.transitStations
    private val nodesById: Map<String, RoadNode> = repository.nodesById
    private val adjacency: Map<String, List<RoadSegment>> = segments.groupBy { it.fromId }

    companion object {
        // Parámetros clásicos Bureau of Public Roads (BPR) calibrados para tráfico urbano
        private const val BPR_ALPHA = 0.15
        private const val BPR_BETA = 4.0
    }

    data class EdgeEvaluation(
        val freeFlowSeconds: Double,
        val travelSeconds: Double,
        val effectiveSpeedKmh: Double,
        val vcRatio: Double,
        val energyConsumed: Double,
        val generalizedCost: Double,
        val cicloviaAffected: Boolean,
    )

    fun evaluateEdge(
        segment: RoadSegment,
        weights: BsreWeights,
        vehicle: VehicleProfile,
        scenario: TimeScenario,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): EdgeEvaluation {
        val w = weights.normalized()

        // 1. Tiempo de flujo libre T_0 = L / V_free
        val maxLegalSpeed = segment.speedLimitKmh.coerceAtLeast(20).toDouble()
        val vehicleCapSpeed = if (vehicle.vehicleType.weightTons > 5.0) minOf(maxLegalSpeed, 40.0) else maxLegalSpeed
        val freeFlowSpeedMs = (vehicleCapSpeed * 1000.0) / 3600.0
        val freeFlowSec = segment.lengthMeters / freeFlowSpeedMs

        // 2. Relación Volumen / Capacidad efectiva (incorporando reducción por obras PMT Metro/IDU)
        val effectiveCapacityFactor = if (segment.hasRoadWorkPmt) {
            segment.roadWorkCapacityFactor.coerceIn(0.35, 1.0)
        } else {
            1.0
        }
        val dynamicFactor = if (scenario.trafficFactor >= 1.2) {
            scenario.trafficFactor * (segment.peakMultiplier / 1.40)
        } else {
            scenario.trafficFactor
        }
        val vcRatio = ((segment.baseVolumeRatio * dynamicFactor) / effectiveCapacityFactor).coerceIn(0.15, 2.2)

        // Curva BPR: T(e,t) = T_0 * [1 + alpha * (V/C)^beta] + demora semafórica estimada
        val bprMultiplier = 1.0 + BPR_ALPHA * vcRatio.pow(BPR_BETA)
        val signalPenaltySec = (segment.lengthMeters / 950.0) * (if (scenario.trafficFactor > 1.2) 16.0 else 9.0)

        // Ciclovía Recreativa (Domingos 7:00 - 14:00): desvíos y reducción severa sobre corredores cerrados
        val cicloviaAffected = scenario.isSundayOrHoliday && scenario.hour24 in 7..13 && segment.hasCicloviaSunday
        val cicloviaDelayFactor = if (cicloviaAffected) 2.25 else 1.0

        // Reportes ciudadanos activos sobre cualquiera de los extremos del arco
        val segmentIncidents = activeIncidents.filter { it.nodeId == segment.fromId || it.nodeId == segment.toId }
        val incidentTimeFactor = segmentIncidents.fold(1.0) { acc, inc -> maxOf(acc, inc.type.timeDelayMultiplier) }
        val incidentSafetyExtra = segmentIncidents.sumOf { it.type.safetyPenalty }.coerceAtMost(0.8)
        val incidentPavementExtra = segmentIncidents.sumOf { it.type.pavementPenalty }.coerceAtMost(0.8)
        val incidentBarrier = segmentIncidents.sumOf { it.type.detourBarrier }

        val travelSec = (freeFlowSec * bprMultiplier + signalPenaltySec) * cicloviaDelayFactor * incidentTimeFactor
        val effectiveSpeedKmh = ((segment.lengthMeters / 1000.0) / (travelSec / 3600.0)).coerceIn(5.0, maxLegalSpeed)

        // 3. Consumo energético físico (función de distancia, pendiente theta(e) y congestión)
        val distKm = segment.lengthMeters / 1000.0
        val slopeFactor = when {
            segment.slopePercent > 0 -> 1.0 + (segment.slopePercent * 0.085)
            segment.slopePercent < 0 && vehicle.vehicleType.isElectric ->
                (1.0 + segment.slopePercent * 0.045).coerceAtLeast(0.55) // Freno regenerativo EV
            segment.slopePercent < 0 -> (1.0 + segment.slopePercent * 0.025).coerceAtLeast(0.75)
            else -> 1.0
        }
        val congestionEnergyFactor = 1.0 + ((vcRatio - 0.5).coerceAtLeast(0.0) * 0.28)
        val energy = distKm * vehicle.vehicleType.baseEnergyPerKm * slopeFactor * congestionEnergyFactor

        // 4. Normalización de componentes de costo por kilómetro para ponderación justa multicriterio
        // Unidades equivalentes en "minutos generalizados" para que cada peso w_i tenga impacto real
        val timeMin = travelSec / 60.0
        val distComponent = distKm * 1.4

        // Riesgo de siniestralidad S_riesgo [0..1] + penalización nocturna + reportes ciudadanos
        val nightPenalty = if (scenario.isNight) (1.0 - segment.nightLightingScore) * 0.45 else 0.0
        val effectiveSafetyRisk = (segment.crashRisk + nightPenalty + incidentSafetyExtra).coerceIn(0.0, 1.5)
        val safetyComponent = effectiveSafetyRisk * distKm * 3.8

        // Deterioro de pavimento P_deterioro = (100 - ICP) / 100 + obra PMT + huecos reportados
        val pDeterioro = ((100 - segment.pciScore).coerceIn(0, 100) / 100.0) +
            (if (segment.hasRoadWorkPmt) 0.25 else 0.0) +
            incidentPavementExtra
        val pavementComponent = pDeterioro * distKm * 4.2

        // Impedancia por Cámaras Salvavidas SDM
        val cameraRisk = segment.cameraCount * (if (segment.cameraSpeedLimitKmh <= 30) 1.6 else 1.1)
        val cameraComponent = cameraRisk * 1.45

        // Consumo energético normalizado
        val energyRef = vehicle.vehicleType.baseEnergyPerKm.coerceAtLeast(0.01)
        val ecoComponent = (energy / energyRef) * 1.55 + (abs(segment.slopePercent).coerceAtLeast(0.0) * 0.18)

        // Penalización por restricción de peso en vehículos de carga
        val weightPenalty = if (vehicle.vehicleType.weightTons > segment.maxWeightTons) 10_000.0 else 0.0
        // Penalización por peajes si el usuario activa evitar peajes
        val tollPenalty = if (vehicle.avoidTolls && segment.tollCostCop > 0) 25.0 else 0.0
        // Penalización fuerte para evitar vías cerradas por Ciclovía los domingos
        val cicloviaBarrier = if (cicloviaAffected) distKm * 5.5 else 0.0

        val generalizedCost = (
            w.wTime * timeMin +
                w.wDistance * distComponent +
                w.wSafety * safetyComponent +
                w.wPavement * pavementComponent +
                w.wCameras * cameraComponent +
                w.wEco * ecoComponent
            ) + weightPenalty + tollPenalty + cicloviaBarrier + incidentBarrier

        return EdgeEvaluation(
            freeFlowSeconds = freeFlowSec,
            travelSeconds = travelSec,
            effectiveSpeedKmh = effectiveSpeedKmh,
            vcRatio = vcRatio,
            energyConsumed = energy,
            generalizedCost = generalizedCost.coerceAtLeast(0.01),
            cicloviaAffected = cicloviaAffected,
        )
    }

    /**
     * Calcula la ruta óptima multicriterio usando Dijkstra sobre el grafo dirigido de Bogotá D.C.
     */
    fun calculateRoute(
        originId: String,
        destinationId: String,
        profile: RoutingProfile,
        vehicle: VehicleProfile,
        scenario: TimeScenario,
        customWeights: BsreWeights? = null,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): RouteResult? {
        val origin = nodesById[originId] ?: return null
        val destination = nodesById[destinationId] ?: return null
        val weights = (customWeights ?: profile.weights).normalized()
        val pypStatus = PicoYPlacaEvaluator.evaluate(vehicle, scenario)

        if (originId == destinationId) {
            return RouteResult(
                profile = profile,
                nodes = listOf(origin),
                steps = emptyList(),
                totalDistanceKm = 0.0,
                totalDurationMin = 0.0,
                freeFlowDurationMin = 0.0,
                trafficDelayMin = 0.0,
                safetyScore = 100,
                pavementScore = 100,
                totalCameras = 0,
                roadWorkSegmentsCount = 0,
                cicloviaDetoursAvoided = 0,
                totalEnergy = 0.0,
                energyUnit = vehicle.vehicleType.energyUnit,
                co2Kg = 0.0,
                totalGeneralizedCost = 0.0,
                picoYPlacaStatus = pypStatus,
                nearestParkAndRideStation = findNearestStation(origin.location),
                warnings = emptyList(),
            )
        }

        // Dijkstra estándar (óptimo para 44 nodos / 158 arcos, sin dependencias de JVM)
        val dist = mutableMapOf<String, Double>().apply { put(originId, 0.0) }
        val prevSegment = mutableMapOf<String, RoadSegment>()
        val prevEval = mutableMapOf<String, EdgeEvaluation>()
        val visited = mutableSetOf<String>()

        while (true) {
            var currentId: String? = null
            var bestCost = Double.POSITIVE_INFINITY
            for ((nodeId, cost) in dist) {
                if (nodeId !in visited && cost < bestCost) {
                    bestCost = cost
                    currentId = nodeId
                }
            }
            if (currentId == null || currentId == destinationId) break
            visited.add(currentId)

            val outgoing = adjacency[currentId].orEmpty()
            for (seg in outgoing) {
                if (seg.toId in visited) continue
                val eval = evaluateEdge(seg, weights, vehicle, scenario, activeIncidents)
                val newCost = bestCost + eval.generalizedCost
                val existing = dist[seg.toId] ?: Double.POSITIVE_INFINITY
                if (newCost < existing) {
                    dist[seg.toId] = newCost
                    prevSegment[seg.toId] = seg
                    prevEval[seg.toId] = eval
                }
            }
        }

        if (destinationId !in prevSegment) return null

        // Reconstrucción de la ruta
        val reversedSegments = mutableListOf<RoadSegment>()
        val reversedEvals = mutableListOf<EdgeEvaluation>()
        var cursor = destinationId
        while (cursor != originId) {
            val seg = prevSegment[cursor] ?: return null
            val ev = prevEval[cursor] ?: return null
            reversedSegments.add(seg)
            reversedEvals.add(ev)
            cursor = seg.fromId
        }
        reversedSegments.reverse()
        reversedEvals.reverse()

        val routeNodes = mutableListOf(origin)
        val steps = mutableListOf<RouteStep>()

        var totalDistM = 0.0
        var totalDurationSec = 0.0
        var totalFreeFlowSec = 0.0
        var weightedRiskSum = 0.0
        var weightedPciSum = 0.0
        var totalCams = 0
        var pmtCount = 0
        var cicloviaCount = 0
        var totalEnergy = 0.0

        for (i in reversedSegments.indices) {
            val seg = reversedSegments[i]
            val ev = reversedEvals[i]
            val fromN = nodesById[seg.fromId]!!
            val toN = nodesById[seg.toId]!!
            routeNodes.add(toN)

            val instruction = buildInstruction(i, reversedSegments.size, seg, toN, ev.cicloviaAffected)
            steps.add(
                RouteStep(
                    segmentId = seg.id,
                    fromNode = fromN,
                    toNode = toN,
                    corridorName = seg.corridorName,
                    instruction = instruction,
                    distanceMeters = seg.lengthMeters,
                    durationSeconds = ev.travelSeconds,
                    effectiveSpeedKmh = ev.effectiveSpeedKmh,
                    bprCongestionRatio = ev.vcRatio,
                    crashRisk = seg.crashRisk,
                    pciScore = seg.pciScore,
                    cameraCount = seg.cameraCount,
                    speedLimitKmh = seg.speedLimitKmh,
                    hasRoadWorkPmt = seg.hasRoadWorkPmt,
                    hasCicloviaDetour = ev.cicloviaAffected,
                    energyConsumed = ev.energyConsumed,
                    energyUnit = vehicle.vehicleType.energyUnit,
                    generalizedCost = ev.generalizedCost,
                )
            )

            totalDistM += seg.lengthMeters
            totalDurationSec += ev.travelSeconds
            totalFreeFlowSec += ev.freeFlowSeconds
            weightedRiskSum += seg.crashRisk * seg.lengthMeters
            weightedPciSum += seg.pciScore * seg.lengthMeters
            totalCams += seg.cameraCount
            if (seg.hasRoadWorkPmt) pmtCount++
            if (ev.cicloviaAffected) cicloviaCount++
            totalEnergy += ev.energyConsumed
        }

        val avgRisk = if (totalDistM > 0) weightedRiskSum / totalDistM else 0.0
        val safetyScore = ((1.0 - avgRisk * 0.85) * 100.0).roundToInt().coerceIn(15, 99)
        val pavementScore = if (totalDistM > 0) (weightedPciSum / totalDistM).roundToInt().coerceIn(20, 99) else 80
        val totalDurationMin = totalDurationSec / 60.0
        val freeFlowMin = totalFreeFlowSec / 60.0
        val trafficDelayMin = (totalDurationMin - freeFlowMin).coerceAtLeast(0.0)
        val co2Kg = totalEnergy * vehicle.vehicleType.co2KgPerUnit

        val warnings = mutableListOf<String>()
        if (pypStatus.isRestricted) {
            warnings.add("Pico y Placa activo para placa ${vehicle.plateLastDigit}: considera Park & Ride en TransMilenio o Pico y Placa Solidario.")
        }
        if (totalCams > 0) {
            warnings.add("$totalCams Cámara(s) Salvavidas SDM sobre el recorrido (límite fiscalizado 30–50 km/h).")
        }
        if (pmtCount > 0) {
            warnings.add("$pmtCount tramo(s) con frente de obra PMT (Metro L1 / IDU) y reducción de capacidad vial.")
        }
        if (cicloviaCount > 0) {
            warnings.add("Atención: $cicloviaCount tramo(s) con cierre parcial por Ciclovía Recreativa (7:00–14:00).")
        }
        if (scenario.isNight && safetyScore < 65) {
            warnings.add("Recorrido nocturno con tramos de siniestralidad elevada; prueba el perfil 'Ruta Segura'.")
        }

        return RouteResult(
            profile = profile,
            nodes = routeNodes,
            steps = steps,
            totalDistanceKm = totalDistM / 1000.0,
            totalDurationMin = totalDurationMin,
            freeFlowDurationMin = freeFlowMin,
            trafficDelayMin = trafficDelayMin,
            safetyScore = safetyScore,
            pavementScore = pavementScore,
            totalCameras = totalCams,
            roadWorkSegmentsCount = pmtCount,
            cicloviaDetoursAvoided = cicloviaCount,
            totalEnergy = totalEnergy,
            energyUnit = vehicle.vehicleType.energyUnit,
            co2Kg = co2Kg,
            totalGeneralizedCost = dist[destinationId] ?: 0.0,
            picoYPlacaStatus = pypStatus,
            nearestParkAndRideStation = findNearestStation(origin.location),
            warnings = warnings,
        )
    }

    /**
     * Evalúa experimentalmente los 3 corredores críticos propuestos en la Sección 7 del trabajo de grado:
     * Autopista Norte, Av. Boyacá y Av. Ciudad de Cali.
     */
    fun evaluateThesisCorridors(
        vehicle: VehicleProfile,
        scenario: TimeScenario,
    ): List<CorridorBenchmarkItem> {
        val specs = listOf(
            Triple("Corredor Autopista Norte (Portal Norte → Centro)", "portal_norte", "plaza_bolivar"),
            Triple("Corredor Av. Boyacá (Cl 170 → Portal Tunal)", "cl170_boyaca", "portal_tunal"),
            Triple("Corredor Av. Ciudad de Cali (Suba → Américas)", "suba_portal", "portal_americas"),
            Triple("Corredor Aeropuerto (Centro → El Dorado)", "plaza_bolivar", "aeropuerto"),
        )
        return specs.mapNotNull { (title, orig, dest) ->
            val fastest = calculateRoute(orig, dest, RoutingProfile.FASTEST_CONVENTIONAL, vehicle, scenario)
            val safe = calculateRoute(orig, dest, RoutingProfile.SAFE_DRIVING, vehicle, scenario)
            val balanced = calculateRoute(orig, dest, RoutingProfile.BALANCED, vehicle, scenario)
            if (fastest != null && safe != null && balanced != null) {
                CorridorBenchmarkItem(title, orig, dest, fastest, safe, balanced)
            } else {
                null
            }
        }
    }

    fun findNearestStation(point: GeoPoint): TransitStation? {
        return transitStations.minByOrNull { it.location.distanceMetersTo(point) }
    }

    private fun buildInstruction(
        index: Int,
        totalSteps: Int,
        seg: RoadSegment,
        toNode: RoadNode,
        cicloviaAffected: Boolean,
    ): String {
        val action = when {
            index == 0 -> "Toma"
            index == totalSteps - 1 -> "Continúa hacia tu destino por"
            else -> "Sigue por"
        }
        val extra = buildString {
            if (seg.cameraCount > 0) append(" · ${seg.cameraCount} cámara(s) ${seg.cameraSpeedLimitKmh} km/h")
            if (seg.hasRoadWorkPmt) append(" · Obra PMT")
            if (cicloviaAffected) append(" · Desvío Ciclovía")
        }
        return "$action ${seg.corridorName} hasta ${toNode.shortName}$extra"
    }
}
