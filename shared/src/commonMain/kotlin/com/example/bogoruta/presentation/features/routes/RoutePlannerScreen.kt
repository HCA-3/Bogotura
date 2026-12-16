package com.example.bogoruta.presentation.features.routes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RouteStep
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.BogotaVectorMap
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.roundToInt

private data class QuickCorridorPreset(
    val label: String,
    val originId: String,
    val destinationId: String,
)

private val QUICK_PRESETS = listOf(
    QuickCorridorPreset("U. Católica → Aeropuerto", "u_catolica", "aeropuerto"),
    QuickCorridorPreset("Autonorte → Centro", "portal_norte", "plaza_bolivar"),
    QuickCorridorPreset("Av. Boyacá Completa", "cl170_boyaca", "portal_tunal"),
    QuickCorridorPreset("Av. Cali (Suba → Américas)", "suba_portal", "portal_americas"),
    QuickCorridorPreset("Centro → El Dorado", "plaza_bolivar", "aeropuerto"),
)

@Composable
fun RoutePlannerScreen(
    catalog: BogotaCatalogSnapshot,
    originId: String,
    destinationId: String,
    selectedProfile: RoutingProfile,
    selectedScenario: TimeScenario,
    vehicle: VehicleProfile,
    useCustomWeights: Boolean,
    activeRoute: RouteResult?,
    comparisonRoute: RouteResult?,
    mapLayers: MapLayerVisibility,
    onOriginChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onSwapEndpoints: () -> Unit,
    onProfileChange: (RoutingProfile) -> Unit,
    onScenarioChange: (TimeScenario) -> Unit,
    onMapLayersChange: (MapLayerVisibility) -> Unit,
    onOpenEngineLab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickerMode by remember { mutableStateOf<String?>(null) } // "origin" | "destination" | null
    var showTurnByTurn by remember { mutableStateOf(true) }

    val originNode = catalog.nodesById[originId]
    val destNode = catalog.nodesById[destinationId]

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Selector de Origen y Destino + Intercambio rápido
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EndpointField(
                                dotColor = BogoColors.SafeEmerald,
                                label = "ORIGEN",
                                value = originNode?.name ?: "Seleccionar origen",
                                subtitle = originNode?.locality ?: "",
                                onClick = { pickerMode = "origin" },
                            )
                            EndpointField(
                                dotColor = BogoColors.Gold,
                                label = "DESTINO",
                                value = destNode?.name ?: "Seleccionar destino",
                                subtitle = destNode?.locality ?: "",
                                onClick = { pickerMode = "destination" },
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = onSwapEndpoints,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BogoColors.SurfaceBg),
                        ) {
                            Icon(
                                imageVector = BogoIcons.Swap,
                                contentDescription = "Invertir origen y destino",
                                tint = BogoColors.Navy,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Accesos rápidos a corredores críticos de Bogotá (Tesis)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (preset in QUICK_PRESETS) {
                            val selected = originId == preset.originId && destinationId == preset.destinationId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) BogoColors.Navy else BogoColors.SurfaceBg,
                                modifier = Modifier.clickable {
                                    onOriginChange(preset.originId)
                                    onDestinationChange(preset.destinationId)
                                },
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) BogoColors.Gold else BogoColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Franja de Escenario Horario (Simulador Tráfico BPR, Pico y Placa & Ciclovía)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (sc in TimeScenario.entries) {
                    val active = sc == selectedScenario
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) BogoColors.NavyContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (active) BogoColors.Gold else BogoColors.BorderLight,
                        ),
                        modifier = Modifier.clickable { onScenarioChange(sc) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (sc) {
                                            TimeScenario.PEAK_MORNING, TimeScenario.PEAK_EVENING -> BogoColors.AlertCrimson
                                            TimeScenario.SUNDAY_CICLOVIA -> BogoColors.CicloviaViolet
                                            TimeScenario.NIGHT_SAFE -> BogoColors.TransitBlue
                                            else -> BogoColors.SafeEmerald
                                        }
                                    ),
                            )
                            Text(
                                text = sc.shortLabel,
                                color = if (active) Color.White else BogoColors.TextPrimary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        // 3. Mapa Vectorial Interactivo de Bogotá D.C.
        item {
            BogotaVectorMap(
                catalog = catalog,
                activeRoute = activeRoute,
                comparisonRoute = comparisonRoute,
                originId = originId,
                destinationId = destinationId,
                layers = mapLayers,
                onLayersChange = onMapLayersChange,
                onNodeTapped = { /* El mapa ya muestra el detalle del nodo tocado */ },
                modifier = Modifier.height(290.dp),
            )
        }

        // 4. Selector de Perfil Multicriterio BSRE
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (useCustomWeights) "Perfil BSRE (Pesos Personalizados)" else "Perfil de Optimización BSRE",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Ajustar pesos →",
                        style = MaterialTheme.typography.labelMedium,
                        color = BogoColors.TransitBlue,
                        modifier = Modifier.clickable(onClick = onOpenEngineLab),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (profile in RoutingProfile.entries) {
                        val active = profile == selectedProfile && !useCustomWeights
                        val accent = profileAccentColor(profile)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) accent else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.2.dp,
                                if (active) accent else BogoColors.BorderLight,
                            ),
                            modifier = Modifier.clickable { onProfileChange(profile) },
                        ) {
                            Text(
                                text = profile.shortTitle,
                                color = if (active) Color.White else BogoColors.TextPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // 5. Tarjeta Principal de Resultados de Ruta + Comparación BSRE vs Convencional
        if (activeRoute != null) {
            item {
                RouteSummaryCard(
                    route = activeRoute,
                    comparison = comparisonRoute,
                    vehicle = vehicle,
                )
            }

            // 6. Estado Normativo Pico y Placa + Recomendación Park & Ride
            item {
                PicoYPlacaBannerCard(route = activeRoute)
            }

            // 7. Alertas de la Ruta
            if (activeRoute.warnings.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BogoColors.WarningAmberSoft),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = BogoIcons.Alert,
                                    contentDescription = null,
                                    tint = BogoColors.WarningAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Alertas del Corredor (${activeRoute.warnings.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BogoColors.Navy,
                                )
                            }
                            activeRoute.warnings.forEach { warn ->
                                Text(
                                    text = "• $warn",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BogoColors.TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            // 8. Encabezado Giro a Giro
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTurnByTurn = !showTurnByTurn }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Navegación Giro a Giro (${activeRoute.steps.size} tramos)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (showTurnByTurn) "Ocultar ▲" else "Mostrar ▼",
                        style = MaterialTheme.typography.labelMedium,
                        color = BogoColors.TransitBlue,
                    )
                }
            }

            if (showTurnByTurn) {
                itemsIndexed(activeRoute.steps) { index, step ->
                    RouteStepRow(index = index + 1, step = step)
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // Diálogo buscador de nodos de Bogotá
    if (pickerMode != null) {
        NodePickerDialog(
            title = if (pickerMode == "origin") "Seleccionar Origen en Bogotá" else "Seleccionar Destino en Bogotá",
            nodes = catalog.nodes,
            selectedId = if (pickerMode == "origin") originId else destinationId,
            onDismiss = { pickerMode = null },
            onSelect = { chosen ->
                if (pickerMode == "origin") onOriginChange(chosen.id) else onDestinationChange(chosen.id)
                pickerMode = null
            },
        )
    }
}

@Composable
private fun EndpointField(
    dotColor: Color,
    label: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BogoColors.SurfaceBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BogoColors.TextMuted,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = BogoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = BogoColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun RouteSummaryCard(
    route: RouteResult,
    comparison: RouteResult?,
    vehicle: VehicleProfile,
) {
    val accent = profileAccentColor(route.profile)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = route.profile.title,
                            color = accent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${route.totalDurationMin.roundToInt()} min",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BogoColors.Navy,
                            fontSize = 26.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${FormatUtils.dec1(route.totalDistanceKm)} km",
                            style = MaterialTheme.typography.titleMedium,
                            color = BogoColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                    Text(
                        text = "Demora BPR: +${route.trafficDelayMin.roundToInt()} min sobre flujo libre (${route.freeFlowDurationMin.roundToInt()} min)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.TextMuted,
                    )
                }

                // Insignia de Seguridad Vial
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = safetyColor(route.safetyScore).copy(alpha = 0.14f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${route.safetyScore}",
                            style = MaterialTheme.typography.titleLarge,
                            color = safetyColor(route.safetyScore),
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Seguridad",
                            style = MaterialTheme.typography.labelSmall,
                            color = safetyColor(route.safetyScore),
                        )
                    }
                }
            }

            HorizontalDivider(color = BogoColors.BorderLight)

            // 4 KPIs técnicos de ingeniería
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricMiniBox(
                    title = "Pavimento ICP",
                    value = "${route.pavementScore}/100",
                    accent = if (route.pavementScore >= 72) BogoColors.SafeEmerald else BogoColors.WarningAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniBox(
                    title = "Cámaras SDM",
                    value = "${route.totalCameras}",
                    accent = if (route.totalCameras <= 4) BogoColors.SafeEmerald else BogoColors.AlertCrimson,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniBox(
                    title = "Obras PMT",
                    value = "${route.roadWorkSegmentsCount}",
                    accent = if (route.roadWorkSegmentsCount == 0) BogoColors.SafeEmerald else BogoColors.WarningAmber,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniBox(
                    title = "Consumo",
                    value = "${FormatUtils.dec2(route.totalEnergy)} ${route.energyUnit}",
                    accent = BogoColors.EcoTeal,
                    modifier = Modifier.weight(1.15f),
                )
            }

            // Emisiones CO2 + Comparativa contra ruta convencional "Solo Tiempo"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BogoColors.SurfaceBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${vehicle.vehicleType.shortLabel} · CO₂ est.: ${FormatUtils.dec2(route.co2Kg)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    color = BogoColors.TextSecondary,
                )
                if (comparison != null && comparison.nodes.map { it.id } != route.nodes.map { it.id }) {
                    val dSafety = route.safetyScore - comparison.safetyScore
                    val dCams = route.totalCameras - comparison.totalCameras
                    val dTime = route.totalDurationMin - comparison.totalDurationMin
                    val summary = buildString {
                        if (dSafety != 0) append("${if (dSafety > 0) "+" else ""}$dSafety seg · ")
                        if (dCams != 0) append("${if (dCams > 0) "+" else ""}$dCams cam · ")
                        append("${if (dTime >= 0) "+" else ""}${FormatUtils.dec1(dTime)} min")
                    }
                    Text(
                        text = "vs Rápida: $summary",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BogoColors.Navy,
                    )
                } else {
                    Text(
                        text = "Costo C(e,t,v): ${FormatUtils.dec1(route.totalGeneralizedCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BogoColors.Navy,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricMiniBox(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.08f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = BogoColors.TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PicoYPlacaBannerCard(route: RouteResult) {
    val pyp = route.picoYPlacaStatus
    val bg = if (pyp.isRestricted) BogoColors.AlertCrimsonSoft else BogoColors.SafeEmeraldSoft
    val fg = if (pyp.isRestricted) BogoColors.AlertCrimson else BogoColors.SafeEmerald

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (pyp.isRestricted) BogoIcons.Alert else BogoIcons.Shield,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Pico y Placa Bogotá · ${pyp.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = fg,
                )
            }
            Text(
                text = pyp.detail,
                style = MaterialTheme.typography.bodySmall,
                color = BogoColors.TextPrimary,
            )
            if (pyp.parkAndRideRecommended && route.nearestParkAndRideStation != null) {
                val st = route.nearestParkAndRideStation
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.85f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = BogoIcons.Bus,
                            contentDescription = null,
                            tint = BogoColors.TransitBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Park & Ride sugerido: Estación TM ${st.name} (Troncal ${st.trunkLine}, ${st.address})",
                            style = MaterialTheme.typography.labelSmall,
                            color = BogoColors.Navy,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteStepRow(index: Int, step: RouteStep) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(BogoColors.Navy),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$index",
                    color = BogoColors.Gold,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.instruction,
                    style = MaterialTheme.typography.titleSmall,
                    color = BogoColors.TextPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${FormatUtils.dec1(step.distanceMeters / 1000.0)} km · ${(step.durationSeconds / 60.0).roundToInt()} min · ${step.effectiveSpeedKmh.roundToInt()} km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.TextSecondary,
                    )
                    Text(
                        text = "ICP ${step.pciScore}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (step.pciScore >= 70) BogoColors.SafeEmerald else BogoColors.WarningAmber,
                    )
                }
            }
        }
    }
}

