package com.example.bogoruta.presentation.viewmodel

import com.example.bogoruta.core.network.GeocodedPlace
import com.example.bogoruta.core.platform.PersistedSettings
import com.example.bogoruta.core.platform.PersistenceCodec
import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.domain.model.CitizenIncident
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BogoRutaV3FunctionalTest {

    @Test
    fun persistenceCodecRoundTripsFleetStopsAndIncidentsSafely() {
        val validIds = AppContainer.mobilityRepository.nodesById.keys

        val vehicles = listOf(
            FleetVehicle("V-10", "Camión Norte", 6, 1800, 12.5, VehicleType.CARGO_TRUCK, true, 48_000, 0xFF0E9F6E),
            FleetVehicle("V-11", "Van EV", 2, 950, 7.2, VehicleType.ELECTRIC_CAR, false, 36_000, 0xFF0284C7),
        )
        val encodedV = PersistenceCodec.encodeFleetVehicles(vehicles)
        val decodedV = PersistenceCodec.decodeFleetVehicles(encodedV)
        assertNotNull(decodedV)
        assertEquals(2, decodedV.size)
        assertEquals("Camión Norte", decodedV[0].name)
        assertEquals(12.5, decodedV[0].capacityVolumeM3)

        val stops = listOf(
            DeliveryStop("S-1", "parque_93", "Cliente 93", 450, 3.0, 8, 12, 15),
            DeliveryStop("S-2", "aeropuerto", "Bodega El Dorado", 700, 5.5, 9, 15, 20),
        )
        val encodedS = PersistenceCodec.encodeDeliveryStops(stops)
        val decodedS = PersistenceCodec.decodeDeliveryStops(encodedS, validIds)
        assertNotNull(decodedS)
        assertEquals(2, decodedS.size)
        assertEquals("aeropuerto", decodedS[1].nodeId)

        val incidents = listOf(
            CitizenIncident("INC-1", "calle72_caracas", "Cl 72 Caracas", IncidentType.ROAD_CLOSURE, "Obra Metro"),
        )
        val encodedI = PersistenceCodec.encodeIncidents(incidents)
        val decodedI = PersistenceCodec.decodeIncidents(encodedI, validIds)
        assertEquals(1, decodedI.size)
        assertEquals(IncidentType.ROAD_CLOSURE, decodedI[0].type)
    }

    @Test
    fun onboardingGeocodingFleetFilterAndLiveGpsAutoAdvanceWork() {
        val vm = AppContainer.createBogoRutaViewModel()
        assertFalse(vm.uiState.value.onboardingCompleted)

        // 1. Complete onboarding
        vm.onEvent(BogoRutaEvent.CompleteOnboarding(7, VehicleType.ELECTRIC_CAR, RoutingProfile.ECO_ELECTRIC))
        assertTrue(vm.uiState.value.onboardingCompleted)
        assertEquals(7, vm.uiState.value.vehicle.plateLastDigit)
        assertEquals(VehicleType.ELECTRIC_CAR, vm.uiState.value.vehicle.vehicleType)
        assertEquals(RoutingProfile.ECO_ELECTRIC, vm.uiState.value.selectedProfile)

        // 2. Select real geocoded Bogotá address
        val andino = GeocodedPlace(
            displayName = "Centro Comercial Andino, Carrera 11 # 82-71, Bogotá",
            shortName = "Centro Comercial Andino",
            location = GeoPoint(4.6669, -74.0528),
        )
        vm.onEvent(BogoRutaEvent.SelectGeocodedPlace(isOrigin = false, place = andino))
        assertTrue(vm.uiState.value.customDestinationLabel?.contains("Andino") == true)

        // 3. Fleet map vehicle filter toggles cleanly
        val firstVehId = vm.uiState.value.fleetVehicles.first().id
        assertNull(vm.uiState.value.selectedFleetVehicleId)
        vm.onEvent(BogoRutaEvent.SelectFleetVehicleFilter(firstVehId))
        assertEquals(firstVehId, vm.uiState.value.selectedFleetVehicleId)
        vm.onEvent(BogoRutaEvent.SelectFleetVehicleFilter(firstVehId))
        assertNull(vm.uiState.value.selectedFleetVehicleId)

        // 4. Continuous GPS proximity advances active navigation step automatically
        vm.onEvent(BogoRutaEvent.SelectOrigin("portal_norte"))
        vm.onEvent(BogoRutaEvent.SelectDestination("plaza_bolivar"))
        vm.onEvent(BogoRutaEvent.StartNavigation)
        val firstStepDest = vm.uiState.value.activeRoute?.steps?.firstOrNull()?.toNode?.location
        assertNotNull(firstStepDest)
        assertEquals(0, vm.uiState.value.activeNavigationStepIndex)

        vm.onEvent(BogoRutaEvent.OnLiveGpsUpdate(firstStepDest))
        assertEquals(1, vm.uiState.value.activeNavigationStepIndex)

        // 5. Full persisted state hydration restores fleet & incidents
        val encodedInc = PersistenceCodec.encodeIncidents(
            listOf(CitizenIncident("INC-99", "el_campin", "El Campín", IncidentType.POTHOLE, "Hueco"))
        )
        vm.onEvent(
            BogoRutaEvent.ApplyPersistedSettings(
                PersistedSettings(
                    plateLastDigit = 3,
                    vehicleTypeName = VehicleType.HYBRID_CAR.name,
                    hasPicoYPlacaSolidario = false,
                    avoidTolls = false,
                    darkTheme = false,
                    privacyMode = false,
                    voiceEnabled = true,
                    mapModeName = MapRenderMode.OSM_STREET.name,
                    profileName = RoutingProfile.BALANCED.name,
                    scenarioName = TimeScenario.PEAK_MORNING.name,
                    onboardingCompleted = true,
                    fleetDepotId = "terminal_salitre",
                    encodedIncidents = encodedInc,
                )
            )
        )
        assertEquals("terminal_salitre", vm.uiState.value.fleetDepotId)
        assertEquals(1, vm.uiState.value.activeIncidents.size)
    }
}
