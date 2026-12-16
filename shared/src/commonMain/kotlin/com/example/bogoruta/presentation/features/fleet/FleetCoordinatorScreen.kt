package com.example.bogoruta.presentation.features.fleet

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bogoruta.core.i18n.LocalBogoStrings
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleRouteAssignment
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.components.HybridBogotaMap
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.presentation.components.MapRenderMode
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.roundToInt

private val DEPOT_CANDIDATES = listOf("corferias", "terminal_salitre", "fontibon_centro", "portal_norte", "banderas")

@Composable
fun FleetCoordinatorScreen(
    catalog: BogotaCatalogSnapshot,
    depotId: String,
    stops: List<DeliveryStop>,
    result: FleetOptimizationResult?,
    selectedVehicleFilterId: String?,
    scenario: TimeScenario,
    mapMode: MapRenderMode,
    mapLayers: MapLayerVisibility,
    activeIncidents: List<CitizenIncident>,
    onMapModeChange: (MapRenderMode) -> Unit,
    onMapLayersChange: (MapLayerVisibility) -> Unit,
    onSelectDepot: (String) -> Unit,
    onSelectVehicleFilter: (String?) -> Unit,
    onAddVehicle: (name: String, plateDigit: Int, capacityKg: Int, volumeM3: Double, hourlyCop: Int, type: VehicleType) -> Unit,
    onRemoveVehicle: (String) -> Unit,
    onAddStop: (nodeId: String, clientName: String, demandKg: Int, demandVolumeM3: Double, winStart: Int, winEnd: Int) -> Unit,
    onRemoveStop: (String) -> Unit,
    onShareManifest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddStopDialog by remember { mutableStateOf(false) }
    val strings = LocalBogoStrings.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Resumen Ejecutivo CVRPTW (Peso kg + Volumen m³ + Costo Operativo COP)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BogoColors.Navy),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.fleetCoordinatorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = BogoColors.Gold,
                    )
                    Text(
                        text = "Capacidad dual (kg + m³), ventanas horarias de entrega, control de Pico y Placa (${scenario.shortLabel}) y costos en COP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    if (result != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FleetKpiTile("${result.totalLoadAssignedKg} kg", "Peso (${result.fleetUtilizationPct}%)", Modifier.weight(1f))
                            FleetKpiTile("${FormatUtils.dec1(result.totalVolumeAssignedM3)} m³", "Vol (${result.fleetVolumeUtilizationPct}%)", Modifier.weight(1f))
                            FleetKpiTile("${FormatUtils.dec1(result.totalDistanceKm)} km", "${result.totalDurationMin.roundToInt()} min", Modifier.weight(1f))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BogoColors.Gold.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Costo Operativo Total Flota",
                                        color = BogoColors.GoldSoft,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    if (result.totalTwoOptSavedKm > 0.05) {
                                        Text(
                                            text = "2-Opt ahorró ${FormatUtils.dec1(result.totalTwoOptSavedKm)} km",
                                            color = BogoColors.SafeEmeraldSoft,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                Text(
                                    text = "$${FormatUtils.thousands(result.totalFleetCostCop)} COP",
                                    color = BogoColors.Gold,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                        if (result.unassignedStops.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BogoColors.AlertCrimson,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Atención: ${result.unassignedStops.size} entrega(s) sin asignar por capacidad (kg/m³), ventana horaria o Pico y Placa.",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Mapa Híbrido Interactivo con TODAS las rutas de la flota en colores distintos (con filtro por vehículo)
        item {
            val allOverlays = result?.overlayRoutes.orEmpty()
            val visibleOverlays = if (selectedVehicleFilterId == null) {
                allOverlays
            } else {
                allOverlays.filter { it.vehicleId == selectedVehicleFilterId }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HybridBogotaMap(
                    catalog = catalog,
                    mapMode = mapMode,
                    onMapModeChange = onMapModeChange,
                    activeRoute = null,
                    comparisonRoute = null,
                    originId = depotId,
                    destinationId = depotId,
                    layers = mapLayers,
                    onLayersChange = onMapLayersChange,
                    onNodeTapped = {},
                    activeIncidents = activeIncidents,
                    fleetRoutes = visibleOverlays,
                    modifier = Modifier.height(270.dp),
                )
                // Leyenda interactiva: toca un vehículo para aislar su ruta en el mapa
                if (allOverlays.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selectedVehicleFilterId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { onSelectVehicleFilter(null) },
                        ) {
                            Text(
                                text = "${strings.fleetAllRoutesFilter} (${allOverlays.size})",
                                color = if (selectedVehicleFilterId == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        allOverlays.forEach { fr ->
                            val isSelected = selectedVehicleFilterId == fr.vehicleId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) Color(fr.colorArgb) else Color(fr.colorArgb).copy(alpha = 0.14f),
                                modifier = Modifier.clickable { onSelectVehicleFilter(fr.vehicleId) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else Color(fr.colorArgb)),
                                    )
                                    Text(
                                        text = fr.vehicleName,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Selector de Centro de Distribución (Depósito)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.fleetDepotTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DEPOT_CANDIDATES.forEach { id ->
                            val node = catalog.nodesById[id] ?: return@forEach
                            val active = id == depotId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { onSelectDepot(id) },
                            ) {
                                Text(
                                    text = node.shortName,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Botones ergonómicos (48dp) + Compartir Manifiesto
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showAddVehicleDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(strings.fleetAddVehicleButton, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showAddStopDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(strings.fleetAddStopButton, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                if (result != null) {
                    Button(
                        onClick = onShareManifest,
                        colors = ButtonDefaults.buttonColors(containerColor = BogoColors.SafeEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(strings.fleetShareManifestButton, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5. Tarjetas de Flota con Capacidad Dual (kg + m³), Horarios y Costos COP
        if (result != null) {
            item {
                Text(
                    text = "Asignación por Vehículo (${result.assignments.size} unidades)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(result.assignments, key = { it.vehicle.id }) { assignment ->
                VehicleAssignmentCard(
                    assignment = assignment,
                    catalog = catalog,
                    onRemove = { onRemoveVehicle(assignment.vehicle.id) },
                )
            }
        }

        // 6. Listado de Pedidos con Ventanas Horarias y Demanda 2D
        item {
            Text(
                text = "Pedidos Programados (${stops.size} paradas · ${stops.sumOf { it.demandKg }} kg · ${FormatUtils.dec1(stops.sumOf { it.demandVolumeM3 })} m³)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        items(stops, key = { it.id }) { stop ->
            val nodeName = catalog.nodesById[stop.nodeId]?.shortName ?: stop.nodeId
            val isUnassigned = result?.unassignedStops?.any { it.id == stop.id } == true
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUnassigned) BogoColors.AlertCrimsonSoft else MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stop.clientName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "$nodeName · ${stop.demandKg} kg · ${FormatUtils.dec1(stop.demandVolumeM3)} m³ · Ventana ${stop.windowStartHour}:00–${stop.windowEndHour}:00" +
                                if (isUnassigned) " · SIN ASIGNAR" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnassigned) BogoColors.AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onRemoveStop(stop.id) }) {
                        Text("Quitar", color = BogoColors.AlertCrimson)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showAddVehicleDialog) {
        AddFleetVehicleDialog(
            onDismiss = { showAddVehicleDialog = false },
            onConfirm = { name, digit, capKg, volM3, hourlyCop, type ->
                onAddVehicle(name, digit, capKg, volM3, hourlyCop, type)
                showAddVehicleDialog = false
            },
        )
    }

    if (showAddStopDialog) {
        AddDeliveryStopDialog(
            nodes = catalog.nodes,
            onDismiss = { showAddStopDialog = false },
            onConfirm = { nodeId, client, kg, volM3, wStart, wEnd ->
                onAddStop(nodeId, client, kg, volM3, wStart, wEnd)
                showAddStopDialog = false
            },
        )
    }
}

@Composable
private fun VehicleAssignmentCard(
    assignment: VehicleRouteAssignment,
    catalog: BogotaCatalogSnapshot,
    onRemove: () -> Unit,
) {
    val v = assignment.vehicle
    val routeColor = Color(v.routeColorArgb)
    val kgProgress = (assignment.capacityUtilizationPct / 100f).coerceIn(0f, 1f)
    val volProgress = (assignment.volumeUtilizationPct / 100f).coerceIn(0f, 1f)
    val badgeBg = if (assignment.isPicoYPlacaBlocked) BogoColors.AlertCrimsonSoft else BogoColors.SafeEmeraldSoft
    val badgeFg = if (assignment.isPicoYPlacaBlocked) BogoColors.AlertCrimson else BogoColors.SafeEmerald

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(routeColor),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${v.name} (Placa ••${v.plateLastDigit})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${v.vehicleType.shortLabel} · Máx ${v.capacityKg} kg / ${FormatUtils.dec1(v.capacityVolumeM3)} m³ · $${FormatUtils.thousands(v.hourlyOperatingCostCop)}/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = if (assignment.isPicoYPlacaBlocked) "Bloqueado PyP" else "$${FormatUtils.thousands(assignment.totalOperatingCostCop)} COP",
                        color = badgeFg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Barras duales: Peso (kg) y Volumen (m³)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Peso: ${assignment.totalLoadKg}/${v.capacityKg} kg (${assignment.capacityUtilizationPct}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { kgProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = routeColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Vol: ${FormatUtils.dec1(assignment.totalVolumeM3)}/${FormatUtils.dec1(v.capacityVolumeM3)} m³ (${assignment.volumeUtilizationPct}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { volProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = BogoColors.TransitBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }

            if (assignment.scheduledStops.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    assignment.scheduledStops.forEachIndexed { idx, sched ->
                        val nodeName = catalog.nodesById[sched.stop.nodeId]?.shortName ?: sched.stop.nodeId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${idx + 1}. $nodeName (${sched.stop.demandKg} kg · ${FormatUtils.dec1(sched.stop.demandVolumeM3)} m³)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${sched.arrivalTimeFormatted} ${if (sched.withinTimeWindow) "✓" else "⚠"} (${sched.stop.windowStartHour}-${sched.stop.windowEndHour}h)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sched.withinTimeWindow) BogoColors.SafeEmerald else BogoColors.AlertCrimson,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Desglose COP: Energía $${FormatUtils.thousands(assignment.energyCostCop)} + Operación $${FormatUtils.thousands(assignment.timeOperatingCostCop)} · ${FormatUtils.dec1(assignment.totalDistanceKm)} km · ${assignment.totalDurationMin.roundToInt()} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            } else {
                Text(
                    text = assignment.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = "Eliminar vehículo",
                    style = MaterialTheme.typography.labelSmall,
                    color = BogoColors.AlertCrimson,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onRemove),
                )
            }
        }
    }
}

@Composable
private fun FleetKpiTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = BogoColors.Gold,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

@Composable
private fun AddFleetVehicleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int, Int, Double, Int, VehicleType) -> Unit,
) {
    var name by remember { mutableStateOf("Furgón Bogotá") }
    var capText by remember { mutableStateOf("1500") }
    var volText by remember { mutableStateOf("11.0") }
    var costText by remember { mutableStateOf("45000") }
    var digit by remember { mutableIntStateOf(6) }
    var type by remember { mutableStateOf(VehicleType.CARGO_TRUCK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar Vehículo (kg + m³ + COP)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = InputSanitizer.sanitizeSearchQuery(it) },
                    label = { Text("Nombre del vehículo") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Peso máx (kg)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = volText,
                        onValueChange = { volText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Volumen (m³)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Costo horario operador/vehículo (COP/h)") },
                    singleLine = true,
                )
                Text("Último dígito placa: $digit · Tipo: ${type.shortLabel}", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0, 2, 4, 6, 8, 9).forEach { d ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (digit == d) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { digit = d },
                        ) {
                            Text(
                                text = "$d",
                                color = if (digit == d) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(VehicleType.CARGO_TRUCK, VehicleType.ELECTRIC_CAR, VehicleType.HYBRID_CAR, VehicleType.DIESEL_CAR).forEach { vt ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (type == vt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { type = vt },
                        ) {
                            Text(
                                text = vt.shortLabel,
                                color = if (type == vt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cap = capText.toIntOrNull()?.coerceIn(100, 25_000) ?: 1500
                val vol = volText.toDoubleOrNull()?.coerceIn(1.0, 90.0) ?: 11.0
                val cop = costText.toIntOrNull()?.coerceIn(15_000, 250_000) ?: 45_000
                onConfirm(name, digit, cap, vol, cop, type)
            }) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun AddDeliveryStopDialog(
    nodes: List<RoadNode>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, Double, Int, Int) -> Unit,
) {
    var selectedNodeId by remember { mutableStateOf(nodes.firstOrNull()?.id ?: "u_catolica") }
    var demandText by remember { mutableStateOf("400") }
    var volText by remember { mutableStateOf("2.5") }
    var winStartText by remember { mutableStateOf("8") }
    var winEndText by remember { mutableStateOf("14") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(search, nodes) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) nodes else nodes.filter { it.name.lowercase().contains(q) || it.locality.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Entrega (kg + m³ + Ventana)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = demandText,
                        onValueChange = { demandText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Peso (kg)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = volText,
                        onValueChange = { volText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Vol (m³)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = winStartText,
                        onValueChange = { winStartText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Desde (h)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = winEndText,
                        onValueChange = { winEndText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Hasta (h)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = InputSanitizer.sanitizeSearchQuery(it) },
                    label = { Text("Buscar destino en Bogotá") },
                    singleLine = true,
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.id }) { node ->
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
            TextButton(onClick = {
                val node = nodes.firstOrNull { it.id == selectedNodeId }
                val kg = demandText.toIntOrNull()?.coerceIn(10, 15_000) ?: 400
                val vol = volText.toDoubleOrNull()?.coerceIn(0.1, 45.0) ?: 2.5
                val ws = winStartText.toIntOrNull()?.coerceIn(6, 20) ?: 8
                val we = winEndText.toIntOrNull()?.coerceIn(ws + 1, 22) ?: 14
                onConfirm(selectedNodeId, "Entrega · ${node?.shortName ?: selectedNodeId}", kg, vol, ws, we)
            }) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
