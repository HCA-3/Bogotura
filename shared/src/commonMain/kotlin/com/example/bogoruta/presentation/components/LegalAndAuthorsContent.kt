package com.example.bogoruta.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bogoruta.shared.generated.resources.Res
import bogoruta.shared.generated.resources.logo_bogoruta_mark
import com.example.bogoruta.core.i18n.BogoStrings
import com.example.bogoruta.core.preferences.LegalMetadata
import com.example.bogoruta.presentation.theme.BogoColors
import org.jetbrains.compose.resources.painterResource

/**
 * Tarjeta reutilizable de Autores, Directora de Trabajo de Grado e Institución
 * (Universidad Católica de Colombia — Ingeniería Industrial).
 */
@Composable
fun AuthorsCreditsCard(
    strings: BogoStrings,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!compact) {
                    Image(
                        painter = painterResource(Res.drawable.logo_bogoruta_mark),
                        contentDescription = "BogoRuta",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Column {
                    Text(
                        text = strings.authorsCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${LegalMetadata.UNIVERSITY_NAME} · ${LegalMetadata.CITY_YEAR}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            CreditRow(
                role = strings.authorRoleLabel,
                name = LegalMetadata.AUTHOR_NAME,
                detail = LegalMetadata.AUTHOR_EMAIL,
            )
            CreditRow(
                role = strings.advisorRoleLabel,
                name = LegalMetadata.ADVISOR_NAME,
                detail = LegalMetadata.FACULTY_NAME,
            )
            if (!compact) {
                CreditRow(
                    role = strings.thesisLabel,
                    name = LegalMetadata.THESIS_TITLE,
                    detail = "BogoRuta ${LegalMetadata.APP_VERSION} · BSRE + CVRPTW",
                )
            }
        }
    }
}

@Composable
private fun CreditRow(
    role: String,
    name: String,
    detail: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = role,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Texto completo de Términos y Condiciones, Política de Privacidad (Ley 1581 de 2012)
 * y Atribuciones Cartográficas (OpenStreetMap ODbL, OSRM, Nominatim y Datos Abiertos Bogotá).
 */
@Composable
fun FullTermsAndPrivacyBody(
    strings: BogoStrings,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LegalClause(strings.termsSection1Title, strings.termsSection1Body)
        LegalClause(strings.termsSection2Title, strings.termsSection2Body)
        LegalClause(strings.termsSection3Title, strings.termsSection3Body)
        LegalClause(strings.termsSection4Title, strings.termsSection4Body)
        LegalClause(strings.termsSection5Title, strings.termsSection5Body)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = strings.openDataAttributionTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.openDataAttributionBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LegalClause(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

enum class LegalDialogMode { TERMS, AUTHORS }

@Composable
fun LegalViewerDialog(
    mode: LegalDialogMode,
    strings: BogoStrings,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (mode == LegalDialogMode.TERMS) strings.termsCardTitle else strings.authorsCardTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (mode == LegalDialogMode.TERMS) {
                    Text(
                        text = "BogoRuta ${LegalMetadata.APP_VERSION} · v${LegalMetadata.CURRENT_TERMS_VERSION}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BogoColors.SafeEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    FullTermsAndPrivacyBody(strings = strings)
                } else {
                    AuthorsCreditsCard(strings = strings, compact = false)
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.openDataAttributionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = strings.openDataAttributionBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeLabel, fontWeight = FontWeight.Bold)
            }
        },
    )
}
