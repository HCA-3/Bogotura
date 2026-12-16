package com.example.bogoruta.domain.usecase

import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile

data class SmartRouteEvaluation(
    val activeRoute: RouteResult?,
    val comparisonFastestRoute: RouteResult?,
)

/**
 * Caso de uso: calcular la ruta multicriterio BSRE seleccionada junto con
 * la ruta convencional de referencia ("Solo Tiempo") para comparación directa.
 */
class CalculateSmartRouteUseCase(
    private val engine: BsreRoutingEngine,
) {
    operator fun invoke(
        originId: String,
        destinationId: String,
        profile: RoutingProfile,
        vehicle: VehicleProfile,
        scenario: TimeScenario,
        customWeights: BsreWeights? = null,
        activeIncidents: List<CitizenIncident> = emptyList(),
    ): SmartRouteEvaluation {
        val active = engine.calculateRoute(
            originId = originId,
            destinationId = destinationId,
            profile = profile,
            vehicle = vehicle,
            scenario = scenario,
            customWeights = customWeights,
            activeIncidents = activeIncidents,
        )
        val comparison = engine.calculateRoute(
            originId = originId,
            destinationId = destinationId,
            profile = RoutingProfile.FASTEST_CONVENTIONAL,
            vehicle = vehicle,
            scenario = scenario,
            activeIncidents = activeIncidents,
        )
        return SmartRouteEvaluation(
            activeRoute = active,
            comparisonFastestRoute = comparison,
        )
    }
}
