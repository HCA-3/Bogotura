package com.example.bogoruta.presentation.features.fleet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetOptimizationResult
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleRouteAssignment
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.roundToInt

private val DEPOT_CANDIDATES = listOf("corferias", "terminal_salitre", "fontibon_centro", "portal_norte", "banderas")

@Composable
fun FleetCoordinatorScreen(
    catalog: BogotaCatalogSnapshot,
    depotId: String,
    stops: List<DeliveryStop>,
    result: FleetOptimizationResult?,
    scenario: TimeScenario,
    onSelectDepot: (String) -> Unit,
    onAddVehicle: (name: String, plateDigit: Int, capacityKg: Int, type: VehicleType) -> Unit,
    onRemoveVehicle: (String) -> Unit,
    onAddStop: (nodeId: String, clientName: String, demandKg: Int) -> Unit,
    onRemoveStop: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddStopDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Resumen Ejecutivo de Flota (CVRP + BSRE)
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
                        text = "Coordinador de Flota Multi-Vehículo (CVRP)",
                        style = MaterialTheme.typography.titleMedium,
                        color = BogoColors.Gold,
                    )
                    Text(
                        text = "Asignación optimizada con capacidad de almacenamiento (kg), costos BSRE y control de Pico y Placa (${scenario.shortLabel}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    if (result != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FleetKpiTile("${result.totalLoadAssignedKg} kg", "Carga asignada", Modifier.weight(1f))
                            FleetKpiTile("${result.fleetUtilizationPct}%", "Ocupación flota", Modifier.weight(1f))
                            FleetKpiTile("${FormatUtils.dec1(result.totalDistanceKm)} km", "Distancia total", Modifier.weight(1f))
                            FleetKpiTile("${result.totalDurationMin.roundToInt()} min", "Tiempo total", Modifier.weight(1f))
                        }
                        if (result.unassignedStops.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BogoColors.AlertCrimson,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Atención: ${result.unassignedStops.size} entrega(s) sin asignar por falta de capacidad disponible o Pico y Placa.",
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

        // 2. Selector de Centro de Distribución (Depósito)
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
                        text = "Centro de Distribución / Depósito de Salida",
                        style = MaterialTheme.typography.titleSmall,
                        color = BogoColors.Navy,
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
                                color = if (active) BogoColors.Navy else BogoColors.SurfaceBg,
                                modifier = Modifier.clickable { onSelectDepot(id) },
                            ) {
                                Text(
                                    text = node.shortName,
                                    color = if (active) BogoColors.Gold else BogoColors.TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Acciones rápidas (Zona cómoda 48dp)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { showAddVehicleDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BogoColors.Navy),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("+ Vehículo", color = BogoColors.Gold, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showAddStopDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("+ Entrega (kg)", color = BogoColors.Navy, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Rutas Asignadas por Vehículo
        if (result != null) {
            item {
                Text(
                    text = "Flota Activa y Capacidad de Almacenamiento (${result.assignments.size} vehículos)",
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

        // 5. Listado de Pedidos / Paradas de Entrega
        item {
            Text(
                text = "Pedidos Programados en Bogotá (${stops.size} paradas · ${stops.sumOf { it.demandKg }} kg)",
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
                            color = BogoColors.Navy,
                        )
                        Text(
                            text = "Nodo: $nodeName · Carga: ${stop.demandKg} kg" +
                                if (isUnassigned) " · SIN ASIGNAR" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnassigned) BogoColors.AlertCrimson else BogoColors.TextSecondary,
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
            onConfirm = { name, digit, cap, type ->
                onAddVehicle(name, digit, cap, type)
                showAddVehicleDialog = false
            },
        )
    }

    if (showAddStopDialog) {
        AddDeliveryStopDialog(
            nodes = catalog.nodes,
            onDismiss = { showAddStopDialog = false },
            onConfirm = { nodeId, client, kg ->
                onAddStop(nodeId, client, kg)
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
    val progress = (assignment.capacityUtilizationPct / 100f).coerceIn(0f, 1f)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${v.name} (Placa ••${v.plateLastDigit})",
                        style = MaterialTheme.typography.titleSmall,
                        color = BogoColors.Navy,
                    )
                    Text(
                        text = "${v.vehicleType.label} · Capacidad máx: ${v.capacityKg} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.TextSecondary,
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = if (assignment.isPicoYPlacaBlocked) "Bloqueado PyP" else "${assignment.capacityUtilizationPct}% carga",
                        color = badgeFg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (progress > 0.9f) BogoColors.WarningAmber else BogoColors.SafeEmerald,
                trackColor = BogoColors.SurfaceBg,
            )

            Text(
                text = assignment.statusNote,
                style = MaterialTheme.typography.bodySmall,
                color = BogoColors.TextPrimary,
            )

            if (assignment.assignedStops.isNotEmpty()) {
                HorizontalDivider(color = BogoColors.BorderLight)
                val sequence = buildString {
                    append(assignment.depotNode.shortName)
                    assignment.assignedStops.forEach { st ->
                        val n = catalog.nodesById[st.nodeId]?.shortName ?: st.nodeId
                        append(" → $n (${st.demandKg} kg)")
                    }
                    append(" → ${assignment.depotNode.shortName}")
                }
                Text(
                    text = "Secuencia: $sequence",
                    style = MaterialTheme.typography.labelSmall,
                    color = BogoColors.Navy,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${FormatUtils.dec1(assignment.totalDistanceKm)} km · ${assignment.totalDurationMin.roundToInt()} min · ${FormatUtils.dec2(assignment.totalCo2Kg)} kg CO₂",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.TextSecondary,
                    )
                    Text(
                        text = "Eliminar",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.AlertCrimson,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onRemove),
                    )
                }
            } else {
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
    onConfirm: (String, Int, Int, VehicleType) -> Unit,
) {
    var name by remember { mutableStateOf("Furgón Bogotá") }
    var capText by remember { mutableStateOf("1500") }
    var digit by remember { mutableIntStateOf(6) }
    var type by remember { mutableStateOf(VehicleType.CARGO_TRUCK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar Vehículo a la Flota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = InputSanitizer.sanitizeSearchQuery(it) },
                    label = { Text("Nombre del vehículo") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = capText,
                    onValueChange = { capText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Capacidad de almacenamiento (kg)") },
                    singleLine = true,
                )
                Text("Último dígito placa: $digit", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0, 2, 4, 6, 8, 9).forEach { d ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (digit == d) BogoColors.Navy else BogoColors.SurfaceBg,
                            modifier = Modifier.clickable { digit = d },
                        ) {
                            Text(
                                text = "$d",
                                color = if (digit == d) BogoColors.Gold else BogoColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Text("Tipo: ${type.shortLabel}", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(VehicleType.CARGO_TRUCK, VehicleType.ELECTRIC_CAR, VehicleType.HYBRID_CAR, VehicleType.DIESEL_CAR).forEach { vt ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (type == vt) BogoColors.Navy else BogoColors.SurfaceBg,
                            modifier = Modifier.clickable { type = vt },
                        ) {
                            Text(
                                text = vt.shortLabel,
                                color = if (type == vt) Color.White else BogoColors.TextPrimary,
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
                onConfirm(name, digit, cap, type)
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
    onConfirm: (String, String, Int) -> Unit,
) {
    var selectedNodeId by remember { mutableStateOf(nodes.firstOrNull()?.id ?: "u_catolica") }
    var demandText by remember { mutableStateOf("400") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(search, nodes) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) nodes else nodes.filter { it.name.lowercase().contains(q) || it.locality.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Parada de Entrega (kg)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = demandText,
                    onValueChange = { demandText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Peso de la entrega (kg)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = InputSanitizer.sanitizeSearchQuery(it) },
                    label = { Text("Buscar destino en Bogotá") },
                    singleLine = true,
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.id }) { node ->
                        val active = node.id == selectedNodeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) BogoColors.GoldSoft else BogoColors.SurfaceBg)
                                .clickable { selectedNodeId = node.id }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(node.shortName, style = MaterialTheme.typography.labelMedium, color = BogoColors.Navy)
                            Text(node.locality, style = MaterialTheme.typography.labelSmall, color = BogoColors.TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val node = nodes.firstOrNull { it.id == selectedNodeId }
                val kg = demandText.toIntOrNull()?.coerceIn(10, 15_000) ?: 400
                onConfirm(selectedNodeId, "Entrega · ${node?.shortName ?: selectedNodeId}", kg)
            }) {
                Text("Agregar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
