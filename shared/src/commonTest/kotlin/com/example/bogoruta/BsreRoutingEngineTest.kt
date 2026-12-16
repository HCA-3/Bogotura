package com.example.bogoruta

import com.example.bogoruta.data.datasource.BogotaOpenDataCatalog
import com.example.bogoruta.data.datasource.BogotaRoadNetworkData
import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.engine.PicoYPlacaEvaluator
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BsreRoutingEngineTest {

    private val engine = BsreRoutingEngine()

    @Test
    fun picoYPlacaRespectsBogotaEvenOddAndExemptions() {
        val evenPeak = TimeScenario.PEAK_MORNING // Día 16 (par): placas 1-5 restringidas
        val oddMidday = TimeScenario.OFF_PEAK_MIDDAY // Día 17 (impar): placas 6-0 restringidas

        // Placa 4 en día par: restringida
        val restricted = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.GASOLINE_CAR),
            evenPeak,
        )
        assertTrue(restricted.isRestricted)
        assertTrue(restricted.parkAndRideRecommended)

        // Placa 8 en día par: libre
        val allowedEven = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 8, vehicleType = VehicleType.GASOLINE_CAR),
            evenPeak,
        )
        assertFalse(allowedEven.isRestricted)

        // Placa 8 en día impar: restringida
        val blockedOdd = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 8, vehicleType = VehicleType.GASOLINE_CAR),
            oddMidday,
        )
        assertTrue(blockedOdd.isRestricted)

        // Vehículo eléctrico exento
        val electric = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.ELECTRIC_CAR),
            evenPeak,
        )
        assertFalse(electric.isRestricted)

        // Pico y Placa Solidario exento
        val solidario = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.GASOLINE_CAR, hasPicoYPlacaSolidario = true),
            evenPeak,
        )
        assertFalse(solidario.isRestricted)
    }

    @Test
    fun openDataCatalogContainsVerifiedBogotaRecords() {
        assertEquals(128, BogotaOpenDataCatalog.speedCameras.size)
        assertEquals(152, BogotaOpenDataCatalog.transitStations.size)
        assertEquals(20, BogotaOpenDataCatalog.trafficSensors.size)
        assertEquals(16, BogotaOpenDataCatalog.cicloviaCorridors.size)
        assertEquals(199_143, BogotaOpenDataCatalog.TOTAL_IPAT_RECORDS)
        assertTrue(BogotaRoadNetworkData.nodes.size >= 40)
        assertTrue(BogotaRoadNetworkData.segments.size >= 140)
    }

    @Test
    fun bsreCalculatesValidMulticriteriaRoutesAcrossBogota() {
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
    fun thesisCriticalCorridorsBenchmarkRunsCompletely() {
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
