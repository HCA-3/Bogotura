package com.example.bogoruta.presentation.state

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.core.security.SecurityAuditReport
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.PicoYPlacaStatus
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.SavedPlace
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.presentation.components.MapRenderMode

enum class BogoTab(
    val label: String,
    val icon: ImageVector,
) {
    ROUTES("Rutas", BogoIcons.Route),
    FLEET("Flota", BogoIcons.Fleet),
    DATA("Datos", BogoIcons.Database),
    VEHICLE("Vehículo", BogoIcons.Car),
    ENGINE("Motor", BogoIcons.Engine),
}

val DEFAULT_SAVED_PLACES = listOf(
    SavedPlace("fav_ucatolica", "U. Católica", "u_catolica"),
    SavedPlace("fav_aeropuerto", "Aeropuerto", "aeropuerto"),
    SavedPlace("fav_parque93", "Parque 93", "parque_93"),
    SavedPlace("fav_centro", "Plaza Bolívar", "plaza_bolivar"),
    SavedPlace("fav_salitre", "Salitre", "terminal_salitre"),
    SavedPlace("fav_unicentro", "Unicentro", "unicentro"),
)

val DEFAULT_FLEET_VEHICLES = listOf(
    FleetVehicle(
        id = "VEH-1",
        name = "Furgón Norte EV",
        plateLastDigit = 2,
        capacityKg = 1200,
        capacityVolumeM3 = 9.5,
        vehicleType = VehicleType.ELECTRIC_CAR,
        hourlyOperatingCostCop = 38_000,
        routeColorArgb = 0xFF0E9F6E, // Esmeralda
    ),
    FleetVehicle(
        id = "VEH-2",
        name = "Camión Centro-Occ.",
        plateLastDigit = 8,
        capacityKg = 2500,
        capacityVolumeM3 = 18.0,
        vehicleType = VehicleType.CARGO_TRUCK,
        hourlyOperatingCostCop = 56_000,
        routeColorArgb = 0xFF0284C7, // Azul Troncal
    ),
    FleetVehicle(
        id = "VEH-3",
        name = "Van Híbrida Express",
        plateLastDigit = 4,
        capacityKg = 900,
        capacityVolumeM3 = 7.0,
        vehicleType = VehicleType.HYBRID_CAR,
        hourlyOperatingCostCop = 36_000,
        routeColorArgb = 0xFF7C3AED, // Violeta
    ),
)

val DEFAULT_DELIVERY_STOPS = listOf(
    DeliveryStop("ENT-1", "parque_93", "Zona Norte · Parque 93", demandKg = 450, demandVolumeM3 = 3.2, windowStartHour = 7, windowEndHour = 12),
    DeliveryStop("ENT-2", "unicentro", "Usaquén · Unicentro", demandKg = 520, demandVolumeM3 = 3.8, windowStartHour = 8, windowEndHour = 13),
    DeliveryStop("ENT-3", "aeropuerto", "Carga · El Dorado", demandKg = 850, demandVolumeM3 = 6.2, windowStartHour = 7, windowEndHour = 12),
    DeliveryStop("ENT-4", "banderas", "Kennedy · Banderas", demandKg = 780, demandVolumeM3 = 5.4, windowStartHour = 8, windowEndHour = 14),
    DeliveryStop("ENT-5", "plaza_bolivar", "Centro Histórico", demandKg = 380, demandVolumeM3 = 2.6, windowStartHour = 7, windowEndHour = 11),
    DeliveryStop("ENT-6", "boyaca_80", "Titán Plaza · Cl 80", demandKg = 640, demandVolumeM3 = 4.5, windowStartHour = 9, windowEndHour = 15),
)

data class BogoRutaUiState(
    val darkTheme: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val termsAccepted: Boolean = false,
    val acceptedTermsVersion: String = "",
    val showSettingsDialog: Boolean = false,
    val privacyMode: Boolean = false,
    val voiceGuidanceEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val userGpsLocation: GeoPoint? = null,
    val gpsStatusMessage: String? = null,
    val activeTab: BogoTab = BogoTab.ROUTES,
    val originId: String = "u_catolica",
    val destinationId: String = "aeropuerto",
    val customOriginLabel: String? = null,
    val customDestinationLabel: String? = null,
    val selectedProfile: RoutingProfile = RoutingProfile.BALANCED,
    val selectedScenario: TimeScenario = TimeScenario.PEAK_MORNING,
    val vehicle: VehicleProfile = VehicleProfile(plateLastDigit = 4),
    val useCustomWeights: Boolean = false,
    val customWeights: BsreWeights = RoutingProfile.BALANCED.weights,
    val mapLayers: MapLayerVisibility = MapLayerVisibility(),
    val mapMode: MapRenderMode = MapRenderMode.OSM_STREET,
    val isNavigating: Boolean = false,
    val activeNavigationStepIndex: Int = 0,
    val savedPlaces: List<SavedPlace> = DEFAULT_SAVED_PLACES,
    val activeIncidents: List<CitizenIncident> = emptyList(),
    val fleetDepotId: String = "corferias",
    val fleetVehicles: List<FleetVehicle> = DEFAULT_FLEET_VEHICLES,
    val deliveryStops: List<DeliveryStop> = DEFAULT_DELIVERY_STOPS,
    val selectedFleetVehicleId: String? = null,
    val fleetResult: FleetOptimizationResult? = null,
    val catalog: BogotaCatalogSnapshot = BogotaCatalogSnapshot.EMPTY,
    val activeRoute: RouteResult? = null,
    val comparisonRoute: RouteResult? = null,
    val benchmarks: List<CorridorBenchmarkItem> = emptyList(),
    val picoYPlacaStatus: PicoYPlacaStatus? = null,
    val securityAudit: SecurityAuditReport? = null,
)
