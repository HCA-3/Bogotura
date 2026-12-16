package com.example.bogoruta.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.bogoruta.core.i18n.BogoStrings
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.core.preferences.LegalMetadata
import com.example.bogoruta.presentation.theme.BogoColors

/**
 * Panel completo de Configuración (Material 3):
 * - Tema visual: Sistema / Claro / Oscuro / Alto Contraste (WCAG AAA)
 * - Idioma: Según el sistema + los 5 idiomas principales (Español, English, Português, Français, Deutsch)
 * - Privacidad Ley 1581 y Guía por Voz offline (TTS)
 * - Términos y Condiciones, Autores y Atribuciones de Datos Abiertos
 */
@Composable
fun SettingsDialog(
    strings: BogoStrings,
    selectedThemeMode: AppThemeMode,
    selectedLanguage: AppLanguage,
    systemLanguageCode: String,
    privacyMode: Boolean,
    voiceGuidanceEnabled: Boolean,
    termsAccepted: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleVoiceGuidance: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var legalDialogMode by remember { mutableStateOf<LegalDialogMode?>(null) }
    val detectedLang = AppLanguage.SYSTEM.resolve(systemLanguageCode)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = strings.settingsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 490.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. TEMA Y APARIENCIA (M3 Segmented Grid 2x2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.themeSectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeOptionChip(
                            label = strings.themeSystem,
                            selected = selectedThemeMode == AppThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeOptionChip(
                            label = strings.themeLight,
                            selected = selectedThemeMode == AppThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeOptionChip(
                            label = strings.themeDark,
                            selected = selectedThemeMode == AppThemeMode.DARK,
                            onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeOptionChip(
                            label = strings.themeHighContrast,
                            selected = selectedThemeMode == AppThemeMode.HIGH_CONTRAST,
                            onClick = { onSelectThemeMode(AppThemeMode.HIGH_CONTRAST) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (selectedThemeMode == AppThemeMode.HIGH_CONTRAST) {
                        Text(
                            text = strings.themeHighContrastDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                // 2. IDIOMA DE LA APLICACIÓN (Sistema + 5 idiomas principales en su nombre nativo)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.languageSectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    LanguageRowItem(
                        title = strings.languageSystemOption,
                        subtitle = "${strings.languageSystemDetectedPrefix}: ${detectedLang.nativeLabel}",
                        selected = selectedLanguage == AppLanguage.SYSTEM,
                        onClick = { onSelectLanguage(AppLanguage.SYSTEM) },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(AppLanguage.ES, AppLanguage.EN, AppLanguage.PT).forEach { lang ->
                            ThemeOptionChip(
                                label = lang.nativeLabel,
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(AppLanguage.FR, AppLanguage.DE).forEach { lang ->
                            ThemeOptionChip(
                                label = lang.nativeLabel,
                                selected = selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                // 3. PRIVACIDAD Y VOZ
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.privacyAndVoiceTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = strings.privacyModeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.privacyModeDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = privacyMode, onCheckedChange = onTogglePrivacyMode)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = strings.voiceGuidanceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.voiceGuidanceDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = voiceGuidanceEnabled, onCheckedChange = onToggleVoiceGuidance)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                // 4. LEGAL, TÉRMINOS Y AUTORES
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.legalAndCreditsSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (termsAccepted) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BogoColors.SafeEmeraldSoft,
                            ) {
                                Text(
                                    text = "${strings.termsAcceptedBadge} · v${LegalMetadata.CURRENT_TERMS_VERSION}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BogoColors.SafeEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { legalDialogMode = LegalDialogMode.TERMS },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.viewTermsButton, style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = { legalDialogMode = LegalDialogMode.AUTHORS },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.viewAuthorsButton, style = MaterialTheme.typography.labelMedium)
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${LegalMetadata.AUTHOR_NAME} · ${LegalMetadata.UNIVERSITY_NAME} (${LegalMetadata.APP_VERSION})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeLabel, fontWeight = FontWeight.Bold)
            }
        },
    )

    legalDialogMode?.let { mode ->
        LegalViewerDialog(
            mode = mode,
            strings = strings,
            onDismiss = { legalDialogMode = null },
        )
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) BogoColors.Gold else MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun LanguageRowItem(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Surface(
                shape = RoundedCornerShape(50),
                color = BogoColors.SafeEmerald,
            ) {
                Text(
                    text = "OK",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
