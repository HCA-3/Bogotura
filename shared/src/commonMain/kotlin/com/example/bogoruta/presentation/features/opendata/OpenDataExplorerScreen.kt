package com.example.bogoruta.presentation.features.opendata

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.bogoruta.core.i18n.LocalBogoStrings
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.usecase.BogotaCatalogSnapshot
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.roundToInt

private enum class DataCategory(val label: String) {
    CAMERAS("Cámaras SDM (128)"),
    IPAT("Siniestros IPAT"),
    TRANSMILENIO("TransMilenio (152)"),
    PMT("Obras PMT (8)"),
    CICLOVIA("Ciclovía (16)"),
    CGT("Aforos CGT (20)"),
}

@Composable
fun OpenDataExplorerScreen(
    catalog: BogotaCatalogSnapshot,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(DataCategory.CAMERAS) }
    var searchQuery by remember { mutableStateOf("") }
    val strings = LocalBogoStrings.current

    val q = searchQuery.trim().lowercase()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Resumen de auditoría de datos de la tesis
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
                        text = strings.openDataTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = BogoColors.Gold,
                    )
                    Text(
                        text = "Capas geoespaciales oficiales verificadas y depuradas (IDECA, SDM, SIMUR, TransMilenio, IDU, ANSV).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DataKpiPill(
                            value = FormatUtils.thousands(catalog.totalIpatRecords),
                            label = "Siniestros IPAT",
                            modifier = Modifier.weight(1.2f),
                        )
                        DataKpiPill(
                            value = "${catalog.speedCameras.size}",
                            label = "Cámaras",
                            modifier = Modifier.weight(0.9f),
                        )
                        DataKpiPill(
                            value = "${catalog.transitStations.size}",
                            label = "Est. TM",
                            modifier = Modifier.weight(0.9f),
                        )
                        DataKpiPill(
                            value = "${catalog.totalRoutingVariables}",
                            label = "Variables",
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
            }
        }

        // 2. Chips de categorías
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (cat in DataCategory.entries) {
                    val active = cat == selectedCategory
                    val catLabel = when (cat) {
                        DataCategory.CAMERAS -> strings.openDataCatCameras
                        DataCategory.IPAT -> strings.openDataCatIpat
                        DataCategory.TRANSMILENIO -> strings.openDataCatTransmilenio
                        DataCategory.PMT -> strings.openDataCatPmt
                        DataCategory.CICLOVIA -> strings.openDataCatCiclovia
                        DataCategory.CGT -> strings.openDataCatCgt
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (active) BogoColors.Gold else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier.clickable {
                            selectedCategory = cat
                            searchQuery = ""
                        },
                    ) {
                        Text(
                            text = catLabel,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // 3. Buscador contextual
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = InputSanitizer.sanitizeSearchQuery(it) },
                placeholder = { Text(strings.openDataSearchPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 4. Listado según categoría
        when (selectedCategory) {
            DataCategory.CAMERAS -> {
                val filtered = catalog.speedCameras.filter {
                    q.isEmpty() || it.address.lowercase().contains(q) || it.corridor.lowercase().contains(q)
                }
                item {
                    Text(
                        text = "Mostrando ${filtered.size} Cámaras Salvavidas oficiales (SDM / SIMUR)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(filtered, key = { "${it.id}_${it.address}" }) { cam ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cam.address,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${cam.corridor} · ${cam.cameraType} · ${cam.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Infracciones: ${cam.infractions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (cam.speedLimitKmh <= 30) BogoColors.AlertCrimsonSoft else BogoColors.GoldSoft,
                            ) {
                                Text(
                                    text = "${cam.speedLimitKmh} km/h",
                                    color = if (cam.speedLimitKmh <= 30) BogoColors.AlertCrimson else BogoColors.GoldDark,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            DataCategory.IPAT -> {
                val topLocs = catalog.localityCrashStats.take(10)
                val maxLocTotal = (topLocs.firstOrNull()?.totalCrashes ?: 1).toFloat()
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
                                text = "Top 10 Localidades con Mayor Siniestralidad IPAT",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Total histórico SDM: ${FormatUtils.thousands(catalog.totalIpatRecords)} registros · " +
                                    "${FormatUtils.thousands(catalog.totalIpatInjured)} con heridos · " +
                                    "${FormatUtils.thousands(catalog.totalIpatFatal)} fatales.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            topLocs.forEach { loc ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = loc.locality,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${FormatUtils.thousands(loc.totalCrashes)} (${loc.fatalCrashes} fatales)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BogoColors.AlertCrimson,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { loc.totalCrashes / maxLocTotal },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = BogoColors.AlertCrimson,
                                        trackColor = BogoColors.AlertCrimsonSoft,
                                    )
                                }
                            }
                        }
                    }
                }
                val filteredHs = catalog.crashHotspots.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.locality.lowercase().contains(q)
                }
                item {
                    Text(
                        text = "Clústeres Espaciales Críticos (${filteredHs.size} hotspots)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(filteredHs, key = { it.id }) { hs ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${hs.id} · ${hs.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${hs.locality} · ${hs.totalCrashes} siniestros · ${hs.injuredCrashes} heridos · ${hs.fatalCrashes} fatales",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BogoColors.AlertCrimsonSoft,
                            ) {
                                Text(
                                    text = "Riesgo ${(hs.riskScore * 100).roundToInt()}%",
                                    color = BogoColors.AlertCrimson,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            DataCategory.TRANSMILENIO -> {
                val filtered = catalog.transitStations.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.trunkLine.lowercase().contains(q) || it.address.lowercase().contains(q)
                }
                item {
                    Text(
                        text = "Estaciones Troncales TransMilenio (${filtered.size}) — Integración Park & Ride",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(filtered, key = { "${it.code}_${it.name}" }) { st ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Troncal ${st.trunkLine} · ${st.address} · ${st.wagons} vagón(es)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (st.hasBikeParking || st.bikeCapacity > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BogoColors.SafeEmeraldSoft,
                                ) {
                                    Text(
                                        text = "Bici ${if (st.bikeCapacity > 0) st.bikeCapacity else "Sí"}",
                                        color = BogoColors.SafeEmerald,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DataCategory.PMT -> {
                val filtered = catalog.roadWorksPmt.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.corridor.lowercase().contains(q)
                }
                items(filtered, key = { it.id }) { rw ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = rw.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (rw.impactLevel == "Crítico") BogoColors.AlertCrimsonSoft else BogoColors.WarningAmberSoft,
                                ) {
                                    Text(
                                        text = "${rw.impactLevel} (-${(rw.capacityReductionFactor * 100).roundToInt()}% cap.)",
                                        color = if (rw.impactLevel == "Crítico") BogoColors.AlertCrimson else BogoColors.WarningAmber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${rw.entity} · ${rw.corridor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BogoColors.TransitBlue,
                            )
                            Text(
                                text = rw.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            DataCategory.CICLOVIA -> {
                val filtered = catalog.cicloviaCorridors.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.direction.lowercase().contains(q)
                }
                items(filtered, key = { it.id }) { cc ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${cc.id} · ${cc.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BogoColors.CicloviaViolet,
                                )
                                Text(
                                    text = cc.schedule,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = cc.direction,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = cc.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            DataCategory.CGT -> {
                val filtered = catalog.trafficSensors.filter {
                    q.isEmpty() || it.name.lowercase().contains(q) || it.locality.lowercase().contains(q)
                }
                items(filtered, key = { it.siteId }) { sensor ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sensor.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${sensor.address} · Localidad ${sensor.locality}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BogoColors.EcoTealSoft,
                            ) {
                                Text(
                                    text = "CGT #${sensor.siteId}",
                                    color = BogoColors.EcoTeal,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DataKpiPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = BogoColors.Gold,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}
