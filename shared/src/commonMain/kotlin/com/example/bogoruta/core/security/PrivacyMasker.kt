package com.example.bogoruta.core.security

import com.example.bogoruta.core.util.FormatUtils
import com.example.bogoruta.domain.model.GeoPoint
import kotlin.math.roundToInt

/**
 * Privacidad por diseño y minimización de datos (Ley 1581 de 2012 — Habeas Data Colombia).
 * BogoRuta nunca almacena placas completas ni ubicaciones exactas persistentes;
 * en Modo Privacidad oculta incluso el último dígito en pantalla y difumina coordenadas.
 */
object PrivacyMasker {

    fun formatPlateDisplay(lastDigit: Int, privacyMode: Boolean): String {
        val safeDigit = InputSanitizer.sanitizePlateDigit(lastDigit)
        return if (privacyMode) {
            "••• · •••"
        } else {
            "BOG · ••$safeDigit"
        }
    }

    fun formatTopBarBadge(lastDigit: Int, isRestricted: Boolean, privacyMode: Boolean): String {
        val safeDigit = InputSanitizer.sanitizePlateDigit(lastDigit)
        return when {
            privacyMode && isRestricted -> "PyP Activo"
            privacyMode && !isRestricted -> "Libre · Priv."
            isRestricted -> "PyP · Placa $safeDigit"
            else -> "Libre · $safeDigit"
        }
    }

    /**
     * En modo privacidad aplica redondeo espacial (~1.1 km) para proteger origen/destino exactos.
     */
    fun formatCoordinates(point: GeoPoint, privacyMode: Boolean): String {
        return if (privacyMode) {
            val latBlur = (point.lat * 100.0).roundToInt() / 100.0
            val lonBlur = (point.lon * 100.0).roundToInt() / 100.0
            "${FormatUtils.dec2(latBlur)}, ${FormatUtils.dec2(lonBlur)} (±1.1 km)"
        } else {
            "${FormatUtils.dec2(point.lat)}, ${FormatUtils.dec2(point.lon)}"
        }
    }
}
