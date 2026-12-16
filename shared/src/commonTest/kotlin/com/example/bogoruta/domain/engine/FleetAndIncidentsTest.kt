package com.example.bogoruta.domain.engine

import com.example.bogoruta.core.platform.PersistedSettings
import com.example.bogoruta.core.util.ReportExportFormatter
import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.IncidentType
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.components.MapRenderMode
import com.example.bogoruta.presentation.state.BogoRutaEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FleetAndIncidentsTest {

    @Test
    fun fleetCvrptwRespectsWeightVolumeWindowsPicoYPlacaAndCalculatesCopCosts() {
        val vehicles = listOf(
            FleetVehicle("V1", "Camión Bloqueado", plateLastDigit = 4, capacityKg = 2000, capacityVolumeM3 = 16.0, vehicleType = VehicleType.CARGO_TRUCK, hourlyOperatingCostCop = 50_000, routeColorArgb = 0xFFDC2626),
            FleetVehicle("V2", "Furgón EV", plateLastDigit = 4, capacityKg = 1000, capacityVolumeM3 = 7.0, vehicleType = VehicleType.ELECTRIC_CAR, hourlyOperatingCostCop = 38_000, routeColorArgb = 0xFF0E9F6E),
            FleetVehicle("V3", "Camión Libre", plateLastDigit = 8, capacityKg = 1200, capacityVolumeM3 = 10.0, vehicleType = VehicleType.CARGO_TRUCK, hourlyOperatingCostCop = 52_000, routeColorArgb = 0xFF0284C7),
        )
        val stops = listOf(
            DeliveryStop("S1", "parque_93", "Cliente Norte", demandKg = 600, demandVolumeM3 = 4.0, windowStartHour = 7, windowEndHour = 12),
            DeliveryStop("S2", "aeropuerto", "Cliente Occidente", demandKg = 700, demandVolumeM3 = 5.0, windowStartHour = 8, windowEndHour = 13),
            DeliveryStop("S3", "plaza_bolivar", "Cliente Centro", demandKg = 500, demandVolumeM3 = 3.5, windowStartHour = 7, windowEndHour = 14),
            DeliveryStop("S4", "portal_tunal", "Carga Voluminosa", demandKg = 400, demandVolumeM3 = 14.0, windowStartHour = 8, windowEndHour = 15), // Supera volumen m³ de todos los habilitados
        )

        val result = AppContainer.optimizeFleetUseCase(
            depotNodeId = "corferias",
            vehicles = vehicles,
            stops = stops,
            profile = RoutingProfile.BALANCED,
            scenario = TimeScenario.PEAK_MORNING, // Día par: placas 1-5 bloqueadas salvo EV/Híbrido
        )

        assertNotNull(result)
        val blocked = result.assignments.first { it.vehicle.id == "V1" }
        assertTrue(blocked.isPicoYPlacaBlocked)
        assertEquals(0, blocked.totalLoadKg)
        assertEquals(0, blocked.totalOperatingCostCop)

        // Ningún vehículo excede ni su peso (kg) ni su volumen (m³)
        result.assignments.forEach { a ->
            assertTrue(a.totalLoadKg <= a.vehicle.capacityKg, "Weight exceeded on ${a.vehicle.name}")
            assertTrue(a.totalVolumeM3 <= a.vehicle.capacityVolumeM3 + 1e-6, "Volume exceeded on ${a.vehicle.name}")
        }

        // La parada de 14 m³ queda sin asignar aunque su peso (400 kg) quepa
        assertTrue(result.unassignedStops.any { it.id == "S4" })
        // Costos COP y rutas multi-color generadas
        assertTrue(result.totalFleetCostCop > 0)
        assertTrue(result.overlayRoutes.isNotEmpty())
        assertTrue(result.assignments.flatMap { it.scheduledStops }.all { it.arrivalTimeFormatted.contains(":") })
    }

    @Test
    fun citizenIncidentReportIncreasesGeneralizedCostAndTriggersReroute() {
        val vm = AppContainer.createBogoRutaViewModel()
        val beforeRoute = vm.uiState.value.activeRoute
        assertNotNull(beforeRoute)
        val midNode = beforeRoute.nodes[beforeRoute.nodes.size / 2]

        vm.onEvent(BogoRutaEvent.ReportIncident(midNode.id, IncidentType.ROAD_CLOSURE, "Cierre prueba"))
        assertEquals(1, vm.uiState.value.activeIncidents.size)

        val afterRoute = vm.uiState.value.activeRoute
        assertNotNull(afterRoute)
        assertTrue(
            afterRoute.nodes.map { it.id } != beforeRoute.nodes.map { it.id } ||
                afterRoute.totalGeneralizedCost > beforeRoute.totalGeneralizedCost,
        )

        val incId = vm.uiState.value.activeIncidents.first().id
        vm.onEvent(BogoRutaEvent.DismissIncident(incId))
        assertTrue(vm.uiState.value.activeIncidents.isEmpty())
    }

    @Test
    fun activeNavigationMapModeAndFleetEventsUpdateViewModelState() {
        val vm = AppContainer.createBogoRutaViewModel()
        assertEquals(MapRenderMode.OSM_STREET, vm.uiState.value.mapMode)
        vm.onEvent(BogoRutaEvent.SelectMapMode(MapRenderMode.VECTOR_OFFLINE))
        assertEquals(MapRenderMode.VECTOR_OFFLINE, vm.uiState.value.mapMode)

        assertFalse(vm.uiState.value.isNavigating)
        vm.onEvent(BogoRutaEvent.StartNavigation)
        assertTrue(vm.uiState.value.isNavigating)
        vm.onEvent(BogoRutaEvent.NextNavigationStep)
        assertEquals(1, vm.uiState.value.activeNavigationStepIndex)
        vm.onEvent(BogoRutaEvent.StopNavigation)
        assertFalse(vm.uiState.value.isNavigating)

        val initialVehicles = vm.uiState.value.fleetVehicles.size
        vm.onEvent(BogoRutaEvent.AddFleetVehicle("Van Extra", 6, 800, 6.5, 35_000, VehicleType.HYBRID_CAR))
        assertEquals(initialVehicles + 1, vm.uiState.value.fleetVehicles.size)
        val fleetRes = vm.uiState.value.fleetResult
        assertNotNull(fleetRes)
        assertTrue(fleetRes.totalTwoOptSavedKm >= 0.0)

        // Exportación de manifiesto y benchmark
        val manifest = ReportExportFormatter.formatFleetManifest(fleetRes, TimeScenario.PEAK_MORNING)
        assertTrue(manifest.contains("MANIFIESTO DE FLOTA BOGORUTA"))
        assertTrue(manifest.contains("COP"))

        val benchText = ReportExportFormatter.formatCorridorBenchmarkReport(
            vm.uiState.value.benchmarks,
            TimeScenario.PEAK_MORNING,
            vm.uiState.value.vehicle,
        )
        assertTrue(benchText.contains("BENCHMARK CORREDORES"))

        // GPS en Bogotá ajusta origen al nodo más cercano (U. Católica)
        vm.onEvent(BogoRutaEvent.ApplyGpsLocation(GeoPoint(4.6336, -74.0663), "GPS OK"))
        assertEquals("u_catolica", vm.uiState.value.originId)
        assertNotNull(vm.uiState.value.userGpsLocation)

        // Persistencia restaurada correctamente
        vm.onEvent(
            BogoRutaEvent.ApplyPersistedSettings(
                PersistedSettings(
                    plateLastDigit = 9,
                    vehicleTypeName = VehicleType.ELECTRIC_CAR.name,
                    hasPicoYPlacaSolidario = true,
                    avoidTolls = true,
                    darkTheme = true,
                    privacyMode = true,
                    voiceEnabled = false,
                    mapModeName = MapRenderMode.VECTOR_OFFLINE.name,
                    profileName = RoutingProfile.SAFE_DRIVING.name,
                    scenarioName = TimeScenario.NIGHT_SAFE.name,
                )
            )
        )
        assertEquals(9, vm.uiState.value.vehicle.plateLastDigit)
        assertEquals(VehicleType.ELECTRIC_CAR, vm.uiState.value.vehicle.vehicleType)
        assertTrue(vm.uiState.value.darkTheme)
        assertTrue(vm.uiState.value.privacyMode)
        assertFalse(vm.uiState.value.voiceGuidanceEnabled)
    }
}
