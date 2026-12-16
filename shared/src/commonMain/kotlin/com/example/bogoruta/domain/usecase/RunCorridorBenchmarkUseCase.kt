package com.example.bogoruta.domain.usecase

import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile

/**
 * Caso de uso: ejecutar la evaluación comparativa experimental sobre los corredores
 * críticos de Bogotá definidos en la Sección 7 del trabajo de grado.
 */
class RunCorridorBenchmarkUseCase(
    private val engine: BsreRoutingEngine,
) {
    operator fun invoke(
        vehicle: VehicleProfile,
        scenario: TimeScenario,
    ): List<CorridorBenchmarkItem> = engine.evaluateThesisCorridors(vehicle, scenario)
}
