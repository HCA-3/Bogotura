package com.example.bogoruta.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.FleetMapOverlayRoute
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot

@Composable
actual fun HybridBogotaMap(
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
    activeIncidents: List<CitizenIncident>,
    fleetRoutes: List<FleetMapOverlayRoute>,
    userLocation: GeoPoint?,
    modifier: Modifier,
) {
    BogotaVectorMap(
        catalog = catalog,
        activeRoute = activeRoute,
        comparisonRoute = comparisonRoute,
        originId = originId,
        destinationId = destinationId,
        layers = layers,
        onLayersChange = onLayersChange,
        onNodeTapped = onNodeTapped,
        activeIncidents = activeIncidents,
        fleetRoutes = fleetRoutes,
        modifier = modifier,
    )
}
