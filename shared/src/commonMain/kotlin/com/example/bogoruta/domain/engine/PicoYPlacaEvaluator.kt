package com.example.bogoruta.domain.engine

import com.example.bogoruta.domain.model.PicoYPlacaStatus
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile

/**
 * Evaluador normativo de Pico y Placa en Bogotá D.C. (Decretos Secretaría Distrital de Movilidad).
 * - Horario: Lunes a viernes de 06:00 a 21:00.
 * - Días pares: circulan placas terminadas en 6, 7, 8, 9, 0 (restringidas: 1, 2, 3, 4, 5).
 * - Días impares: circulan placas terminadas en 1, 2, 3, 4, 5 (restringidas: 6, 7, 8, 9, 0).
 * - Exenciones: Vehículos eléctricos, híbridos, motocicletas y Pico y Placa Solidario activo.
 */
object PicoYPlacaEvaluator {

    private val restrictedOnEvenDays = listOf(1, 2, 3, 4, 5)
    private val restrictedOnOddDays = listOf(6, 7, 8, 9, 0)

    fun evaluate(vehicle: VehicleProfile, scenario: TimeScenario): PicoYPlacaStatus {
        val digit = vehicle.plateLastDigit.coerceIn(0, 9)
        val isEvenDay = scenario.dayOfMonth % 2 == 0
        val restrictedDigits = if (isEvenDay) restrictedOnEvenDays else restrictedOnOddDays
        val inRestrictedHours = scenario.isWeekday && scenario.hour24 in 6..20

        if (!inRestrictedHours) {
            val reason = if (!scenario.isWeekday) {
                "Fin de semana / festivo sin restricción de Pico y Placa."
            } else {
                "Horario nocturno (21:00 – 06:00) sin restricción vigente."
            }
            return PicoYPlacaStatus(
                isRestricted = false,
                title = "Circulación Libre",
                detail = reason,
                restrictedDigits = emptyList(),
                nextFreeWindow = "Activo todo el bloque horario actual",
                parkAndRideRecommended = false,
            )
        }

        if (vehicle.vehicleType.exemptPicoYPlaca) {
            return PicoYPlacaStatus(
                isRestricted = false,
                title = "Exento por Tipo de Vehículo",
                detail = "${vehicle.vehicleType.label} exento de Pico y Placa en Bogotá D.C.",
                restrictedDigits = restrictedDigits,
                nextFreeWindow = "Sin restricción (exención permanente)",
                parkAndRideRecommended = false,
            )
        }

        if (vehicle.hasPicoYPlacaSolidario) {
            return PicoYPlacaStatus(
                isRestricted = false,
                title = "Exento · Pico y Placa Solidario",
                detail = "Permiso solidario activo para placa terminada en $digit.",
                restrictedDigits = restrictedDigits,
                nextFreeWindow = "Permiso vigente en franja 06:00 – 21:00",
                parkAndRideRecommended = false,
            )
        }

        val isPlateBlocked = digit in restrictedDigits
        return if (isPlateBlocked) {
            val dayLabel = if (isEvenDay) "día par (${scenario.dayOfMonth})" else "día impar (${scenario.dayOfMonth})"
            PicoYPlacaStatus(
                isRestricted = true,
                title = "Restricción Activa (Placa $digit)",
                detail = "En $dayLabel no pueden circular placas terminadas en ${restrictedDigits.joinToString("-")}. Se recomienda Park & Ride o Pico y Placa Solidario.",
                restrictedDigits = restrictedDigits,
                nextFreeWindow = "Hoy a partir de las 21:00 o mañana desde las 06:00",
                parkAndRideRecommended = true,
            )
        } else {
            val dayLabel = if (isEvenDay) "día par (${scenario.dayOfMonth})" else "día impar (${scenario.dayOfMonth})"
            PicoYPlacaStatus(
                isRestricted = false,
                title = "Habilitado para Circular (Placa $digit)",
                detail = "En $dayLabel tu placa terminada en $digit tiene libre circulación en Bogotá.",
                restrictedDigits = restrictedDigits,
                nextFreeWindow = "Libre circulación todo el día de hoy",
                parkAndRideRecommended = scenario.trafficFactor >= 1.40,
            )
        }
    }
}
