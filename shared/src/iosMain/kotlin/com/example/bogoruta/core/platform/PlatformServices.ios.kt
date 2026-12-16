package com.example.bogoruta.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.bogoruta.domain.model.GeoPoint
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

@Composable
actual fun rememberPlatformServices(): BogoPlatformServices {
    return remember {
        object : BogoPlatformServices {
            private val defaults = NSUserDefaults.standardUserDefaults

            override fun loadSettings(): PersistedSettings? {
                if (defaults.objectForKey("bogoruta_plate_digit") == null && defaults.objectForKey("bogoruta_terms_accepted_v31") == null) return null
                val legacyDark = defaults.boolForKey("bogoruta_dark_theme")
                return PersistedSettings(
                    plateLastDigit = defaults.integerForKey("bogoruta_plate_digit").toInt().coerceIn(0, 9),
                    vehicleTypeName = defaults.stringForKey("bogoruta_vehicle_type") ?: "GASOLINE_CAR",
                    hasPicoYPlacaSolidario = defaults.boolForKey("bogoruta_pyp_solidario"),
                    avoidTolls = defaults.boolForKey("bogoruta_avoid_tolls"),
                    darkTheme = legacyDark,
                    privacyMode = defaults.boolForKey("bogoruta_privacy_mode"),
                    voiceEnabled = defaults.boolForKey("bogoruta_voice_enabled"),
                    mapModeName = defaults.stringForKey("bogoruta_map_mode") ?: "OSM_STREET",
                    profileName = defaults.stringForKey("bogoruta_profile") ?: "BALANCED",
                    scenarioName = defaults.stringForKey("bogoruta_scenario") ?: "PEAK_MORNING",
                    onboardingCompleted = defaults.boolForKey("bogoruta_onboarding_completed"),
                    fleetDepotId = defaults.stringForKey("bogoruta_fleet_depot") ?: "corferias",
                    encodedFleetVehicles = defaults.stringForKey("bogoruta_fleet_vehicles_v3"),
                    encodedDeliveryStops = defaults.stringForKey("bogoruta_delivery_stops_v3"),
                    encodedIncidents = defaults.stringForKey("bogoruta_incidents_v3"),
                    themeModeName = defaults.stringForKey("bogoruta_theme_mode") ?: if (legacyDark) "DARK" else "SYSTEM",
                    languageCode = defaults.stringForKey("bogoruta_language_code") ?: "system",
                    termsAccepted = defaults.boolForKey("bogoruta_terms_accepted_v31"),
                    termsVersion = defaults.stringForKey("bogoruta_terms_version") ?: "",
                )
            }

            override fun saveSettings(settings: PersistedSettings) {
                defaults.setInteger(settings.plateLastDigit.toLong(), forKey = "bogoruta_plate_digit")
                defaults.setObject(settings.vehicleTypeName, forKey = "bogoruta_vehicle_type")
                defaults.setBool(settings.hasPicoYPlacaSolidario, forKey = "bogoruta_pyp_solidario")
                defaults.setBool(settings.avoidTolls, forKey = "bogoruta_avoid_tolls")
                defaults.setBool(settings.darkTheme, forKey = "bogoruta_dark_theme")
                defaults.setBool(settings.privacyMode, forKey = "bogoruta_privacy_mode")
                defaults.setBool(settings.voiceEnabled, forKey = "bogoruta_voice_enabled")
                defaults.setObject(settings.mapModeName, forKey = "bogoruta_map_mode")
                defaults.setObject(settings.profileName, forKey = "bogoruta_profile")
                defaults.setObject(settings.scenarioName, forKey = "bogoruta_scenario")
                defaults.setBool(settings.onboardingCompleted, forKey = "bogoruta_onboarding_completed")
                defaults.setObject(settings.fleetDepotId, forKey = "bogoruta_fleet_depot")
                defaults.setObject(settings.encodedFleetVehicles, forKey = "bogoruta_fleet_vehicles_v3")
                defaults.setObject(settings.encodedDeliveryStops, forKey = "bogoruta_delivery_stops_v3")
                defaults.setObject(settings.encodedIncidents, forKey = "bogoruta_incidents_v3")
                defaults.setObject(settings.themeModeName, forKey = "bogoruta_theme_mode")
                defaults.setObject(settings.languageCode, forKey = "bogoruta_language_code")
                defaults.setBool(settings.termsAccepted, forKey = "bogoruta_terms_accepted_v31")
                defaults.setObject(settings.termsVersion, forKey = "bogoruta_terms_version")
            }

            override fun getSystemLanguageCode(): String {
                val first = NSLocale.preferredLanguages.firstOrNull()?.toString() ?: "es"
                return first.take(2).lowercase()
            }

            override fun setSpeechLanguage(bcp47Tag: String) = Unit

            override fun speakNavigation(text: String) = Unit
            override fun stopSpeaking() = Unit
            override fun shareText(title: String, content: String) = Unit
            override fun requestCurrentLocation(onResult: (GeoPoint?, String) -> Unit) {
                onResult(null, "Selecciona tu origen manualmente en Bogotá D.C.")
            }

            override fun startLiveLocationUpdates(onLocation: (GeoPoint) -> Unit) = Unit
            override fun stopLiveLocationUpdates() = Unit
        }
    }
}
