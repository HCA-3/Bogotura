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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import com.example.bogoruta.core.i18n.BogoStrings
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.theme.BogoColors
import org.jetbrains.compose.resources.painterResource

/**
 * Flujo inicial obligatorio de 2 pasos al abrir BogoRuta por primera vez:
 * - Paso 1: Autores, créditos académicos (Universidad Católica de Colombia), Términos y Condiciones,
 *   Política de Privacidad (Ley 1581 de 2012) y Atribuciones OSM ODbL con consentimiento expreso (opt-in).
 * - Paso 2: Configuración rápida del vehículo (placa, energía y prioridad BSRE).
 */
@Composable
fun OnboardingOverlay(
    strings: BogoStrings,
    termsAlreadyAccepted: Boolean,
    selectedThemeMode: AppThemeMode,
    selectedLanguage: AppLanguage,
    initialDigit: Int,
    initialVehicleType: VehicleType,
    initialProfile: RoutingProfile,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAcceptTerms: () -> Unit,
    onFinish: (plateDigit: Int, vehicleType: VehicleType, profile: RoutingProfile) -> Unit,
    onSkipVehicleSetup: () -> Unit,
) {
    var step by remember(termsAlreadyAccepted) { mutableIntStateOf(if (termsAlreadyAccepted) 2 else 1) }
    var termsChecked by remember { mutableStateOf(false) }
    var expandFullTerms by remember { mutableStateOf(false) }

    var digit by remember { mutableIntStateOf(initialDigit) }
    var vehicleType by remember { mutableStateOf(initialVehicleType) }
    var profile by remember { mutableStateOf(initialProfile) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BogoColors.Navy.copy(alpha = 0.96f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                // Barra rápida de Idioma + Tema desde el arranque
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val quickLangs = listOf(AppLanguage.SYSTEM) + AppLanguage.FIVE_MAIN_LANGUAGES
                    quickLangs.forEach { lang ->
                        val active = lang == selectedLanguage
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { onSelectLanguage(lang) },
                        ) {
                            Text(
                                text = if (lang == AppLanguage.SYSTEM) strings.themeSystem else lang.code.uppercase(),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.clickable {
                            val next = when (selectedThemeMode) {
                                AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                                AppThemeMode.LIGHT -> AppThemeMode.DARK
                                AppThemeMode.DARK -> AppThemeMode.HIGH_CONTRAST
                                AppThemeMode.HIGH_CONTRAST -> AppThemeMode.SYSTEM
                            }
                            onSelectThemeMode(next)
                        },
                    ) {
                        Text(
                            text = strings.themeLabel(selectedThemeMode),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Image(
                    painter = painterResource(Res.drawable.logo_bogoruta_mark),
                    contentDescription = "BogoRuta",
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = if (step == 1) strings.stepLegalBadge else strings.stepVehicleBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                if (step == 1) {
                    Text(
                        text = strings.welcomeTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = strings.welcomeSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    // Autores y créditos académicos visibles al inicio
                    AuthorsCreditsCard(strings = strings, compact = false)

                    // Resumen legal + desplegable completo de Términos y Condiciones
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.termsCardTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.termsSection1Body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.termsSection3Body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            TextButton(
                                onClick = { expandFullTerms = !expandFullTerms },
                                modifier = Modifier.align(Alignment.Start),
                            ) {
                                Text(
                                    text = if (expandFullTerms) strings.termsHideFullToggle else strings.termsReadFullToggle,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (expandFullTerms) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                FullTermsAndPrivacyBody(strings = strings)
                            }
                        }
                    }

                    // Consentimiento expreso (opt-in desmarcado por defecto — Ley 1581 de 2012)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (termsChecked) BogoColors.SafeEmeraldSoft.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .clickable { termsChecked = !termsChecked }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = termsChecked,
                            onCheckedChange = { termsChecked = it },
                        )
                        Text(
                            text = strings.termsCheckboxText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }

                    if (!termsChecked) {
                        Text(
                            text = strings.termsRequiredHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = {
                            onAcceptTerms()
                            step = 2
                        },
                        enabled = termsChecked,
                        colors = ButtonDefaults.buttonColors(containerColor = BogoColors.SafeEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text(
                            text = strings.acceptAndContinueButton,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else {
                    // PASO 2: Configuración rápida del vehículo
                    Text(
                        text = strings.vehicleSetupTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = strings.vehicleSetupSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.plateDigitStepLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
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

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.vehicleTypeStepLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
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
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { vehicleType = vt },
                                ) {
                                    Text(
                                        text = vt.shortLabel,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.routingPriorityStepLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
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
                                    color = if (selected) BogoColors.SafeEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { profile = prof },
                                ) {
                                    Text(
                                        text = prof.shortTitle,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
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
                            text = strings.startAppButton,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    TextButton(onClick = onSkipVehicleSetup) {
                        Text(strings.skipVehicleSetupButton, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, if (selected) BogoColors.Gold else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$digit",
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
