package com.example.bogoruta.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.FleetMapOverlayRoute
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.RoadHierarchy
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.hypot

data class MapLayerVisibility(
    val showCameras: Boolean = true,
    val showHotspots: Boolean = true,
    val showRoadWorks: Boolean = true,
    val showTransMilenio: Boolean = false,
    val showCiclovia: Boolean = false,
    val showCgtSensors: Boolean = false,
)

private const val MIN_LAT = 4.552
private const val MAX_LAT = 4.775
private const val MIN_LON = -74.205
private const val MAX_LON = -74.010

@Composable
fun BogotaVectorMap(
    catalog: BogotaCatalogSnapshot,
    activeRoute: RouteResult?,
    comparisonRoute: RouteResult?,
    originId: String,
    destinationId: String,
    layers: MapLayerVisibility,
    onLayersChange: (MapLayerVisibility) -> Unit,
    onNodeTapped: (RoadNode) -> Unit,
    activeIncidents: List<CitizenIncident> = emptyList(),
    fleetRoutes: List<FleetMapOverlayRoute> = emptyList(),
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var inspectedNode by remember { mutableStateOf<RoadNode?>(null) }

    val nodes = catalog.nodes
    val segments = catalog.segments
    val nodesById = catalog.nodesById

    val activeRouteColor = when (activeRoute?.profile) {
        RoutingProfile.SAFE_DRIVING -> BogoColors.SafeEmerald
        RoutingProfile.ECO_ELECTRIC -> BogoColors.EcoTeal
        RoutingProfile.PAVEMENT_CARE -> BogoColors.TransitBlue
        RoutingProfile.ZERO_FINES -> BogoColors.CicloviaViolet
        RoutingProfile.FASTEST_CONVENTIONAL -> BogoColors.WarningAmber
        else -> BogoColors.Navy
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BogoColors.MapBackground)
            .border(1.dp, BogoColors.BorderLight, RoundedCornerShape(20.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val newZoom = (zoom * gestureZoom).coerceIn(1f, 3.6f)
                        zoom = newZoom
                        val maxPan = 260f * (newZoom - 1f)
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPan, maxPan),
                            y = (panOffset.y + pan.y).coerceIn(-maxPan, maxPan),
                        )
                    }
                }
                .pointerInput(nodes, zoom, panOffset) {
                    detectTapGestures { tap ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        var bestNode: RoadNode? = null
                        var bestDist = 42f
                        for (node in nodes) {
                            val pt = projectGeo(node.location, w, h, zoom, panOffset)
                            val d = hypot(tap.x - pt.x, tap.y - pt.y)
                            if (d < bestDist) {
                                bestDist = d
                                bestNode = node
                            }
                        }
                        inspectedNode = bestNode
                        if (bestNode != null) {
                            onNodeTapped(bestNode)
                        }
                    }
                },
        ) {
            val w = size.width
            val h = size.height

            // 1. Cerros Orientales (franja topográfica verde en el borde oriental de Bogotá)
            val cerrosPath = Path().apply {
                val p1 = projectGeo(GeoPoint(4.78, -74.028), w, h, zoom, panOffset)
                val p2 = projectGeo(GeoPoint(4.70, -74.022), w, h, zoom, panOffset)
                val p3 = projectGeo(GeoPoint(4.63, -74.048), w, h, zoom, panOffset)
                val p4 = projectGeo(GeoPoint(4.56, -74.072), w, h, zoom, panOffset)
                moveTo(w, 0f)
                lineTo(p1.x, 0f)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                lineTo(p4.x, h)
                lineTo(w, h)
                close()
            }
            drawPath(cerrosPath, color = BogoColors.MapCerros)

            // 2. Cuadrícula geográfica sutil (WGS84 / MAGNA Bogotá)
            for (i in 1..4) {
                val gx = w * (i / 5f)
                val gy = h * (i / 5f)
                drawLine(BogoColors.MapGrid, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                drawLine(BogoColors.MapGrid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            }

            // 3. Capa Ciclovía Recreativa (16 corredores reales IDRD/IDU)
            if (layers.showCiclovia) {
                for (corridor in catalog.cicloviaCorridors) {
                    if (corridor.polyline.size < 2) continue
                    val p = Path()
                    corridor.polyline.forEachIndexed { idx, gp ->
                        val pt = projectGeo(gp, w, h, zoom, panOffset)
                        if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                    }
                    drawPath(
                        path = p,
                        color = BogoColors.CicloviaViolet.copy(alpha = 0.65f),
                        style = Stroke(width = 3.5f * zoom.coerceAtMost(1.8f), cap = StrokeCap.Round),
                    )
                }
            }

            // 4. Red Vial Arterial de Bogotá (arcos únicos no duplicados visualmente)
            val drawnPairs = HashSet<String>()
            for (seg in segments) {
                val pairKey = if (seg.fromId < seg.toId) "${seg.fromId}_${seg.toId}" else "${seg.toId}_${seg.fromId}"
                if (!drawnPairs.add(pairKey)) continue
                val fromN = nodesById[seg.fromId] ?: continue
                val toN = nodesById[seg.toId] ?: continue
                val a = projectGeo(fromN.location, w, h, zoom, panOffset)
                val b = projectGeo(toN.location, w, h, zoom, panOffset)

                val roadColor = when {
                    layers.showRoadWorks && seg.hasRoadWorkPmt -> BogoColors.WarningAmber.copy(alpha = 0.55f)
                    seg.hierarchy == RoadHierarchy.ARTERIAL_PRINCIPAL -> BogoColors.MapRoadArterial
                    else -> BogoColors.MapRoadBase
                }
                val roadWidth = if (seg.hierarchy == RoadHierarchy.ARTERIAL_PRINCIPAL) 2.4f else 1.5f
                drawLine(roadColor, a, b, strokeWidth = roadWidth * zoom.coerceAtMost(1.8f), cap = StrokeCap.Round)
            }

            // 5. Capa Hotspots de Siniestralidad IPAT (30 clústeres reales de 199.143 accidentes)
            if (layers.showHotspots) {
                for (hs in catalog.crashHotspots) {
                    val pt = projectGeo(hs.location, w, h, zoom, panOffset)
                    val radius = (7f + hs.riskScore.toFloat() * 12f) * zoom.coerceAtMost(1.8f)
                    drawCircle(
                        color = BogoColors.AlertCrimson.copy(alpha = 0.16f + hs.riskScore.toFloat() * 0.16f),
                        radius = radius,
                        center = pt,
                    )
                    drawCircle(
                        color = BogoColors.AlertCrimson.copy(alpha = 0.70f),
                        radius = 2.6f * zoom.coerceAtMost(1.6f),
                        center = pt,
                    )
                }
            }

            // 6. Capa Estaciones TransMilenio (152 estaciones troncales reales)
            if (layers.showTransMilenio) {
                for (st in catalog.transitStations) {
                    val pt = projectGeo(st.location, w, h, zoom, panOffset)
                    drawCircle(
                        color = BogoColors.TransitBlue.copy(alpha = 0.85f),
                        radius = 2.5f * zoom.coerceAtMost(1.6f),
                        center = pt,
                    )
                }
            }

            // 7. Capa Cámaras Salvavidas SDM (128 puntos reales)
            if (layers.showCameras) {
                for (cam in catalog.speedCameras) {
                    val pt = projectGeo(cam.location, w, h, zoom, panOffset)
                    val r = 3.0f * zoom.coerceAtMost(1.6f)
                    drawCircle(color = Color.White, radius = r + 1.1f, center = pt)
                    drawCircle(
                        color = if (cam.speedLimitKmh <= 30) BogoColors.AlertCrimson else BogoColors.GoldDark,
                        radius = r,
                        center = pt,
                    )
                }
            }

            // 8. Capa Sensores CGT (20 estaciones de aforo)
            if (layers.showCgtSensors) {
                for (sensor in catalog.trafficSensors) {
                    val pt = projectGeo(sensor.location, w, h, zoom, panOffset)
                    drawCircle(color = BogoColors.EcoTeal, radius = 3.5f * zoom.coerceAtMost(1.6f), center = pt)
                }
            }

            // 9. Capa Frentes de Obra PMT (Metro L1 / IDU)
            if (layers.showRoadWorks) {
                for (pmt in catalog.roadWorksPmt) {
                    val pt = projectGeo(pmt.location, w, h, zoom, panOffset)
                    val s = 5.5f * zoom.coerceAtMost(1.6f)
                    val diamond = Path().apply {
                        moveTo(pt.x, pt.y - s)
                        lineTo(pt.x + s, pt.y)
                        lineTo(pt.x, pt.y + s)
                        lineTo(pt.x - s, pt.y)
                        close()
                    }
                    drawPath(diamond, color = BogoColors.WarningAmber)
                    drawPath(diamond, color = Color.White, style = Stroke(width = 1.4f))
                }
            }

            // 10. Ruta de Comparación (Convencional "Solo Tiempo", línea punteada)
            if (comparisonRoute != null && comparisonRoute.nodes.size >= 2 &&
                comparisonRoute.nodes.map { it.id } != activeRoute?.nodes?.map { it.id }
            ) {
                val compPath = buildRoutePath(comparisonRoute.nodes, w, h, zoom, panOffset)
                drawPath(
                    path = compPath,
                    color = BogoColors.TextMuted.copy(alpha = 0.72f),
                    style = Stroke(
                        width = 4.2f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f),
                    ),
                )
            }

            // 11. Ruta Óptima BSRE Activa (con resplandor + trazo principal)
            if (activeRoute != null && activeRoute.nodes.size >= 2) {
                val routePath = buildRoutePath(activeRoute.nodes, w, h, zoom, panOffset)
                drawPath(
                    path = routePath,
                    color = activeRouteColor.copy(alpha = 0.25f),
                    style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = routePath,
                    color = activeRouteColor,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 11b. Rutas Multi-Vehículo de Flota CVRPTW en colores distintos
            for (fleetRoute in fleetRoutes) {
                if (fleetRoute.nodes.size < 2) continue
                val fColor = Color(fleetRoute.colorArgb)
                val fPath = buildRoutePath(fleetRoute.nodes, w, h, zoom, panOffset)
                drawPath(
                    path = fPath,
                    color = fColor.copy(alpha = 0.22f),
                    style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = fPath,
                    color = fColor,
                    style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // 12. Reportes ciudadanos activos (crowdsourcing en vivo)
            for (inc in activeIncidents) {
                val incNode = nodesById[inc.nodeId] ?: continue
                val pt = projectGeo(incNode.location, w, h, zoom, panOffset)
                drawCircle(BogoColors.AlertCrimson.copy(alpha = 0.28f), radius = 18f, center = pt)
                drawCircle(Color.White, radius = 8f, center = pt)
                drawCircle(BogoColors.AlertCrimson, radius = 5.5f, center = pt)
            }

            // 13. Nodos de Intersección + Pines de Origen y Destino
            for (node in nodes) {
                val pt = projectGeo(node.location, w, h, zoom, panOffset)
                when (node.id) {
                    originId -> {
                        drawCircle(BogoColors.SafeEmerald.copy(alpha = 0.24f), radius = 15f, center = pt)
                        drawCircle(Color.White, radius = 8.5f, center = pt)
                        drawCircle(BogoColors.SafeEmerald, radius = 6.2f, center = pt)
                    }
                    destinationId -> {
                        drawCircle(BogoColors.Gold.copy(alpha = 0.30f), radius = 16f, center = pt)
                        drawCircle(BogoColors.Navy, radius = 9f, center = pt)
                        drawCircle(BogoColors.Gold, radius = 5.5f, center = pt)
                    }
                    else -> {
                        val isInspected = inspectedNode?.id == node.id
                        drawCircle(
                            color = if (isInspected) BogoColors.Navy else Color.White,
                            radius = if (isInspected) 6f else 3.4f,
                            center = pt,
                        )
                        drawCircle(
                            color = if (isInspected) BogoColors.Gold else BogoColors.Navy.copy(alpha = 0.65f),
                            radius = if (isInspected) 3.5f else 2.0f,
                            center = pt,
                        )
                    }
                }
            }
        }

        // Encabezado superior del mapa: Brújula + Etiqueta geográfica
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BogoColors.Navy.copy(alpha = 0.90f),
            ) {
                Text(
                    text = "BOGOTÁ D.C. · WGS84",
                    color = BogoColors.Gold,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.92f),
            ) {
                Text(
                    text = "N ↑ · Cerros →",
                    color = BogoColors.Navy,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
        }

        // Controles de Zoom (+ / - / Reset) en esquina superior derecha
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MapZoomButton("+") { zoom = (zoom * 1.3f).coerceAtMost(3.6f) }
            MapZoomButton("−") {
                zoom = (zoom / 1.3f).coerceAtLeast(1f)
                if (zoom <= 1.05f) panOffset = Offset.Zero
            }
            if (zoom > 1.05f || panOffset != Offset.Zero) {
                MapZoomButton("⟳") {
                    zoom = 1f
                    panOffset = Offset.Zero
                }
            }
        }

        // Tarjeta emergente si el usuario toca un nodo del mapa
        inspectedNode?.let { node ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, end = 10.dp, bottom = 46.dp),
                shape = RoundedCornerShape(12.dp),
                color = BogoColors.Navy.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = node.name,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = "${node.locality} · TM cercano: ${node.nearestTransMilenio}",
                            color = BogoColors.GoldSoft,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "✕",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { inspectedNode = null }
                            .padding(4.dp),
                    )
                }
            }
        }

        // Barra inferior de chips de capas geoespaciales activables
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.92f))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LayerToggleChip("Cámaras (128)", layers.showCameras, BogoColors.GoldDark) {
                onLayersChange(layers.copy(showCameras = !layers.showCameras))
            }
            LayerToggleChip("Siniestros IPAT", layers.showHotspots, BogoColors.AlertCrimson) {
                onLayersChange(layers.copy(showHotspots = !layers.showHotspots))
            }
            LayerToggleChip("Obras PMT", layers.showRoadWorks, BogoColors.WarningAmber) {
                onLayersChange(layers.copy(showRoadWorks = !layers.showRoadWorks))
            }
            LayerToggleChip("TransMilenio", layers.showTransMilenio, BogoColors.TransitBlue) {
                onLayersChange(layers.copy(showTransMilenio = !layers.showTransMilenio))
            }
            LayerToggleChip("Ciclovía", layers.showCiclovia, BogoColors.CicloviaViolet) {
                onLayersChange(layers.copy(showCiclovia = !layers.showCiclovia))
            }
            LayerToggleChip("Aforos CGT", layers.showCgtSensors, BogoColors.EcoTeal) {
                onLayersChange(layers.copy(showCgtSensors = !layers.showCgtSensors))
            }
        }
    }
}

