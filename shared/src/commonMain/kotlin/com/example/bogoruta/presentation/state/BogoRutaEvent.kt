package com.example.bogoruta.presentation.state

import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.presentation.components.MapLayerVisibility

/**
 * Eventos unidireccionales (UDF / MVI-lite) disparados por la interfaz de usuario
 * y procesados exclusivamente por BogoRutaViewModel.
 */
sealed interface BogoRutaEvent {
    data class SelectTab(val tab: BogoTab) : BogoRutaEvent
    data object ToggleTheme : BogoRutaEvent
    data class TogglePrivacyMode(val enabled: Boolean) : BogoRutaEvent
    data class SelectOrigin(val nodeId: String) : BogoRutaEvent
    data class SelectDestination(val nodeId: String) : BogoRutaEvent
    data object SwapEndpoints : BogoRutaEvent
    data class SelectProfile(val profile: RoutingProfile) : BogoRutaEvent
    data class SelectScenario(val scenario: TimeScenario) : BogoRutaEvent
    data class UpdateVehicle(val vehicle: VehicleProfile) : BogoRutaEvent
    data class ToggleCustomWeights(val enabled: Boolean) : BogoRutaEvent
    data class UpdateWeights(val weights: BsreWeights) : BogoRutaEvent
    data object ResetWeights : BogoRutaEvent
    data class UpdateMapLayers(val layers: MapLayerVisibility) : BogoRutaEvent
    data class InspectCorridorOnMap(val originId: String, val destinationId: String) : BogoRutaEvent
}
