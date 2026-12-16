package com.example.bogoruta.core.preferences

/**
 * Modos de apariencia de la aplicación siguiendo Material Design 3 y accesibilidad WCAG.
 */
enum class AppThemeMode(val storageKey: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK"),
    HIGH_CONTRAST("HIGH_CONTRAST"),
    ;

    fun resolvesDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
        HIGH_CONTRAST -> false
    }

    companion object {
        fun fromKey(key: String?, fallbackDark: Boolean = false): AppThemeMode {
            return entries.firstOrNull { it.storageKey == key }
                ?: if (fallbackDark) DARK else SYSTEM
        }
    }
}

/**
 * Idioma de la aplicación: opción automática según el sistema + los 5 idiomas principales
 * (Español, English, Português, Français, Deutsch), mostrados siempre en su nombre nativo.
 */
enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val bcp47Tag: String,
) {
    SYSTEM("system", "Sistema", "es-CO"),
    ES("es", "Español", "es-CO"),
    EN("en", "English", "en-US"),
    PT("pt", "Português", "pt-BR"),
    FR("fr", "Français", "fr-FR"),
    DE("de", "Deutsch", "de-DE"),
    ;

    /**
     * Resuelve el idioma efectivo (nunca retorna SYSTEM).
     */
    fun resolve(systemLanguageCode: String): AppLanguage {
        if (this != SYSTEM) return this
        val norm = systemLanguageCode.trim().lowercase().take(2)
        return when (norm) {
            "en" -> EN
            "pt" -> PT
            "fr" -> FR
            "de" -> DE
            else -> ES
        }
    }

    companion object {
        val FIVE_MAIN_LANGUAGES: List<AppLanguage> = listOf(ES, EN, PT, FR, DE)

        fun fromCode(code: String?): AppLanguage {
            val norm = code?.trim()?.lowercase()
            return entries.firstOrNull { it.code == norm } ?: SYSTEM
        }
    }
}

object LegalMetadata {
    const val CURRENT_TERMS_VERSION = "3.1"
    const val APP_VERSION = "v3.1"
    const val AUTHOR_NAME = "David Santiago Castelblanco Artunduaga"
    const val AUTHOR_EMAIL = "dscastelblanco57@ucatolica.edu.co"
    const val ADVISOR_NAME = "Ing. Francy Rocío Castellanos Oviedo, M.Sc."
    const val ADVISOR_ROLE_ES = "Docente Asesora · Ingeniera Industrial · Mg. Ingeniería Administrativa"
    const val UNIVERSITY_NAME = "Universidad Católica de Colombia"
    const val FACULTY_NAME = "Facultad de Ingeniería · Programa de Ingeniería Industrial"
    const val THESIS_TITLE = "Modelo de Optimización de Rutas para Reducción de Costos Logísticos en Empresas de Bogotá D.C."
    const val CITY_YEAR = "Bogotá D.C., Colombia · 2026"
}