@Composable
private fun MapZoomButton(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = BogoColors.Navy,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun LayerToggleChip(
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val bg = if (active) accentColor.copy(alpha = 0.14f) else Color.Transparent
    val borderColor = if (active) accentColor else BogoColors.BorderLight
    val textColor = if (active) accentColor else BogoColors.TextMuted

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) accentColor else BogoColors.BorderLight),
        )
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

private fun projectGeo(
    gp: GeoPoint,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset,
): Offset {
    val padX = width * 0.08f
    val padY = height * 0.10f
    val usableW = width - padX * 2f
    val usableH = height - padY * 2f

    val normX = ((gp.lon - MIN_LON) / (MAX_LON - MIN_LON)).toFloat()
    val normY = (1.0 - ((gp.lat - MIN_LAT) / (MAX_LAT - MIN_LAT))).toFloat()

    val baseX = padX + normX * usableW
    val baseY = padY + normY * usableH

    val cx = width / 2f
    val cy = height / 2f
    return Offset(
        x = cx + (baseX - cx) * zoom + pan.x,
        y = cy + (baseY - cy) * zoom + pan.y,
    )
}

private fun DrawScope.buildRoutePath(
    nodes: List<RoadNode>,
    w: Float,
    h: Float,
    zoom: Float,
    pan: Offset,
): Path {
    return Path().apply {
        nodes.forEachIndexed { idx, node ->
            val pt = projectGeo(node.location, w, h, zoom, pan)
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
    }
}
