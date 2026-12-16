package com.example.bogoruta.domain.usecase

import com.example.bogoruta.domain.engine.PicoYPlacaEvaluator
import com.example.bogoruta.domain.model.PicoYPlacaStatus
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile

/**
 * Caso de uso: evaluar el estado normativo de Pico y Placa en Bogotá D.C.
 */
class EvaluatePicoYPlacaUseCase {
    operator fun invoke(
        vehicle: VehicleProfile,
        scenario: TimeScenario,
    ): PicoYPlacaStatus = PicoYPlacaEvaluator.evaluate(vehicle, scenario)
}
