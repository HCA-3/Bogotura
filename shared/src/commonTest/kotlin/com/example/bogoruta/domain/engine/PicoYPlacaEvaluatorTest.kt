package com.example.bogoruta.domain.engine

import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PicoYPlacaEvaluatorTest {

    @Test
    fun enforcesEvenAndOddDayPlateRestrictionsInBogota() {
        val evenPeak = TimeScenario.PEAK_MORNING // Día 16 (par): placas 1-5 restringidas
        val oddMidday = TimeScenario.OFF_PEAK_MIDDAY // Día 17 (impar): placas 6-0 restringidas

        val restrictedEven = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.GASOLINE_CAR),
            evenPeak,
        )
        assertTrue(restrictedEven.isRestricted)
        assertTrue(restrictedEven.parkAndRideRecommended)

        val allowedEven = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 8, vehicleType = VehicleType.GASOLINE_CAR),
            evenPeak,
        )
        assertFalse(allowedEven.isRestricted)

        val restrictedOdd = PicoYPlacaEvaluator.evaluate(
            VehicleProfile(plateLastDigit = 8, vehicleType = VehicleType.GASOLINE_CAR),
            oddMidday,
        )
        assertTrue(restrictedOdd.isRestricted)
    }

    @Test
    fun honorsExemptionsForElectricHybridMotoSolidarioAndNight() {
        val evenPeak = TimeScenario.PEAK_MORNING

        assertFalse(
            PicoYPlacaEvaluator.evaluate(
                VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.ELECTRIC_CAR),
                evenPeak,
            ).isRestricted,
        )
        assertFalse(
            PicoYPlacaEvaluator.evaluate(
                VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.HYBRID_CAR),
                evenPeak,
            ).isRestricted,
        )
        assertFalse(
            PicoYPlacaEvaluator.evaluate(
                VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.MOTORCYCLE),
                evenPeak,
            ).isRestricted,
        )
        assertFalse(
            PicoYPlacaEvaluator.evaluate(
                VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.GASOLINE_CAR, hasPicoYPlacaSolidario = true),
                evenPeak,
            ).isRestricted,
        )
        assertFalse(
            PicoYPlacaEvaluator.evaluate(
                VehicleProfile(plateLastDigit = 4, vehicleType = VehicleType.GASOLINE_CAR),
                TimeScenario.NIGHT_SAFE,
            ).isRestricted,
        )
    }
}
