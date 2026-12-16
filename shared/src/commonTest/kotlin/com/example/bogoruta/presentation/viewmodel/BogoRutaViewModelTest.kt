package com.example.bogoruta.presentation.viewmodel

import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.state.BogoRutaEvent
import com.example.bogoruta.presentation.state.BogoTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BogoRutaViewModelTest {

    @Test
    fun initializesWithBogotaCatalogActiveRouteAndBenchmarks() {
        val vm = AppContainer.createBogoRutaViewModel()
        val state = vm.uiState.value

        assertEquals(44, state.catalog.nodes.size)
        assertEquals(128, state.catalog.speedCameras.size)
        assertNotNull(state.activeRoute)
        assertNotNull(state.comparisonRoute)
        assertNotNull(state.picoYPlacaStatus)
        assertEquals(4, state.benchmarks.size)
    }

    @Test
    fun processesUdfEventsAndRecalculatesState() {
        val vm = AppContainer.createBogoRutaViewModel()

        // Swap origin/destination
        val initialOrigin = vm.uiState.value.originId
        val initialDest = vm.uiState.value.destinationId
        vm.onEvent(BogoRutaEvent.SwapEndpoints)
        assertEquals(initialDest, vm.uiState.value.originId)
        assertEquals(initialOrigin, vm.uiState.value.destinationId)

        // Sunday Ciclovía enables Ciclovía layer automatically
        vm.onEvent(BogoRutaEvent.SelectScenario(TimeScenario.SUNDAY_CICLOVIA))
        assertTrue(vm.uiState.value.mapLayers.showCiclovia)

        // Switching to Electric vehicle exempts from Pico y Placa even on peak morning
        vm.onEvent(BogoRutaEvent.SelectScenario(TimeScenario.PEAK_MORNING))
        vm.onEvent(BogoRutaEvent.UpdateVehicle(VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.ELECTRIC_CAR)))
        assertFalse(vm.uiState.value.picoYPlacaStatus?.isRestricted ?: true)

        // Inspect corridor navigates back to ROUTES tab
        vm.onEvent(BogoRutaEvent.SelectTab(BogoTab.ENGINE))
        assertEquals(BogoTab.ENGINE, vm.uiState.value.activeTab)
        vm.onEvent(BogoRutaEvent.InspectCorridorOnMap("portal_norte", "plaza_bolivar"))
        assertEquals(BogoTab.ROUTES, vm.uiState.value.activeTab)
        assertEquals("portal_norte", vm.uiState.value.originId)
        assertEquals("plaza_bolivar", vm.uiState.value.destinationId)

        // Selecting Safe profile resets custom weights flag
        vm.onEvent(BogoRutaEvent.ToggleCustomWeights(true))
        assertTrue(vm.uiState.value.useCustomWeights)
        vm.onEvent(BogoRutaEvent.SelectProfile(RoutingProfile.SAFE_DRIVING))
        assertFalse(vm.uiState.value.useCustomWeights)
        assertEquals(RoutingProfile.SAFE_DRIVING, vm.uiState.value.selectedProfile)
    }
}
