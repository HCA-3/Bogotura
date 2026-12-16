package com.example.bogoruta.presentation.features.enginelab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bogoruta.core.i18n.LocalBogoStrings
import com.example.bogoruta.core.preferences.LegalMetadata
import com.example.bogoruta.core.security.SecurityAuditReport
import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.CorridorBenchmarkItem
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.presentation.theme.BogoColors
import kotlin.math.roundToInt

@Composable
fun BsreEngineLabScreen(
    weights: BsreWeights,
    useCustomWeights: Boolean,
    selectedProfile: RoutingProfile,
    benchmarks: List<CorridorBenchmarkItem>,
    securityAudit: SecurityAuditReport?,
    privacyMode: Boolean,
    onToggleCustomWeights: (Boolean) -> Unit,
    onWeightsChange: (BsreWeights) -> Unit,
    onResetWeights: () -> Unit,
    onInspectCorridorOnMap: (originId: String, destId: String) -> Unit,
    onShareBenchmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val norm = weights.normalized()
    val strings = LocalBogoStrings.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Formulación Matemática BSRE (Sección 6.3 del Trabajo de Grado)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BogoColors.Navy),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.engineLabTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = BogoColors.Gold,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "C(e,t,v) = wₜ·T(e,t) + w_d·D(e) + w_seg·S_riesgo(e) + w_pav·P_det(e) + w_cam·C_cam(e,v) + w_eco·E(e,v) + R_pyp",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Curva BPR: T(e,t) = T₀ · [1 + 0.15 · (V / C_eff)⁴]",
                                style = MaterialTheme.typography.labelSmall,
                                color = BogoColors.GoldSoft,
                            )
                        }
                    }
                    Text(
                        text = "Optimización multicriterio sobre 44 nodos y 158 arcos dirigidos calibrados con 199.143 siniestros IPAT, 128 Cámaras Salvavidas SDM y frentes PMT de Metro/IDU.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // 2. Calibrador Interactivo de Pesos Multicriterio
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.weightsCalibratorTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (useCustomWeights) "Pesos personalizados activos en el mapa" else "Usando preset: ${selectedProfile.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = useCustomWeights,
                            onCheckedChange = onToggleCustomWeights,
                        )
                    }

                    WeightSliderRow(
                        label = "wₜ · Tiempo de Viaje (BPR)",
                        value = weights.wTime,
                        normalizedPct = (norm.wTime * 100).roundToInt(),
                        accent = MaterialTheme.colorScheme.primary,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wTime = it))
                        },
                    )
                    WeightSliderRow(
                        label = "w_seg · Seguridad Vial (IPAT / Iluminación)",
                        value = weights.wSafety,
                        normalizedPct = (norm.wSafety * 100).roundToInt(),
                        accent = BogoColors.SafeEmerald,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wSafety = it))
                        },
                    )
                    WeightSliderRow(
                        label = "w_pav · Estado del Pavimento (ICP / Obras)",
                        value = weights.wPavement,
                        normalizedPct = (norm.wPavement * 100).roundToInt(),
                        accent = BogoColors.TransitBlue,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wPavement = it))
                        },
                    )
                    WeightSliderRow(
                        label = "w_cam · Prevención Cámaras Salvavidas",
                        value = weights.wCameras,
                        normalizedPct = (norm.wCameras * 100).roundToInt(),
                        accent = BogoColors.CicloviaViolet,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wCameras = it))
                        },
                    )
                    WeightSliderRow(
                        label = "w_eco · Eficiencia Energética / Pendientes",
                        value = weights.wEco,
                        normalizedPct = (norm.wEco * 100).roundToInt(),
                        accent = BogoColors.EcoTeal,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wEco = it))
                        },
                    )
                    WeightSliderRow(
                        label = "w_d · Longitud Física del Recorrido",
                        value = weights.wDistance,
                        normalizedPct = (norm.wDistance * 100).roundToInt(),
                        accent = BogoColors.WarningAmber,
                        onChange = {
                            onToggleCustomWeights(true)
                            onWeightsChange(weights.copy(wDistance = it))
                        },
                    )

                    Button(
                        onClick = onResetWeights,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("${strings.resetWeightsButton} · ${selectedProfile.shortTitle}", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }

        // 3. Evaluación Experimental de los Corredores Críticos (Sección 7 Tesis)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.benchmarksTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Solo Tiempo vs BSRE Equilibrada vs BSRE Ruta Segura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BogoColors.SafeEmeraldSoft,
                    modifier = Modifier.clickable(onClick = onShareBenchmark),
                ) {
                    Text(
                        text = strings.exportBenchmarkButton,
                        color = BogoColors.SafeEmerald,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }

        items(benchmarks, key = { it.corridorName }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                        Text(
                            text = item.corridorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${strings.inspectOnMapButton} →",
                            style = MaterialTheme.typography.labelMedium,
                            color = BogoColors.TransitBlue,
                            modifier = Modifier.clickable {
                                onInspectCorridorOnMap(item.originId, item.destinationId)
                            },
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    BenchmarkRow(
                        label = "Solo Tiempo",
                        accent = BogoColors.WarningAmber,
                        durationMin = item.conventionalFastest.totalDurationMin,
                        distKm = item.conventionalFastest.totalDistanceKm,
                        safety = item.conventionalFastest.safetyScore,
                        icp = item.conventionalFastest.pavementScore,
                        cameras = item.conventionalFastest.totalCameras,
                    )
                    BenchmarkRow(
                        label = "BSRE Equil.",
                        accent = MaterialTheme.colorScheme.primary,
                        durationMin = item.bsreBalanced.totalDurationMin,
                        distKm = item.bsreBalanced.totalDistanceKm,
                        safety = item.bsreBalanced.safetyScore,
                        icp = item.bsreBalanced.pavementScore,
                        cameras = item.bsreBalanced.totalCameras,
                    )
                    BenchmarkRow(
                        label = "BSRE Segura",
                        accent = BogoColors.SafeEmerald,
                        durationMin = item.bsreSafe.totalDurationMin,
                        distKm = item.bsreSafe.totalDistanceKm,
                        safety = item.bsreSafe.safetyScore,
                        icp = item.bsreSafe.pavementScore,
                        cameras = item.bsreSafe.totalCameras,
                    )
                }
            }
        }

        // 4. Panel de Seguridad e Integridad de Datos (OWASP MASVS + Ley 1581)
        if (securityAudit != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.securityAuditTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (securityAudit.allPassed) BogoColors.SafeEmeraldSoft else BogoColors.AlertCrimsonSoft,
                            ) {
                                Text(
                                    text = "${securityAudit.passedCount}/${securityAudit.totalCount} OK",
                                    color = if (securityAudit.allPassed) BogoColors.SafeEmerald else BogoColors.AlertCrimson,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = if (privacyMode) {
                                "Modo Privacidad ACTIVO: dígito de placa oculto y coordenadas difuminadas."
                            } else {
                                "Minimización de datos activa (sin placas completas ni respaldos ADB)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        securityAudit.checks.forEach { check ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (check.passed) BogoColors.SafeEmeraldSoft else BogoColors.AlertCrimsonSoft)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${check.id} · ${check.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BogoColors.Navy,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = check.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (check.passed) "✓" else "✕",
                                    color = if (check.passed) BogoColors.SafeEmerald else BogoColors.AlertCrimson,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Créditos Académicos y Trazabilidad
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.authorsCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${LegalMetadata.AUTHOR_NAME} · Asesora: ${LegalMetadata.ADVISOR_NAME}\n" +
                            "${LegalMetadata.UNIVERSITY_NAME} · ${LegalMetadata.FACULTY_NAME}.\n" +
                            "Fuentes: IDECA (POT Decreto 555/2021), SDM (IPAT / SIMUR / CGT), " +
                            "TransMilenio S.A., IDU, IDRD, ANSV y © OpenStreetMap contributors (ODbL).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun WeightSliderRow(
    label: String,
    value: Double,
    normalizedPct: Int,
    accent: Color,
    onChange: (Double) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$normalizedPct%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
        }
        Slider(
            value = value.toFloat().coerceIn(0f, 1f),
            onValueChange = { onChange(it.toDouble()) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
            ),
        )
    }
}

@Composable
private fun BenchmarkRow(
    label: String,
    accent: Color,
    durationMin: Double,
    distKm: Double,
    safety: Int,
    icp: Int,
    cameras: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.1f),
        )
        Text(
            text = "${durationMin.roundToInt()}m / ${FormatUtils.dec1(distKm)}km",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.2f),
        )
        Text(
            text = "Seg $safety",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = BogoColors.SafeEmerald,
            modifier = Modifier.weight(0.75f),
        )
        Text(
            text = "ICP $icp",
            style = MaterialTheme.typography.labelSmall,
            color = BogoColors.TransitBlue,
            modifier = Modifier.weight(0.75f),
        )
        Text(
            text = "$cameras cam",
            style = MaterialTheme.typography.labelSmall,
            color = BogoColors.AlertCrimson,
            modifier = Modifier.weight(0.7f),
        )
    }
}