@Composable
private fun NodePickerDialog(
    title: String,
    nodes: List<RoadNode>,
    selectedId: String,
    onDismiss: () -> Unit,
    onSelect: (RoadNode) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, nodes) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            nodes
        } else {
            nodes.filter {
                it.name.lowercase().contains(q) ||
                    it.locality.lowercase().contains(q) ||
                    it.zone.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = InputSanitizer.sanitizeSearchQuery(it) },
                    placeholder = { Text("Buscar avenida, barrio o localidad...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.id }) { node ->
                        val isSelected = node.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) BogoColors.GoldSoft else BogoColors.SurfaceBg)
                                .clickable { onSelect(node) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = node.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BogoColors.Navy,
                                )
                                Text(
                                    text = "${node.locality} · Zona ${node.zone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BogoColors.TextSecondary,
                                )
                            }
                            if (isSelected) {
                                Text("✓", color = BogoColors.Navy, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        },
    )
}

private fun profileAccentColor(profile: RoutingProfile): Color = when (profile) {
    RoutingProfile.BALANCED -> BogoColors.Navy
    RoutingProfile.SAFE_DRIVING -> BogoColors.SafeEmerald
    RoutingProfile.PAVEMENT_CARE -> BogoColors.TransitBlue
    RoutingProfile.ZERO_FINES -> BogoColors.CicloviaViolet
    RoutingProfile.ECO_ELECTRIC -> BogoColors.EcoTeal
    RoutingProfile.FASTEST_CONVENTIONAL -> BogoColors.WarningAmber
}

private fun safetyColor(score: Int): Color = when {
    score >= 70 -> BogoColors.SafeEmerald
    score >= 52 -> BogoColors.WarningAmber
    else -> BogoColors.AlertCrimson
}
