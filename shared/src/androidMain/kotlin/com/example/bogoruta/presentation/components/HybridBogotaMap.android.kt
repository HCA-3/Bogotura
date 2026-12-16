package com.example.bogoruta.presentation.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bogoruta.core.network.BogotaStreetServices
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.FleetMapOverlayRoute
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.theme.BogoColors
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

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
    Box(modifier = modifier) {
        if (mapMode == MapRenderMode.VECTOR_OFFLINE) {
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
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            OsmBogotaStreetMap(
                catalog = catalog,
                activeRoute = activeRoute,
                comparisonRoute = comparisonRoute,
                originId = originId,
                destinationId = destinationId,
                layers = layers,
                onLayersChange = onLayersChange,
                activeIncidents = activeIncidents,
                fleetRoutes = fleetRoutes,
                userLocation = userLocation,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Conmutador flotante en 1 toque: OSM Real <-> Vectorial Offline
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
            shape = RoundedCornerShape(50),
            color = BogoColors.Navy.copy(alpha = 0.92f),
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                MapRenderMode.entries.forEach { mode ->
                    val selected = mode == mapMode
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) BogoColors.Gold else Color.Transparent,
                        modifier = Modifier.clickable { onMapModeChange(mode) },
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) BogoColors.Navy else Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmBogotaStreetMap(
    catalog: BogotaCatalogSnapshot,
    activeRoute: RouteResult?,
    comparisonRoute: RouteResult?,
    originId: String,
    destinationId: String,
    layers: MapLayerVisibility,
    onLayersChange: (MapLayerVisibility) -> Unit,
    activeIncidents: List<CitizenIncident>,
    fleetRoutes: List<FleetMapOverlayRoute>,
    userLocation: GeoPoint?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Configurar caché privado de OSMDroid (sin permisos externos) y User-Agent oficial
    val mapView = remember(context) {
        val cfg = Configuration.getInstance()
        val cacheBase = File(context.cacheDir, "osmdroid")
        val tileCache = File(cacheBase, "tiles")
        cacheBase.mkdirs()
        tileCache.mkdirs()
        cfg.osmdroidBasePath = cacheBase
        cfg.osmdroidTileCache = tileCache
        cfg.userAgentValue = "BogoRuta/2.0 (Android; Bogota Smart Routing)"

        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(11.7)
            controller.setCenter(OsmGeoPoint(4.6520, -74.0920))
        }
    }

    // Obtener trazado curvo real calle por calle (OSRM HTTPS) respetando los waypoints BSRE
    var activeStreetPoints by remember { mutableStateOf<List<GeoPoint>?>(null) }
    var fleetStreetPolylines by remember { mutableStateOf<Map<String, List<GeoPoint>>>(emptyMap()) }

    val activeNodeKey = remember(activeRoute) { activeRoute?.nodes?.joinToString(",") { it.id } ?: "" }
    LaunchedEffect(activeNodeKey) {
        activeStreetPoints = null
        val waypoints = activeRoute?.nodes?.map { it.location }.orEmpty()
        if (waypoints.size >= 2) {
            activeStreetPoints = BogotaStreetServices.fetchStreetGeometry(waypoints)
        }
    }

    val fleetKey = remember(fleetRoutes) {
        fleetRoutes.joinToString("|") { fr -> "${fr.vehicleId}:${fr.nodes.joinToString(",") { it.id }}" }
    }
    LaunchedEffect(fleetKey) {
        if (fleetRoutes.isEmpty()) {
            fleetStreetPolylines = emptyMap()
        } else {
            val resolved = mutableMapOf<String, List<GeoPoint>>()
            for (fr in fleetRoutes) {
                val wps = fr.nodes.map { it.location }
                if (wps.size >= 2) {
                    BogotaStreetServices.fetchStreetGeometry(wps)?.let { pts ->
                        resolved[fr.vehicleId] = pts
                    }
                }
            }
            fleetStreetPolylines = resolved
        }
    }

    // Auto-zoom inteligente para encuadrar la ruta activa o toda la flota en OSM
    val focusPoints = remember(activeRoute, fleetRoutes, userLocation) {
        val pts = mutableListOf<OsmGeoPoint>()
        activeRoute?.nodes?.forEach { pts += OsmGeoPoint(it.location.lat, it.location.lon) }
        fleetRoutes.forEach { fr -> fr.nodes.forEach { pts += OsmGeoPoint(it.location.lat, it.location.lon) } }
        userLocation?.let { pts += OsmGeoPoint(it.lat, it.lon) }
        pts
    }

    LaunchedEffect(focusPoints) {
        if (focusPoints.size >= 2) {
            val minLat = focusPoints.minOf { it.latitude }
            val maxLat = focusPoints.maxOf { it.latitude }
            val minLon = focusPoints.minOf { it.longitude }
            val maxLon = focusPoints.maxOf { it.longitude }
            val latPad = ((maxLat - minLat) * 0.22).coerceAtLeast(0.012)
            val lonPad = ((maxLon - minLon) * 0.22).coerceAtLeast(0.012)
            val bbox = BoundingBox(maxLat + latPad, maxLon + lonPad, minLat - latPad, minLon - lonPad)
            mapView.post {
                runCatching { mapView.zoomToBoundingBox(bbox, true, 48) }
            }
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val routeColorInt = when (activeRoute?.profile) {
        RoutingProfile.SAFE_DRIVING -> BogoColors.SafeEmerald.toArgb()
        RoutingProfile.ECO_ELECTRIC -> BogoColors.EcoTeal.toArgb()
        RoutingProfile.PAVEMENT_CARE -> BogoColors.TransitBlue.toArgb()
        RoutingProfile.ZERO_FINES -> BogoColors.CicloviaViolet.toArgb()
        RoutingProfile.FASTEST_CONVENTIONAL -> BogoColors.WarningAmber.toArgb()
        else -> BogoColors.Navy.toArgb()
    }

    // Íconos circulares livianos en memoria para marcadores OSM
    val icons = remember(context) {
        mapOf(
            "origin" to makeDotDrawable(context, BogoColors.SafeEmerald.toArgb(), 15, true),
            "dest" to makeDotDrawable(context, BogoColors.Gold.toArgb(), 16, true),
            "camera" to makeDotDrawable(context, BogoColors.GoldDark.toArgb(), 8, true),
            "camera30" to makeDotDrawable(context, BogoColors.AlertCrimson.toArgb(), 8, true),
            "hotspot" to makeDotDrawable(context, android.graphics.Color.argb(170, 220, 38, 38), 11, false),
            "pmt" to makeDotDrawable(context, BogoColors.WarningAmber.toArgb(), 10, true),
            "tm" to makeDotDrawable(context, BogoColors.TransitBlue.toArgb(), 7, false),
            "cgt" to makeDotDrawable(context, BogoColors.EcoTeal.toArgb(), 8, true),
            "incident" to makeDotDrawable(context, BogoColors.AlertCrimson.toArgb(), 13, true),
            "gps" to makeDotDrawable(context, android.graphics.Color.rgb(37, 99, 235), 14, true),
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, BogoColors.BorderLight, RoundedCornerShape(20.dp)),
    ) {
        AndroidView(
            factory = { mapView },
            update = { mv ->
                mv.overlays.clear()

                // 1. Ciclovía Recreativa (16 corredores reales)
                if (layers.showCiclovia) {
                    catalog.cicloviaCorridors.forEach { cc ->
                        if (cc.polyline.size >= 2) {
                            val line = Polyline(mv).apply {
                                setPoints(cc.polyline.map { OsmGeoPoint(it.lat, it.lon) })
                                outlinePaint.color = BogoColors.CicloviaViolet.copy(alpha = 0.75f).toArgb()
                                outlinePaint.strokeWidth = 7f
                                title = "Ciclovía · ${cc.name}"
                            }
                            mv.overlays.add(line)
                        }
                    }
                }

                // 2. Ruta de comparación convencional ("Solo Tiempo")
                if (comparisonRoute != null && comparisonRoute.nodes.size >= 2 &&
                    comparisonRoute.nodes.map { it.id } != activeRoute?.nodes?.map { it.id }
                ) {
                    val compLine = Polyline(mv).apply {
                        setPoints(comparisonRoute.nodes.map { OsmGeoPoint(it.location.lat, it.location.lon) })
                        outlinePaint.color = android.graphics.Color.argb(175, 100, 116, 139)
                        outlinePaint.strokeWidth = 8f
                        title = "Referencia Solo Tiempo"
                    }
                    mv.overlays.add(compLine)
                }

                // 3. Ruta BSRE Activa (con geometría real calle por calle si hay red, o arcos BSRE offline)
                if (activeRoute != null && activeRoute.nodes.size >= 2) {
                    val drawPts = activeStreetPoints ?: activeRoute.nodes.map { it.location }
                    val mainLine = Polyline(mv).apply {
                        setPoints(drawPts.map { OsmGeoPoint(it.lat, it.lon) })
                        outlinePaint.color = routeColorInt
                        outlinePaint.strokeWidth = 12f
                        title = activeRoute.profile.title
                    }
                    mv.overlays.add(mainLine)
                }

                // 4. Rutas de Flota Multi-Vehículo (CVRPTW) en colores propios siguiendo calles reales
                fleetRoutes.forEach { fr ->
                    if (fr.nodes.size >= 2) {
                        val drawPts = fleetStreetPolylines[fr.vehicleId] ?: fr.nodes.map { it.location }
                        val fLine = Polyline(mv).apply {
                            setPoints(drawPts.map { OsmGeoPoint(it.lat, it.lon) })
                            outlinePaint.color = Color(fr.colorArgb).toArgb()
                            outlinePaint.strokeWidth = 10f
                            title = fr.vehicleName
                        }
                        mv.overlays.add(fLine)
                    }
                }

                // 5. Hotspots IPAT (30 clústeres reales)
                if (layers.showHotspots) {
                    catalog.crashHotspots.forEach { hs ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(hs.location.lat, hs.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = icons["hotspot"]
                                title = "${hs.id} · ${hs.name}"
                                snippet = "${hs.locality}: ${hs.totalCrashes} siniestros (${hs.fatalCrashes} fatales)"
                            }
                        )
                    }
                }

                // 6. Cámaras Salvavidas SDM (128 puntos reales)
                if (layers.showCameras) {
                    catalog.speedCameras.forEach { cam ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(cam.location.lat, cam.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = if (cam.speedLimitKmh <= 30) icons["camera30"] else icons["camera"]
                                title = "Cámara ${cam.speedLimitKmh} km/h"
                                snippet = "${cam.address} (${cam.corridor})"
                            }
                        )
                    }
                }

                // 7. Obras PMT (8 zonas Metro L1 / IDU)
                if (layers.showRoadWorks) {
                    catalog.roadWorksPmt.forEach { rw ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(rw.location.lat, rw.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = icons["pmt"]
                                title = rw.name
                                snippet = "${rw.entity} · Impacto ${rw.impactLevel}"
                            }
                        )
                    }
                }

                // 8. Estaciones TransMilenio (muestra limpia cuando se activa)
                if (layers.showTransMilenio) {
                    catalog.transitStations.forEach { st ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(st.location.lat, st.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = icons["tm"]
                                title = "TM · ${st.name}"
                                snippet = "Troncal ${st.trunkLine} · ${st.address}"
                            }
                        )
                    }
                }

                // 9. Sensores CGT (20 estaciones)
                if (layers.showCgtSensors) {
                    catalog.trafficSensors.forEach { s ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(s.location.lat, s.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = icons["cgt"]
                                title = "CGT · ${s.name}"
                                snippet = "${s.address} (${s.locality})"
                            }
                        )
                    }
                }

                // 10. Incidentes Ciudadanos en vivo
                activeIncidents.forEach { inc ->
                    val node = catalog.nodesById[inc.nodeId] ?: return@forEach
                    mv.overlays.add(
                        Marker(mv).apply {
                            position = OsmGeoPoint(node.location.lat, node.location.lon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = icons["incident"]
                            title = "⚠ ${inc.type.label}"
                            snippet = "Reportado en ${inc.nodeName}"
                        }
                    )
                }

                // 11. Ubicación GPS real del usuario si está disponible
                userLocation?.let { gps ->
                    mv.overlays.add(
                        Marker(mv).apply {
                            position = OsmGeoPoint(gps.lat, gps.lon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = icons["gps"]
                            title = "Mi Ubicación GPS"
                            snippet = "Bogotá D.C."
                        }
                    )
                }

                // 12. Pines de Origen y Destino
                catalog.nodesById[originId]?.let { orig ->
                    mv.overlays.add(
                        Marker(mv).apply {
                            position = OsmGeoPoint(orig.location.lat, orig.location.lon)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = icons["origin"]
                            title = "Origen / Depósito: ${orig.name}"
                        }
                    )
                }
                if (destinationId != originId) {
                    catalog.nodesById[destinationId]?.let { dest ->
                        mv.overlays.add(
                            Marker(mv).apply {
                                position = OsmGeoPoint(dest.location.lat, dest.location.lon)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = icons["dest"]
                                title = "Destino: ${dest.name}"
                            }
                        )
                    }
                }

                mv.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Controles de Zoom OSM (+ / - / Centrar Bogotá)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OsmZoomBtn("+") { mapView.controller.zoomIn() }
            OsmZoomBtn("−") { mapView.controller.zoomOut() }
            OsmZoomBtn("⌖") {
                mapView.controller.setZoom(11.7)
                mapView.controller.animateTo(OsmGeoPoint(4.6520, -74.0920))
            }
        }

        // Barra inferior de capas activables sobre OSM
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.92f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OsmLayerChip("Cámaras (128)", layers.showCameras, BogoColors.GoldDark) {
                onLayersChange(layers.copy(showCameras = !layers.showCameras))
            }
            OsmLayerChip("IPAT", layers.showHotspots, BogoColors.AlertCrimson) {
                onLayersChange(layers.copy(showHotspots = !layers.showHotspots))
            }
            OsmLayerChip("Obras PMT", layers.showRoadWorks, BogoColors.WarningAmber) {
                onLayersChange(layers.copy(showRoadWorks = !layers.showRoadWorks))
            }
            OsmLayerChip("TransMilenio", layers.showTransMilenio, BogoColors.TransitBlue) {
                onLayersChange(layers.copy(showTransMilenio = !layers.showTransMilenio))
            }
            OsmLayerChip("Ciclovía", layers.showCiclovia, BogoColors.CicloviaViolet) {
                onLayersChange(layers.copy(showCiclovia = !layers.showCiclovia))
            }
            OsmLayerChip("CGT", layers.showCgtSensors, BogoColors.EcoTeal) {
                onLayersChange(layers.copy(showCgtSensors = !layers.showCgtSensors))
            }
        }
    }
}

@Composable
private fun OsmZoomBtn(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = label, color = BogoColors.Navy, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun OsmLayerChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(1.dp, if (active) accent else BogoColors.BorderLight, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) accent else BogoColors.BorderLight),
        )
        Text(
            text = label,
            color = if (active) accent else BogoColors.TextMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

private fun makeDotDrawable(
    context: android.content.Context,
    fillColor: Int,
    radiusDp: Int,
    whiteBorder: Boolean,
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val rPx = (radiusDp * density * 0.55f).toInt().coerceAtLeast(6)
    val size = rPx * 2 + 6
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (whiteBorder) {
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(cx, cy, rPx.toFloat(), paint)
        paint.color = fillColor
        canvas.drawCircle(cx, cy, (rPx - 2.5f).coerceAtLeast(3f), paint)
    } else {
        paint.color = fillColor
        canvas.drawCircle(cx, cy, rPx.toFloat(), paint)
    }
    return BitmapDrawable(context.resources, bmp)
}
