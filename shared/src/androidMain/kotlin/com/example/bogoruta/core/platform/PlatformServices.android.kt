package com.example.bogoruta.core.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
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

    val ttsState = remember(context) {
        var ready = false
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine.setLanguage(Locale("es", "CO"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale("es"))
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
                if (!prefs.contains("plate_digit")) return null
                return PersistedSettings(
                    plateLastDigit = InputSanitizer.sanitizePlateDigit(prefs.getInt("plate_digit", 4)),
                    vehicleTypeName = prefs.getString("vehicle_type", "GASOLINE_CAR") ?: "GASOLINE_CAR",
                    hasPicoYPlacaSolidario = prefs.getBoolean("pyp_solidario", false),
                    avoidTolls = prefs.getBoolean("avoid_tolls", false),
                    darkTheme = prefs.getBoolean("dark_theme", false),
                    privacyMode = prefs.getBoolean("privacy_mode", false),
                    voiceEnabled = prefs.getBoolean("voice_enabled", true),
                    mapModeName = prefs.getString("map_mode", "OSM_STREET") ?: "OSM_STREET",
                    profileName = prefs.getString("profile", "BALANCED") ?: "BALANCED",
                    scenarioName = prefs.getString("scenario", "PEAK_MORNING") ?: "PEAK_MORNING",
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
                    .apply()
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
