package com.example.bogoruta.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.FleetMapOverlayRoute
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot

enum class MapRenderMode(val label: String) {
    OSM_STREET("OSM Real"),
    VECTOR_OFFLINE("Vectorial"),
}

/**
 * Mapa híbrido multiplataforma de Bogotá D.C.:
 * - Android: OpenStreetMap callejero real (OSMDroid HTTPS) con conmutación en 1 toque a Vectorial Offline.
 * - iOS: Mapa vectorial offline interactivo.
 */
@Composable
expect fun HybridBogotaMap(
    catalog: BogotaCatalogSnapshot,
    mapMode: MapRenderMode,
    onMapModeChange: (MapRenderMode) -> Unit,
    activeRoute: RouteResult?,
    comparisonRoute: RouteResult?,
    originId: String,
    destinationId: String,
    layers: MapLayerVisibility,
    onLayersChange: (MapLayerVisibility) -> Unit,
    onNodeTapped: (RoadNode) -> Unit,
    activeIncidents: List<CitizenIncident> = emptyList(),
    fleetRoutes: List<FleetMapOverlayRoute> = emptyList(),
    userLocation: GeoPoint? = null,
    modifier: Modifier = Modifier,
)
