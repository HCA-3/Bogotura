package com.example.bogoruta.presentation.state

import com.example.bogoruta.core.network.GeocodedPlace
import com.example.bogoruta.core.platform.PersistedSettings
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.IncidentType
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.presentation.components.MapRenderMode

/**
 * Eventos unidireccionales (UDF) disparados por la interfaz de usuario
 * y procesados exclusivamente por BogoRutaViewModel.
 */
sealed interface BogoRutaEvent {
    data class SelectTab(val tab: BogoTab) : BogoRutaEvent
    data object ToggleTheme : BogoRutaEvent
    data class SelectThemeMode(val mode: AppThemeMode) : BogoRutaEvent
    data class SelectLanguage(val language: AppLanguage) : BogoRutaEvent
    data object AcceptTerms : BogoRutaEvent
    data class ToggleSettingsDialog(val open: Boolean) : BogoRutaEvent
    data class TogglePrivacyMode(val enabled: Boolean) : BogoRutaEvent
    data class ToggleVoiceGuidance(val enabled: Boolean) : BogoRutaEvent
    data class ApplyPersistedSettings(val settings: PersistedSettings) : BogoRutaEvent
    data class ApplyGpsLocation(val point: GeoPoint?, val message: String) : BogoRutaEvent
    data class OnLiveGpsUpdate(val point: GeoPoint) : BogoRutaEvent
    data class CompleteOnboarding(val plateDigit: Int, val vehicleType: VehicleType, val profile: RoutingProfile) : BogoRutaEvent
    data object SkipOnboarding : BogoRutaEvent
    data class SelectGeocodedPlace(val isOrigin: Boolean, val place: GeocodedPlace) : BogoRutaEvent
    data class SelectFleetVehicleFilter(val vehicleId: String?) : BogoRutaEvent

    // Ruteo punto a punto y Modo Conducción Activa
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
    data class SelectMapMode(val mode: MapRenderMode) : BogoRutaEvent
    data class InspectCorridorOnMap(val originId: String, val destinationId: String) : BogoRutaEvent

    data object StartNavigation : BogoRutaEvent
    data object NextNavigationStep : BogoRutaEvent
    data object PreviousNavigationStep : BogoRutaEvent
    data object StopNavigation : BogoRutaEvent

    // Reportes ciudadanos en vivo (crowdsourcing)
    data class ReportIncident(val nodeId: String, val type: IncidentType, val note: String = "") : BogoRutaEvent
    data class DismissIncident(val incidentId: String) : BogoRutaEvent

    // Coordinación de flotas multi-vehículo con capacidad 2D y ventanas (CVRPTW)
    data class SelectFleetDepot(val nodeId: String) : BogoRutaEvent
    data class AddFleetVehicle(
        val name: String,
        val plateDigit: Int,
        val capacityKg: Int,
        val capacityVolumeM3: Double,
        val hourlyCostCop: Int,
        val type: VehicleType,
    ) : BogoRutaEvent
    data class RemoveFleetVehicle(val vehicleId: String) : BogoRutaEvent
    data class AddDeliveryStop(
        val nodeId: String,
        val clientName: String,
        val demandKg: Int,
        val demandVolumeM3: Double,
        val windowStartHour: Int,
        val windowEndHour: Int,
    ) : BogoRutaEvent
    data class RemoveDeliveryStop(val stopId: String) : BogoRutaEvent
}
