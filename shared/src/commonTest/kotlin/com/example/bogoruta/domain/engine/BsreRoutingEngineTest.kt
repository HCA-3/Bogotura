package com.example.bogoruta.domain.engine

import com.example.bogoruta.data.repository.LocalBogotaMobilityRepository
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BsreRoutingEngineTest {

    private val engine = BsreRoutingEngine(LocalBogotaMobilityRepository())

    @Test
    fun calculatesValidMulticriteriaRoutesAcrossBogota() {
        val vehicle = VehicleProfile(plateLastDigit = 8, vehicleType = VehicleType.GASOLINE_CAR)
        val scenario = TimeScenario.PEAK_MORNING

        val fastest = engine.calculateRoute("portal_norte", "aeropuerto", RoutingProfile.FASTEST_CONVENTIONAL, vehicle, scenario)
        val safe = engine.calculateRoute("portal_norte", "aeropuerto", RoutingProfile.SAFE_DRIVING, vehicle, scenario)
        val pavement = engine.calculateRoute("portal_norte", "aeropuerto", RoutingProfile.PAVEMENT_CARE, vehicle, scenario)
        val zeroFines = engine.calculateRoute("portal_norte", "aeropuerto", RoutingProfile.ZERO_FINES, vehicle, scenario)

        assertNotNull(fastest)
        assertNotNull(safe)
        assertNotNull(pavement)
        assertNotNull(zeroFines)

        assertTrue(fastest.totalDistanceKm > 10.0)
        assertTrue(fastest.totalDurationMin > 15.0)
        assertTrue(safe.safetyScore >= fastest.safetyScore)
        assertTrue(pavement.pavementScore >= fastest.pavementScore)
        assertTrue(zeroFines.totalCameras <= fastest.totalCameras)
    }

    @Test
    fun electricVehicleUsesKwhAndLowerCo2ThanGasoline() {
        val gas = engine.calculateRoute(
            "plaza_bolivar",
            "aeropuerto",
            RoutingProfile.ECO_ELECTRIC,
            VehicleProfile(vehicleType = VehicleType.GASOLINE_CAR),
            TimeScenario.OFF_PEAK_MIDDAY,
        )
        val ev = engine.calculateRoute(
            "plaza_bolivar",
            "aeropuerto",
            RoutingProfile.ECO_ELECTRIC,
            VehicleProfile(vehicleType = VehicleType.ELECTRIC_CAR),
            TimeScenario.OFF_PEAK_MIDDAY,
        )
        assertNotNull(gas)
        assertNotNull(ev)
        assertEquals("L", gas.energyUnit)
        assertEquals("kWh", ev.energyUnit)
        assertTrue(ev.co2Kg < gas.co2Kg)
    }

    @Test
    fun evaluatesAllThesisCriticalCorridors() {
        val benchmarks = engine.evaluateThesisCorridors(
            VehicleProfile(plateLastDigit = 6, vehicleType = VehicleType.HYBRID_CAR),
            TimeScenario.PEAK_EVENING,
        )
        assertEquals(4, benchmarks.size)
        benchmarks.forEach { item ->
            assertTrue(item.conventionalFastest.steps.isNotEmpty())
            assertTrue(item.bsreSafe.safetyScore >= item.conventionalFastest.safetyScore)
        }
    }
}
