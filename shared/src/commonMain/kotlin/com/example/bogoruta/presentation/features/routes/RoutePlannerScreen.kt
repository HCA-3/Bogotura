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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.bogoruta.core.network.BogotaStreetServices
import com.example.bogoruta.core.network.GeocodedPlace
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bogoruta.core.i18n.LocalBogoStrings
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.core.util.ReportExportFormatter
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.IncidentType
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RouteResult
import com.example.bogoruta.domain.model.RouteStep
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.SavedPlace
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.HybridBogotaMap
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.presentation.components.MapRenderMode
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
    customOriginLabel: String?,
    customDestinationLabel: String?,
    selectedProfile: RoutingProfile,
    selectedScenario: TimeScenario,
    vehicle: VehicleProfile,
    useCustomWeights: Boolean,
    activeRoute: RouteResult?,
    comparisonRoute: RouteResult?,
    mapLayers: MapLayerVisibility,
    mapMode: MapRenderMode,
    isNavigating: Boolean,
    activeNavigationStepIndex: Int,
    voiceGuidanceEnabled: Boolean,
    userGpsLocation: GeoPoint?,
    gpsStatusMessage: String?,
    savedPlaces: List<SavedPlace>,
    activeIncidents: List<CitizenIncident>,
    onOriginChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onSelectGeocodedPlace: (isOrigin: Boolean, place: GeocodedPlace) -> Unit,
    onSwapEndpoints: () -> Unit,
    onProfileChange: (RoutingProfile) -> Unit,
    onScenarioChange: (TimeScenario) -> Unit,
    onMapLayersChange: (MapLayerVisibility) -> Unit,
    onMapModeChange: (MapRenderMode) -> Unit,
    onOpenEngineLab: () -> Unit,
    onStartNavigation: () -> Unit,
    onNextNavigationStep: () -> Unit,
    onPreviousNavigationStep: () -> Unit,
    onStopNavigation: () -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onRequestGpsLocation: () -> Unit,
    onReportIncident: (nodeId: String, type: IncidentType) -> Unit,
    onDismissIncident: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickerMode by remember { mutableStateOf<String?>(null) } // "origin" | "destination" | null
    var showTurnByTurn by remember { mutableStateOf(true) }
    var showIncidentDialog by remember { mutableStateOf(false) }
    val strings = LocalBogoStrings.current

    val originNode = catalog.nodesById[originId]
    val destNode = catalog.nodesById[destinationId]

    // MODO CONDUCCIÓN ACTIVA (Glanceability < 1.5s + Zona del Pulgar)
    if (isNavigating && activeRoute != null && activeRoute.steps.isNotEmpty()) {
        val currentStep = activeRoute.steps[activeNavigationStepIndex.coerceIn(0, activeRoute.steps.lastIndex)]
        val remainingSteps = activeRoute.steps.drop(activeNavigationStepIndex.coerceIn(0, activeRoute.steps.lastIndex))
        val remMin = (remainingSteps.sumOf { it.durationSeconds } / 60.0).roundToInt().coerceAtLeast(1)
        val remKm = remainingSteps.sumOf { it.distanceMeters } / 1000.0

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(BogoColors.Navy)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Banner superior de maniobra de alto contraste (Glanceability)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BogoColors.SafeEmerald),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PASO ${activeNavigationStepIndex + 1} DE ${activeRoute.steps.size} · ${FormatUtils.dec1(currentStep.distanceMeters / 1000.0)} km",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.90f),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = currentStep.instruction,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontSize = 19.sp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    // Escudo de velocidad límite / Cámara Salvavidas
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(
                            3.dp,
                            if (currentStep.cameraCount > 0) BogoColors.AlertCrimson else BogoColors.Navy,
                        ),
                        modifier = Modifier.size(58.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "${currentStep.speedLimitKmh}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "km/h",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentStep.cameraCount > 0) BogoColors.AlertCrimson else BogoColors.TextMuted,
                            )
                        }
                    }
                }
            }

            // Mapa principal dominante (Híbrido OSM Real / Vectorial Offline)
            HybridBogotaMap(
                catalog = catalog,
                mapMode = mapMode,
                onMapModeChange = onMapModeChange,
                activeRoute = activeRoute,
                comparisonRoute = comparisonRoute,
                originId = originId,
                destinationId = destinationId,
                layers = mapLayers,
                onLayersChange = onMapLayersChange,
                onNodeTapped = {},
                activeIncidents = activeIncidents,
                userLocation = userGpsLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            // Panel inferior en Zona del Pulgar (botones >= 48dp)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "$remMin min restantes · ${FormatUtils.dec1(remKm)} km",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Destino: ${destNode?.shortName ?: destinationId} · Seguridad ${activeRoute.safetyScore}/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (voiceGuidanceEnabled) BogoColors.SafeEmeraldSoft else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onToggleVoice(!voiceGuidanceEnabled) },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (voiceGuidanceEnabled) strings.voiceOnLabel else strings.voiceOffLabel,
                                        color = if (voiceGuidanceEnabled) BogoColors.SafeEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BogoColors.WarningAmberSoft,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { showIncidentDialog = true },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+ ${strings.reportIncidentButton}",
                                        color = BogoColors.WarningAmber,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onPreviousNavigationStep,
                            enabled = activeNavigationStepIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("◀ ${strings.prevStepButton}", maxLines = 1)
                        }
                        Button(
                            onClick = onNextNavigationStep,
                            enabled = activeNavigationStepIndex < activeRoute.steps.lastIndex,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("${strings.nextStepButton} ▶", color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                        }
                        Button(
                            onClick = onStopNavigation,
                            colors = ButtonDefaults.buttonColors(containerColor = BogoColors.AlertCrimson),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp),
                        ) {
                            Text(strings.stopDrivingButton, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showIncidentDialog) {
            ReportIncidentDialog(
                defaultNodeId = currentStep.toNode.id,
                nodes = catalog.nodes,
                onDismiss = { showIncidentDialog = false },
                onConfirm = { nid, type ->
                    onReportIncident(nid, type)
                    showIncidentDialog = false
                },
            )
        }
        return
    }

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
                                label = strings.originLabel,
                                value = customOriginLabel ?: originNode?.name ?: strings.originLabel,
                                subtitle = originNode?.locality ?: "",
                                onClick = { pickerMode = "origin" },
                            )
                            EndpointField(
                                dotColor = BogoColors.Gold,
                                label = strings.destinationLabel,
                                value = customDestinationLabel ?: destNode?.name ?: strings.destinationLabel,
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
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Icon(
                                imageVector = BogoIcons.Swap,
                                contentDescription = "Invertir origen y destino",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Favoritos de un toque (REQ-UX-02) + GPS Mi Ubicación
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BogoColors.TransitBlueSoft,
                            border = androidx.compose.foundation.BorderStroke(1.dp, BogoColors.TransitBlue),
                            modifier = Modifier.clickable(onClick = onRequestGpsLocation),
                        ) {
                            Text(
                                text = "⌖ Mi Ubicación GPS",
                                color = BogoColors.TransitBlue,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        for (fav in savedPlaces) {
                            val isDest = destinationId == fav.nodeId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDest) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDest) BogoColors.GoldDark else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier.clickable { onDestinationChange(fav.nodeId) },
                            ) {
                                Text(
                                    text = "★ ${fav.label}",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    if (gpsStatusMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = gpsStatusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = BogoColors.TransitBlue,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(Modifier.height(6.dp))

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
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    onOriginChange(preset.originId)
                                    onDestinationChange(preset.destinationId)
                                },
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            if (active) BogoColors.Gold else MaterialTheme.colorScheme.outline,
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
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        // 3. Mapa Híbrido Interactivo de Bogotá D.C. (OSM Real + Vectorial Offline)
        item {
            HybridBogotaMap(
                catalog = catalog,
                mapMode = mapMode,
                onMapModeChange = onMapModeChange,
                activeRoute = activeRoute,
                comparisonRoute = comparisonRoute,
                originId = originId,
                destinationId = destinationId,
                layers = mapLayers,
                onLayersChange = onMapLayersChange,
                onNodeTapped = { /* El mapa ya muestra el detalle del nodo tocado */ },
                activeIncidents = activeIncidents,
                userLocation = userGpsLocation,
                modifier = Modifier.height(335.dp),
            )
        }

        // 3b. Botón principal de Acción en Zona del Pulgar + Reporte Ciudadano (48dp)
        if (activeRoute != null && activeRoute.steps.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStartNavigation,
                        colors = ButtonDefaults.buttonColors(containerColor = BogoColors.SafeEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(50.dp),
                    ) {
                        Text(
                            text = "▶  INICIAR NAVEGACIÓN (${activeRoute.totalDurationMin.roundToInt()} min)",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    OutlinedButton(
                        onClick = { showIncidentDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp),
                    ) {
                        Text(
                            text = "⚠ Reportar",
                            color = BogoColors.WarningAmber,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 3c. Reportes ciudadanos activos con recálculo dinámico BSRE
        if (activeIncidents.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeIncidents.forEach { inc ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BogoColors.AlertCrimsonSoft,
                            border = androidx.compose.foundation.BorderStroke(1.dp, BogoColors.AlertCrimson),
                            modifier = Modifier.clickable { onDismissIncident(inc.id) },
                        ) {
                            Text(
                                text = "⚠ ${inc.type.shortLabel} en ${inc.nodeName}  ✕",
                                color = BogoColors.AlertCrimson,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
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
                                if (active) accent else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier.clickable { onProfileChange(profile) },
                        ) {
                            Text(
                                text = profile.shortTitle,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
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
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            activeRoute.warnings.forEach { warn ->
                                Text(
                                    text = "• $warn",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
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

    // Diálogo buscador de nodos y direcciones reales de Bogotá (OSM Nominatim)
    if (pickerMode != null) {
        val isOriginPick = pickerMode == "origin"
        NodePickerDialog(
            title = if (isOriginPick) "Seleccionar Origen en Bogotá" else "Seleccionar Destino en Bogotá",
            nodes = catalog.nodes,
            selectedId = if (isOriginPick) originId else destinationId,
            onDismiss = { pickerMode = null },
            onSelect = { chosen ->
                if (isOriginPick) onOriginChange(chosen.id) else onDestinationChange(chosen.id)
                pickerMode = null
            },
            onSelectGeocoded = { place ->
                onSelectGeocodedPlace(isOriginPick, place)
                pickerMode = null
            },
        )
    }

    if (showIncidentDialog) {
        val midNodeId = activeRoute?.nodes?.getOrNull(activeRoute.nodes.size / 2)?.id ?: destinationId
        ReportIncidentDialog(
            defaultNodeId = midNodeId,
            nodes = catalog.nodes,
            onDismiss = { showIncidentDialog = false },
            onConfirm = { nid, type ->
                onReportIncident(nid, type)
                showIncidentDialog = false
            },
        )
    }
}

@Composable
private fun ReportIncidentDialog(
    defaultNodeId: String,
    nodes: List<RoadNode>,
    onDismiss: () -> Unit,
    onConfirm: (String, IncidentType) -> Unit,
) {
    var selectedType by remember { mutableStateOf(IncidentType.POTHOLE) }
    var selectedNodeId by remember { mutableStateOf(defaultNodeId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reportar Incidente en Bogotá") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tipo de alerta (recalcula ruta BSRE en vivo):", style = MaterialTheme.typography.labelMedium)
                IncidentType.entries.forEach { t ->
                    val active = t == selectedType
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) BogoColors.AlertCrimsonSoft else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = t },
                    ) {
                        Text(
                            text = t.label,
                            color = if (active) BogoColors.AlertCrimson else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
                Text("Punto / Corredor afectado:", style = MaterialTheme.typography.labelMedium)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(nodes, key = { it.id }) { node ->
                        val active = node.id == selectedNodeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedNodeId = node.id }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(node.shortName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(node.locality, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedNodeId, selectedType) }) {
                Text("Publicar Alerta", color = BogoColors.AlertCrimson, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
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
            .background(MaterialTheme.colorScheme.surfaceVariant)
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 26.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${FormatUtils.dec1(route.totalDistanceKm)} km",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                    Text(
                        text = "Demora BPR: +${route.trafficDelayMin.roundToInt()} min sobre flujo libre (${route.freeFlowDurationMin.roundToInt()} min)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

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

            // Emisiones CO2 + Costo Energético COP + Comparativa contra ruta convencional "Solo Tiempo"
            val routeCostCop = ReportExportFormatter.estimateRouteEnergyCostCop(route, vehicle)
            val compCostCop = comparison?.let { ReportExportFormatter.estimateRouteEnergyCostCop(it, vehicle) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${vehicle.vehicleType.shortLabel} · Energía ~$${FormatUtils.thousands(routeCostCop)} COP · CO₂ ${FormatUtils.dec2(route.co2Kg)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (comparison != null && comparison.nodes.map { it.id } != route.nodes.map { it.id }) {
                    val dSafety = route.safetyScore - comparison.safetyScore
                    val dCams = route.totalCameras - comparison.totalCameras
                    val dTime = route.totalDurationMin - comparison.totalDurationMin
                    val dCop = if (compCostCop != null) compCostCop - routeCostCop else 0
                    val summary = buildString {
                        if (dSafety != 0) append("${if (dSafety > 0) "+" else ""}$dSafety seg · ")
                        if (dCams != 0) append("${if (dCams > 0) "+" else ""}$dCams cam · ")
                        if (dCop > 200) append("Ahorro $${FormatUtils.thousands(dCop)} COP · ")
                        append("${if (dTime >= 0) "+" else ""}${FormatUtils.dec1(dTime)} min")
                    }
                    Text(
                        text = "Balance vs Solo Tiempo: $summary",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BogoColors.SafeEmerald,
                    )
                } else {
                    Text(
                        text = "Costo generalizado C(e,t,v): ${FormatUtils.dec1(route.totalGeneralizedCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${FormatUtils.dec1(step.distanceMeters / 1000.0)} km · ${(step.durationSeconds / 60.0).roundToInt()} min · ${step.effectiveSpeedKmh.roundToInt()} km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    onSelectGeocoded: (GeocodedPlace) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var searchingOsm by remember { mutableStateOf(false) }
    var osmResults by remember { mutableStateOf<List<GeocodedPlace>>(emptyList()) }
    var osmFeedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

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
                    onValueChange = {
                        query = InputSanitizer.sanitizeSearchQuery(it)
                        osmFeedback = null
                    },
                    placeholder = { Text("Ej: Calle 72 # 10-34, Andino, Suba...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (query.trim().length >= 3) {
                    Button(
                        onClick = {
                            searchingOsm = true
                            osmFeedback = null
                            scope.launch {
                                val found = BogotaStreetServices.searchBogotaAddresses(query)
                                osmResults = found
                                searchingOsm = false
                                if (found.isEmpty()) {
                                    osmFeedback = "Sin resultados en línea (verifica internet o usa un nodo de la lista)."
                                }
                            }
                        },
                        enabled = !searchingOsm,
                        colors = ButtonDefaults.buttonColors(containerColor = BogoColors.TransitBlue),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (searchingOsm) "..." else LocalBogoStrings.current.searchRealAddressButton,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                if (osmFeedback != null) {
                    Text(
                        text = osmFeedback!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.WarningAmber,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 290.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (osmResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "Direcciones exactas encontradas (OSM Bogotá)",
                                style = MaterialTheme.typography.labelSmall,
                                color = BogoColors.TransitBlue,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(osmResults, key = { "${it.location.lat}_${it.location.lon}_${it.shortName}" }) { place ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BogoColors.TransitBlueSoft)
                                    .clickable { onSelectGeocoded(place) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "📍 ${place.shortName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = place.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { node ->
                        val isSelected = node.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onSelect(node) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = node.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${node.locality} · Zona ${node.zone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isSelected) {
                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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
