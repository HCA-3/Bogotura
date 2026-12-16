package com.example.bogoruta.presentation.state

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bogoruta.core.security.SecurityAuditReport
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.FleetVehicle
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
    FleetVehicle("VEH-1", "Furgón Norte EV", plateLastDigit = 2, capacityKg = 1200, vehicleType = VehicleType.ELECTRIC_CAR),
    FleetVehicle("VEH-2", "Camión Centro-Occ.", plateLastDigit = 8, capacityKg = 2500, vehicleType = VehicleType.CARGO_TRUCK),
    FleetVehicle("VEH-3", "Van Híbrida Express", plateLastDigit = 4, capacityKg = 900, vehicleType = VehicleType.HYBRID_CAR),
)

val DEFAULT_DELIVERY_STOPS = listOf(
    DeliveryStop("ENT-1", "parque_93", "Zona Norte · Parque 93", demandKg = 450),
    DeliveryStop("ENT-2", "unicentro", "Usaquén · Unicentro", demandKg = 520),
    DeliveryStop("ENT-3", "aeropuerto", "Carga · El Dorado", demandKg = 850),
    DeliveryStop("ENT-4", "banderas", "Kennedy · Banderas", demandKg = 780),
    DeliveryStop("ENT-5", "plaza_bolivar", "Centro Histórico", demandKg = 380),
    DeliveryStop("ENT-6", "boyaca_80", "Titán Plaza · Cl 80", demandKg = 640),
)

data class BogoRutaUiState(
    val darkTheme: Boolean = false,
    val privacyMode: Boolean = false,
    val activeTab: BogoTab = BogoTab.ROUTES,
    val originId: String = "u_catolica",
    val destinationId: String = "aeropuerto",
    val selectedProfile: RoutingProfile = RoutingProfile.BALANCED,
    val selectedScenario: TimeScenario = TimeScenario.PEAK_MORNING,
    val vehicle: VehicleProfile = VehicleProfile(plateLastDigit = 4),
    val useCustomWeights: Boolean = false,
    val customWeights: BsreWeights = RoutingProfile.BALANCED.weights,
    val mapLayers: MapLayerVisibility = MapLayerVisibility(),
    val isNavigating: Boolean = false,
    val activeNavigationStepIndex: Int = 0,
    val savedPlaces: List<SavedPlace> = DEFAULT_SAVED_PLACES,
    val activeIncidents: List<CitizenIncident> = emptyList(),
    val fleetDepotId: String = "corferias",
    val fleetVehicles: List<FleetVehicle> = DEFAULT_FLEET_VEHICLES,
    val deliveryStops: List<DeliveryStop> = DEFAULT_DELIVERY_STOPS,
    val fleetResult: FleetOptimizationResult? = null,
    val catalog: BogotaCatalogSnapshot = BogotaCatalogSnapshot.EMPTY,
    val activeRoute: RouteResult? = null,
    val comparisonRoute: RouteResult? = null,
    val benchmarks: List<CorridorBenchmarkItem> = emptyList(),
    val picoYPlacaStatus: PicoYPlacaStatus? = null,
    val securityAudit: SecurityAuditReport? = null,
)
