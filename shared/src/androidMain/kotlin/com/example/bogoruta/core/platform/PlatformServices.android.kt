package com.example.bogoruta.core.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.domain.model.GeoPoint
import java.util.Locale

private const val PREFS_NAME = "bogoruta_private_prefs"

@Composable
actual fun rememberPlatformServices(): BogoPlatformServices {
    val context = LocalContext.current
    var pendingLocationCallback by remember { mutableStateOf<((GeoPoint?, String) -> Unit)?>(null) }
    var activeLocationListener by remember { mutableStateOf<LocationListener?>(null) }

    val ttsState = remember(context) {
        var ready = false
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val esCo = Locale.Builder().setLanguage("es").setRegion("CO").build()
                val res = engine.setLanguage(esCo)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.Builder().setLanguage("es").build())
                }
                engine.setSpeechRate(1.02f)
                ready = true
            }
        }
        Pair(engine) { ready }
    }

    DisposableEffect(ttsState.first) {
        onDispose {
            ttsState.first.stop()
            ttsState.first.shutdown()
            activeLocationListener?.let { listener ->
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                runCatching { lm?.removeUpdates(listener) }
                activeLocationListener = null
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val cb = pendingLocationCallback
        pendingLocationCallback = null
        if (cb != null) {
            if (granted) {
                resolveAndroidLocation(context, cb)
            } else {
                cb(null, "Permiso de ubicación denegado. Puedes elegir tu origen manualmente.")
            }
        }
    }

    return remember(context, ttsState, permissionLauncher) {
        object : BogoPlatformServices {
            private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            override fun loadSettings(): PersistedSettings? {
                if (!prefs.contains("plate_digit") && !prefs.contains("terms_accepted_v31")) return null
                val legacyDark = prefs.getBoolean("dark_theme", false)
                val themeMode = prefs.getString("theme_mode", null) ?: if (legacyDark) "DARK" else "SYSTEM"
                return PersistedSettings(
                    plateLastDigit = InputSanitizer.sanitizePlateDigit(prefs.getInt("plate_digit", 4)),
                    vehicleTypeName = prefs.getString("vehicle_type", "GASOLINE_CAR") ?: "GASOLINE_CAR",
                    hasPicoYPlacaSolidario = prefs.getBoolean("pyp_solidario", false),
                    avoidTolls = prefs.getBoolean("avoid_tolls", false),
                    darkTheme = legacyDark,
                    privacyMode = prefs.getBoolean("privacy_mode", false),
                    voiceEnabled = prefs.getBoolean("voice_enabled", true),
                    mapModeName = prefs.getString("map_mode", "OSM_STREET") ?: "OSM_STREET",
                    profileName = prefs.getString("profile", "BALANCED") ?: "BALANCED",
                    scenarioName = prefs.getString("scenario", "PEAK_MORNING") ?: "PEAK_MORNING",
                    onboardingCompleted = prefs.getBoolean("onboarding_completed", false),
                    fleetDepotId = prefs.getString("fleet_depot_id", "corferias") ?: "corferias",
                    encodedFleetVehicles = prefs.getString("fleet_vehicles_v3", null),
                    encodedDeliveryStops = prefs.getString("delivery_stops_v3", null),
                    encodedIncidents = prefs.getString("citizen_incidents_v3", null),
                    themeModeName = themeMode,
                    languageCode = prefs.getString("language_code", "system") ?: "system",
                    termsAccepted = prefs.getBoolean("terms_accepted_v31", false),
                    termsVersion = prefs.getString("terms_version", "") ?: "",
                )
            }

            override fun saveSettings(settings: PersistedSettings) {
                prefs.edit()
                    .putInt("plate_digit", InputSanitizer.sanitizePlateDigit(settings.plateLastDigit))
                    .putString("vehicle_type", settings.vehicleTypeName)
                    .putBoolean("pyp_solidario", settings.hasPicoYPlacaSolidario)
                    .putBoolean("avoid_tolls", settings.avoidTolls)
                    .putBoolean("dark_theme", settings.darkTheme)
                    .putBoolean("privacy_mode", settings.privacyMode)
                    .putBoolean("voice_enabled", settings.voiceEnabled)
                    .putString("map_mode", settings.mapModeName)
                    .putString("profile", settings.profileName)
                    .putString("scenario", settings.scenarioName)
                    .putBoolean("onboarding_completed", settings.onboardingCompleted)
                    .putString("fleet_depot_id", settings.fleetDepotId)
                    .putString("fleet_vehicles_v3", settings.encodedFleetVehicles)
                    .putString("delivery_stops_v3", settings.encodedDeliveryStops)
                    .putString("citizen_incidents_v3", settings.encodedIncidents)
                    .putString("theme_mode", settings.themeModeName)
                    .putString("language_code", settings.languageCode)
                    .putBoolean("terms_accepted_v31", settings.termsAccepted)
                    .putString("terms_version", settings.termsVersion)
                    .apply()
            }

            override fun getSystemLanguageCode(): String {
                return Locale.getDefault().language.ifBlank { "es" }
            }

            override fun setSpeechLanguage(bcp47Tag: String) {
                if (!ttsState.second()) return
                val locale = Locale.forLanguageTag(bcp47Tag)
                val res = ttsState.first.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val langOnly = bcp47Tag.substringBefore("-").ifBlank { "es" }
                    ttsState.first.setLanguage(Locale.forLanguageTag(langOnly))
                }
            }

            override fun speakNavigation(text: String) {
                if (ttsState.second()) {
                    ttsState.first.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bogoruta_nav")
                }
            }

            override fun stopSpeaking() {
                ttsState.first.stop()
            }

            override fun shareText(title: String, content: String) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, content)
                }
                val chooser = Intent.createChooser(sendIntent, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }

            override fun requestCurrentLocation(onResult: (GeoPoint?, String) -> Unit) {
                val fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarseOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fineOk || coarseOk) {
                    resolveAndroidLocation(context, onResult)
                } else {
                    pendingLocationCallback = onResult
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    )
                }
            }

            @SuppressLint("MissingPermission")
            override fun startLiveLocationUpdates(onLocation: (GeoPoint) -> Unit) {
                val fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarseOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!fineOk && !coarseOk) return

                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
                stopLiveLocationUpdates()

                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        val gp = GeoPoint(location.latitude, location.longitude)
                        if (InputSanitizer.isWithinBogotaGeofence(gp)) {
                            onLocation(gp)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }

                activeLocationListener = listener
                listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
                    runCatching {
                        if (lm.isProviderEnabled(provider)) {
                            lm.requestLocationUpdates(provider, 2500L, 10f, listener, Looper.getMainLooper())
                        }
                    }
                }
            }

            override fun stopLiveLocationUpdates() {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
                activeLocationListener?.let { listener ->
                    runCatching { lm.removeUpdates(listener) }
                    activeLocationListener = null
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun resolveAndroidLocation(
    context: Context,
    onResult: (GeoPoint?, String) -> Unit,
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(null, "Servicio GPS no disponible en este dispositivo.")
            return
        }
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        if (best == null) {
            onResult(null, "Sin señal GPS reciente. Activa la ubicación o elige tu origen en la lista.")
            return
        }
        val gp = GeoPoint(best.latitude, best.longitude)
        if (!InputSanitizer.isWithinBogotaGeofence(gp)) {
            onResult(null, "Tu GPS está fuera de Bogotá D.C. (${best.latitude.toString().take(6)}, ${best.longitude.toString().take(7)}).")
        } else {
            onResult(gp, "Ubicación GPS detectada en Bogotá D.C.")
        }
    } catch (_: Throwable) {
        onResult(null, "No se pudo leer el GPS en este momento.")
    }
}
