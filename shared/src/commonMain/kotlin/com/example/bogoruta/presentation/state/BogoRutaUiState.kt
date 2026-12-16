package com.example.bogoruta.presentation.state

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bogoruta.core.security.SecurityAuditReport
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.PicoYPlacaStatus
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.MapLayerVisibility

enum class BogoTab(
    val label: String,
    val icon: ImageVector,
) {
    ROUTES("Rutas", BogoIcons.Route),
    DATA("Datos", BogoIcons.Database),
    VEHICLE("Vehículo", BogoIcons.Car),
    ENGINE("Motor", BogoIcons.Engine),
}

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
    val catalog: BogotaCatalogSnapshot = BogotaCatalogSnapshot.EMPTY,
    val activeRoute: RouteResult? = null,
    val comparisonRoute: RouteResult? = null,
    val benchmarks: List<CorridorBenchmarkItem> = emptyList(),
    val picoYPlacaStatus: PicoYPlacaStatus? = null,
    val securityAudit: SecurityAuditReport? = null,
)
