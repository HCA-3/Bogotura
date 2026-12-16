package com.example.bogoruta.core.util

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Utilidades de formateo numérico 100% multiplataforma (Android & iOS).
 */
object FormatUtils {
    fun dec1(value: Double): String {
        val scaled = (value * 10.0).roundToInt()
        val whole = scaled / 10
        val frac = abs(scaled % 10)
        return "$whole.$frac"
    }

    fun dec2(value: Double): String {
        val scaled = (value * 100.0).roundToInt()
        val whole = scaled / 100
        val frac = abs(scaled % 100)
        val fracStr = if (frac < 10) "0$frac" else "$frac"
        return "$whole.$fracStr"
    }

    fun thousands(value: Int): String {
        val s = value.toString()
        val out = StringBuilder()
        var count = 0
        for (i in s.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0 && s[i] != '-') {
                out.append('.')
            }
            out.append(s[i])
            count++
        }
        return out.reverse().toString()
    }
}
