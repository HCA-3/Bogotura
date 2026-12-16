package com.example.bogoruta.domain.engine

import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.IncidentType
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.state.BogoRutaEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FleetAndIncidentsTest {

    @Test
    fun fleetCvrpRespectsCargoCapacityAndPicoYPlaca() {
        val vehicles = listOf(
            FleetVehicle("V1", "Camión Bloqueado", plateLastDigit = 4, capacityKg = 2000, vehicleType = VehicleType.CARGO_TRUCK),
            FleetVehicle("V2", "Furgón EV", plateLastDigit = 4, capacityKg = 1000, vehicleType = VehicleType.ELECTRIC_CAR),
            FleetVehicle("V3", "Camión Libre", plateLastDigit = 8, capacityKg = 1200, vehicleType = VehicleType.CARGO_TRUCK),
        )
        val stops = listOf(
            DeliveryStop("S1", "parque_93", "Cliente Norte", demandKg = 600),
            DeliveryStop("S2", "aeropuerto", "Cliente Occidente", demandKg = 700),
            DeliveryStop("S3", "plaza_bolivar", "Cliente Centro", demandKg = 500),
            DeliveryStop("S4", "portal_tunal", "Cliente Sur", demandKg = 1500), // Supera capacidad remanente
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

        // Ningún vehículo excede su capacidad máxima en kg
        result.assignments.forEach { a ->
            assertTrue(a.totalLoadKg <= a.vehicle.capacityKg, "Vehicle ${a.vehicle.name} exceeded capacity")
        }

        // La parada de 1500 kg no cabe en ningún vehículo habilitado (máx 1200 kg)
        assertTrue(result.unassignedStops.any { it.id == "S4" })
        assertTrue(result.totalLoadAssignedKg >= 1800)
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
    fun activeNavigationAndFleetEventsUpdateViewModelState() {
        val vm = AppContainer.createBogoRutaViewModel()
        assertFalse(vm.uiState.value.isNavigating)

        vm.onEvent(BogoRutaEvent.StartNavigation)
        assertTrue(vm.uiState.value.isNavigating)
        assertEquals(0, vm.uiState.value.activeNavigationStepIndex)

        vm.onEvent(BogoRutaEvent.NextNavigationStep)
        assertEquals(1, vm.uiState.value.activeNavigationStepIndex)

        vm.onEvent(BogoRutaEvent.PreviousNavigationStep)
        assertEquals(0, vm.uiState.value.activeNavigationStepIndex)

        vm.onEvent(BogoRutaEvent.StopNavigation)
        assertFalse(vm.uiState.value.isNavigating)

        val initialVehicles = vm.uiState.value.fleetVehicles.size
        vm.onEvent(BogoRutaEvent.AddFleetVehicle("Van Extra", 6, 800, VehicleType.HYBRID_CAR))
        assertEquals(initialVehicles + 1, vm.uiState.value.fleetVehicles.size)
        assertNotNull(vm.uiState.value.fleetResult)
    }
}
