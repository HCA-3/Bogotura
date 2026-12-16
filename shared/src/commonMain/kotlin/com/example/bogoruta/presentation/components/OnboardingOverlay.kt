package com.example.bogoruta.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bogoruta.shared.generated.resources.Res
import bogoruta.shared.generated.resources.logo_bogoruta_mark
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.theme.BogoColors
import org.jetbrains.compose.resources.painterResource

/**
 * Flujo rápido de bienvenida (primera vez) para configurar placa, vehículo y prioridad BSRE.
 */
@Composable
fun OnboardingOverlay(
    initialDigit: Int,
    initialVehicleType: VehicleType,
    initialProfile: RoutingProfile,
    onFinish: (plateDigit: Int, vehicleType: VehicleType, profile: RoutingProfile) -> Unit,
    onSkip: () -> Unit,
) {
    var digit by remember { mutableIntStateOf(initialDigit) }
    var vehicleType by remember { mutableStateOf(initialVehicleType) }
    var profile by remember { mutableStateOf(initialProfile) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BogoColors.Navy.copy(alpha = 0.94f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.logo_bogoruta_mark),
                    contentDescription = "BogoRuta",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Text(
                    text = "Bienvenido a BogoRuta",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BogoColors.Navy,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Configura tu vehículo en 10 segundos para activar Pico y Placa Bogotá, alertas de Cámaras Salvavidas y rutas BSRE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BogoColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )

                // 1. Último dígito de placa
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "1. Último dígito de tu placa (privacidad Ley 1581)",
                        style = MaterialTheme.typography.titleSmall,
                        color = BogoColors.Navy,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        (0..4).forEach { d ->
                            OnboardingDigitCell(d, digit == d, { digit = d }, Modifier.weight(1f))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        (5..9).forEach { d ->
                            OnboardingDigitCell(d, digit == d, { digit = d }, Modifier.weight(1f))
                        }
                    }
                }

                // 2. Tipo de vehículo
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "2. Tipo de vehículo",
                        style = MaterialTheme.typography.titleSmall,
                        color = BogoColors.Navy,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VehicleType.entries.forEach { vt ->
                            val selected = vt == vehicleType
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BogoColors.Navy else BogoColors.SurfaceBg,
                                modifier = Modifier.clickable { vehicleType = vt },
                            ) {
                                Text(
                                    text = vt.shortLabel,
                                    color = if (selected) BogoColors.Gold else BogoColors.TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Prioridad por defecto BSRE
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "3. Prioridad de ruteo preferida",
                        style = MaterialTheme.typography.titleSmall,
                        color = BogoColors.Navy,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            RoutingProfile.BALANCED,
                            RoutingProfile.SAFE_DRIVING,
                            RoutingProfile.ZERO_FINES,
                            RoutingProfile.PAVEMENT_CARE,
                            RoutingProfile.ECO_ELECTRIC,
                        ).forEach { prof ->
                            val selected = prof == profile
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BogoColors.SafeEmerald else BogoColors.SurfaceBg,
                                modifier = Modifier.clickable { profile = prof },
                            ) {
                                Text(
                                    text = prof.shortTitle,
                                    color = if (selected) Color.White else BogoColors.TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = { onFinish(digit, vehicleType, profile) },
                    colors = ButtonDefaults.buttonColors(containerColor = BogoColors.SafeEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = "¡Comenzar en BogoRuta!",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                TextButton(onClick = onSkip) {
                    Text("Omitir por ahora", color = BogoColors.TextMuted)
                }
            }
        }
    }
}

@Composable
private fun OnboardingDigitCell(
    digit: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BogoColors.Navy else BogoColors.SurfaceBg)
            .border(1.dp, if (selected) BogoColors.Gold else BogoColors.BorderLight, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$digit",
            color = if (selected) BogoColors.Gold else BogoColors.TextPrimary,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
