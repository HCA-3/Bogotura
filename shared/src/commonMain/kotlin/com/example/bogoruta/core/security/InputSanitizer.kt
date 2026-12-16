package com.example.bogoruta.core.security

import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.GeoPoint

/**
 * Validación y sanitización defensiva de entradas del usuario y parámetros del motor BSRE.
 * Previene inyecciones de caracteres de control, valores NaN/Infinity y coordenadas fuera de Bogotá D.C.
 */
object InputSanitizer {
    // Rango geográfico oficial WGS84 de Bogotá D.C. (variables #37 y #38 del inventario maestro)
    const val BOGOTA_MIN_LAT = 4.30
    const val BOGOTA_MAX_LAT = 4.95
    const val BOGOTA_MIN_LON = -74.35
    const val BOGOTA_MAX_LON = -73.90

    private const val MAX_SEARCH_LEN = 64
    private val FORBIDDEN_QUERY_CHARS = setOf('<', '>', ';', '\'', '"', '\\', '`', '\u0000')

    fun sanitizeSearchQuery(raw: String): String {
        val cleaned = buildString(raw.length.coerceAtMost(MAX_SEARCH_LEN)) {
            for (ch in raw) {
                if (length >= MAX_SEARCH_LEN) break
                if (ch.code < 32 || ch in FORBIDDEN_QUERY_CHARS) continue
                append(ch)
            }
        }
        return cleaned.trimStart()
    }

    fun sanitizePlateDigit(digit: Int): Int = digit.coerceIn(0, 9)

    fun isValidNodeId(nodeId: String): Boolean {
        if (nodeId.length !in 2..40) return false
        return nodeId.all { it in 'a'..'z' || it in '0'..'9' || it == '_' }
    }

    fun isWithinBogotaGeofence(point: GeoPoint): Boolean {
        if (!point.lat.isFinite() || !point.lon.isFinite()) return false
        return point.lat in BOGOTA_MIN_LAT..BOGOTA_MAX_LAT &&
            point.lon in BOGOTA_MIN_LON..BOGOTA_MAX_LON
    }

    fun sanitizeWeights(weights: BsreWeights): BsreWeights {
        fun clean(v: Double): Double = if (v.isFinite()) v.coerceIn(0.0, 1.0) else 0.0
        return BsreWeights(
            wTime = clean(weights.wTime),
            wDistance = clean(weights.wDistance),
            wSafety = clean(weights.wSafety),
            wPavement = clean(weights.wPavement),
            wCameras = clean(weights.wCameras),
            wEco = clean(weights.wEco),
        )
    }
}
