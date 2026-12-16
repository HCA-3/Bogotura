package com.example.bogoruta.core.util

import com.example.bogoruta.domain.engine.FleetCvrpEngine
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import kotlin.math.roundToInt

/**
 * Utilidades para cálculo de costo monetario en COP y exportación compartible
 * de manifiestos de flota CVRPTW y benchmarks experimentales BSRE.
 */
object ReportExportFormatter {

    fun estimateRouteEnergyCostCop(route: RouteResult, vehicle: VehicleProfile): Int {
        val unitPrice = when (vehicle.vehicleType) {
            VehicleType.ELECTRIC_CAR -> FleetCvrpEngine.ELECTRIC_COP_PER_KWH
            VehicleType.DIESEL_CAR, VehicleType.CARGO_TRUCK -> FleetCvrpEngine.DIESEL_COP_PER_LITER
            else -> FleetCvrpEngine.GASOLINE_COP_PER_LITER
        }
        return (route.totalEnergy * unitPrice).roundToInt()
    }

    fun formatFleetManifest(
        result: FleetOptimizationResult,
        scenario: TimeScenario,
    ): String = buildString {
        appendLine("═══ MANIFIESTO DE FLOTA BOGORUTA (CVRPTW + 2-Opt) ═══")
        appendLine("Depósito: ${result.depotNode.name}")
        appendLine("Escenario: ${scenario.label}")
        appendLine("Carga total: ${result.totalLoadAssignedKg}/${result.totalFleetCapacityKg} kg (${result.fleetUtilizationPct}%)")
        appendLine("Volumen total: ${FormatUtils.dec1(result.totalVolumeAssignedM3)}/${FormatUtils.dec1(result.totalFleetVolumeM3)} m³ (${result.fleetVolumeUtilizationPct}%)")
        appendLine("Recorrido flota: ${FormatUtils.dec1(result.totalDistanceKm)} km · ${result.totalDurationMin.roundToInt()} min")
        if (result.totalTwoOptSavedKm > 0.05) {
            appendLine("Ahorro optimización 2-Opt: ${FormatUtils.dec1(result.totalTwoOptSavedKm)} km")
        }
        appendLine("Costo operativo total: $${FormatUtils.thousands(result.totalFleetCostCop)} COP")
        appendLine()
        result.assignments.forEach { a ->
            appendLine("▶ ${a.vehicle.name} (Placa ••${a.vehicle.plateLastDigit} · ${a.vehicle.vehicleType.shortLabel})")
            if (a.isPicoYPlacaBlocked) {
                appendLine("  ESTADO: BLOQUEADO POR PICO Y PLACA")
            } else {
                appendLine("  Ocupación: ${a.totalLoadKg}/${a.vehicle.capacityKg} kg · ${FormatUtils.dec1(a.totalVolumeM3)}/${FormatUtils.dec1(a.vehicle.capacityVolumeM3)} m³")
                appendLine("  Costo: $${FormatUtils.thousands(a.totalOperatingCostCop)} COP (${FormatUtils.dec1(a.totalDistanceKm)} km · ${a.totalDurationMin.roundToInt()} min)")
                a.scheduledStops.forEachIndexed { idx, s ->
                    appendLine("  ${idx + 1}. ${s.stop.clientName} — Llegada ${s.arrivalTimeFormatted} (${s.stop.demandKg} kg · ${FormatUtils.dec1(s.stop.demandVolumeM3)} m³)")
                }
            }
            appendLine()
        }
        if (result.unassignedStops.isNotEmpty()) {
            appendLine("⚠ Entregas sin asignar (${result.unassignedStops.size}):")
            result.unassignedStops.forEach { st ->
                appendLine("  - ${st.clientName} (${st.demandKg} kg · ${FormatUtils.dec1(st.demandVolumeM3)} m³)")
            }
        }
        appendLine("Generado por BogoRuta · Universidad Católica de Colombia")
    }

    fun formatCorridorBenchmarkReport(
        benchmarks: List<CorridorBenchmarkItem>,
        scenario: TimeScenario,
        vehicle: VehicleProfile,
    ): String = buildString {
        appendLine("═══ BENCHMARK CORREDORES CRÍTICOS BOGOTÁ (BSRE) ═══")
        appendLine("Escenario: ${scenario.label}")
        appendLine("Vehículo: ${vehicle.vehicleType.label} (Placa ••${vehicle.plateLastDigit})")
        appendLine()
        benchmarks.forEach { item ->
            appendLine("• ${item.corridorName}")
            appendLine("  Solo Tiempo : ${item.conventionalFastest.totalDurationMin.roundToInt()} min | ${FormatUtils.dec1(item.conventionalFastest.totalDistanceKm)} km | Seg ${item.conventionalFastest.safetyScore} | ICP ${item.conventionalFastest.pavementScore} | ${item.conventionalFastest.totalCameras} cam")
            appendLine("  BSRE Equil. : ${item.bsreBalanced.totalDurationMin.roundToInt()} min | ${FormatUtils.dec1(item.bsreBalanced.totalDistanceKm)} km | Seg ${item.bsreBalanced.safetyScore} | ICP ${item.bsreBalanced.pavementScore} | ${item.bsreBalanced.totalCameras} cam")
            appendLine("  BSRE Segura : ${item.bsreSafe.totalDurationMin.roundToInt()} min | ${FormatUtils.dec1(item.bsreSafe.totalDistanceKm)} km | Seg ${item.bsreSafe.safetyScore} | ICP ${item.bsreSafe.pavementScore} | ${item.bsreSafe.totalCameras} cam")
            appendLine()
        }
        appendLine("Generado por BogoRuta · Motor BSRE")
    }
}
