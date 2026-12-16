package com.example.bogoruta.core.platform

import androidx.compose.runtime.Composable
import com.example.bogoruta.domain.model.GeoPoint

data class PersistedSettings(
    val plateLastDigit: Int,
    val vehicleTypeName: String,
    val hasPicoYPlacaSolidario: Boolean,
    val avoidTolls: Boolean,
    val darkTheme: Boolean,
    val privacyMode: Boolean,
    val voiceEnabled: Boolean,
    val mapModeName: String,
    val profileName: String,
    val scenarioName: String,
    val onboardingCompleted: Boolean = true,
    val fleetDepotId: String = "corferias",
    val encodedFleetVehicles: String? = null,
    val encodedDeliveryStops: String? = null,
    val encodedIncidents: String? = null,
)

/**
 * Servicios nativos de plataforma multiplataforma:
 * - Persistencia local privada completa (preferencias, flotas, entregas, incidentes y onboarding)
 * - Guía por voz offline (TextToSpeech español Colombia)
 * - Compartir manifiestos y benchmarks (Android Share Sheet)
 * - Ubicación GPS puntual y seguimiento GPS continuo en Modo Conducción Activa
 */
interface BogoPlatformServices {
    fun loadSettings(): PersistedSettings?
    fun saveSettings(settings: PersistedSettings)
    fun speakNavigation(text: String)
    fun stopSpeaking()
    fun shareText(title: String, content: String)
    fun requestCurrentLocation(onResult: (GeoPoint?, String) -> Unit)
    fun startLiveLocationUpdates(onLocation: (GeoPoint) -> Unit)
    fun stopLiveLocationUpdates()
}

@Composable
expect fun rememberPlatformServices(): BogoPlatformServices
