package com.example.bogoruta

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import bogoruta.shared.generated.resources.Res
import bogoruta.shared.generated.resources.logo_bogoruta_mark
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bogoruta.core.i18n.BogoStrings
import com.example.bogoruta.core.i18n.LocalBogoStrings
import com.example.bogoruta.core.i18n.stringsFor
import com.example.bogoruta.core.platform.PersistedSettings
import com.example.bogoruta.core.platform.PersistenceCodec
import com.example.bogoruta.core.platform.rememberPlatformServices
import com.example.bogoruta.core.security.PrivacyMasker
import com.example.bogoruta.core.util.ReportExportFormatter
import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.OnboardingOverlay
import com.example.bogoruta.presentation.components.SettingsDialog
import com.example.bogoruta.presentation.features.enginelab.BsreEngineLabScreen
import com.example.bogoruta.presentation.features.fleet.FleetCoordinatorScreen
import com.example.bogoruta.presentation.features.opendata.OpenDataExplorerScreen
import com.example.bogoruta.presentation.features.routes.RoutePlannerScreen
import com.example.bogoruta.presentation.features.vehicle.VehiclePicoYPlacaScreen
import com.example.bogoruta.presentation.state.BogoRutaEvent
import com.example.bogoruta.presentation.state.BogoTab
import com.example.bogoruta.presentation.theme.BogoColors
import com.example.bogoruta.presentation.theme.BogoRutaTheme
import com.example.bogoruta.presentation.viewmodel.BogoRutaViewModel

@Composable
@Preview
fun App(
    viewModel: BogoRutaViewModel = viewModel { AppContainer.createBogoRutaViewModel() },
) {
    val platformServices = rememberPlatformServices()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pypStatus = uiState.picoYPlacaStatus
    val hideChromeForDriving = uiState.isNavigating && uiState.activeTab == BogoTab.ROUTES
    var settingsHydrated by remember { mutableStateOf(false) }
    val systemLanguageCode = remember(platformServices) { platformServices.getSystemLanguageCode() }
    val resolvedLanguage = remember(uiState.language, systemLanguageCode) {
        uiState.language.resolve(systemLanguageCode)
    }
    val strings = remember(resolvedLanguage) { stringsFor(resolvedLanguage) }
    val systemIsDark = isSystemInDarkTheme()
    val effectiveDark = uiState.themeMode.resolvesDark(systemIsDark)

    // 1. Cargar configuración persistida al iniciar la app
    LaunchedEffect(Unit) {
        platformServices.loadSettings()?.let { saved ->
            viewModel.onEvent(BogoRutaEvent.ApplyPersistedSettings(saved))
        }
        settingsHydrated = true
    }

    // 1b. Sincronizar idioma de voz offline (TTS) con el idioma activo
    LaunchedEffect(resolvedLanguage) {
        platformServices.setSpeechLanguage(resolvedLanguage.bcp47Tag)
    }

    // 2. Guardar preferencias, tema, idioma, T&C, flota, pedidos, incidentes y onboarding
    LaunchedEffect(
        settingsHydrated,
        uiState.vehicle,
        uiState.darkTheme,
        uiState.themeMode,
        uiState.language,
        uiState.termsAccepted,
        uiState.acceptedTermsVersion,
        uiState.privacyMode,
        uiState.voiceGuidanceEnabled,
        uiState.onboardingCompleted,
        uiState.mapMode,
        uiState.selectedProfile,
        uiState.selectedScenario,
        uiState.fleetDepotId,
        uiState.fleetVehicles,
        uiState.deliveryStops,
        uiState.activeIncidents,
    ) {
        if (settingsHydrated) {
            platformServices.saveSettings(
                PersistedSettings(
                    plateLastDigit = uiState.vehicle.plateLastDigit,
                    vehicleTypeName = uiState.vehicle.vehicleType.name,
                    hasPicoYPlacaSolidario = uiState.vehicle.hasPicoYPlacaSolidario,
                    avoidTolls = uiState.vehicle.avoidTolls,
                    darkTheme = uiState.darkTheme,
                    privacyMode = uiState.privacyMode,
                    voiceEnabled = uiState.voiceGuidanceEnabled,
                    mapModeName = uiState.mapMode.name,
                    profileName = uiState.selectedProfile.name,
                    scenarioName = uiState.selectedScenario.name,
                    onboardingCompleted = uiState.onboardingCompleted,
                    fleetDepotId = uiState.fleetDepotId,
                    encodedFleetVehicles = PersistenceCodec.encodeFleetVehicles(uiState.fleetVehicles),
                    encodedDeliveryStops = PersistenceCodec.encodeDeliveryStops(uiState.deliveryStops),
                    encodedIncidents = PersistenceCodec.encodeIncidents(uiState.activeIncidents),
                    themeModeName = uiState.themeMode.storageKey,
                    languageCode = uiState.language.code,
                    termsAccepted = uiState.termsAccepted,
                    termsVersion = uiState.acceptedTermsVersion,
                )
            )
        }
    }

    // 3. Seguimiento GPS continuo cuando Modo Conducción Activa está encendido
    LaunchedEffect(uiState.isNavigating) {
        if (uiState.isNavigating) {
            platformServices.startLiveLocationUpdates { pt ->
                viewModel.onEvent(BogoRutaEvent.OnLiveGpsUpdate(pt))
            }
        } else {
            platformServices.stopLiveLocationUpdates()
        }
    }

    // 4. Guía por voz offline (TTS) durante Modo Conducción Activa
    LaunchedEffect(uiState.isNavigating, uiState.activeNavigationStepIndex, uiState.voiceGuidanceEnabled, strings) {
        if (uiState.isNavigating && uiState.voiceGuidanceEnabled) {
            val step = uiState.activeRoute?.steps?.getOrNull(uiState.activeNavigationStepIndex)
            if (step != null) {
                val cameraAlert = if (step.cameraCount > 0) {
                    ". ${strings.gpsCameraWarningPrefix} ${step.speedLimitKmh} km/h."
                } else {
                    ""
                }
                platformServices.speakNavigation("${step.instruction}$cameraAlert")
            }
        } else {
            platformServices.stopSpeaking()
        }
    }

    CompositionLocalProvider(LocalBogoStrings provides strings) {
        BogoRutaTheme(themeMode = uiState.themeMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    topBar = {
                        if (!hideChromeForDriving) {
                            BogoTopBar(
                                strings = strings,
                                plateBadgeText = PrivacyMasker.formatTopBarBadge(
                                    lastDigit = uiState.vehicle.plateLastDigit,
                                    isRestricted = pypStatus?.isRestricted == true,
                                    privacyMode = uiState.privacyMode,
                                ),
                                isRestricted = pypStatus?.isRestricted == true,
                                onOpenSettings = { viewModel.onEvent(BogoRutaEvent.ToggleSettingsDialog(true)) },
                                onTapPicoYPlaca = { viewModel.onEvent(BogoRutaEvent.SelectTab(BogoTab.VEHICLE)) },
                            )
                        }
                    },
                    bottomBar = {
                        if (!hideChromeForDriving) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                            ) {
                                BogoTab.entries.forEach { tab ->
                                    val selected = tab == uiState.activeTab
                                    val tabText = strings.tabLabel(tab)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.onEvent(BogoRutaEvent.SelectTab(tab)) },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tabText,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = BogoColors.Navy,
                                            selectedTextColor = if (effectiveDark) BogoColors.Gold else MaterialTheme.colorScheme.primary,
                                            indicatorColor = BogoColors.GoldSoft,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (hideChromeForDriving) Modifier.statusBarsPadding() else Modifier),
            ) {
                when (uiState.activeTab) {
                    BogoTab.ROUTES -> RoutePlannerScreen(
                        catalog = uiState.catalog,
                        originId = uiState.originId,
                        destinationId = uiState.destinationId,
                        customOriginLabel = uiState.customOriginLabel,
                        customDestinationLabel = uiState.customDestinationLabel,
                        selectedProfile = uiState.selectedProfile,
                        selectedScenario = uiState.selectedScenario,
                        vehicle = uiState.vehicle,
                        useCustomWeights = uiState.useCustomWeights,
                        activeRoute = uiState.activeRoute,
                        comparisonRoute = uiState.comparisonRoute,
                        mapLayers = uiState.mapLayers,
                        mapMode = uiState.mapMode,
                        isNavigating = uiState.isNavigating,
                        activeNavigationStepIndex = uiState.activeNavigationStepIndex,
                        voiceGuidanceEnabled = uiState.voiceGuidanceEnabled,
                        userGpsLocation = uiState.userGpsLocation,
                        gpsStatusMessage = uiState.gpsStatusMessage,
                        savedPlaces = uiState.savedPlaces,
                        activeIncidents = uiState.activeIncidents,
                        onOriginChange = { viewModel.onEvent(BogoRutaEvent.SelectOrigin(it)) },
                        onDestinationChange = { viewModel.onEvent(BogoRutaEvent.SelectDestination(it)) },
                        onSelectGeocodedPlace = { isOrig, place ->
                            viewModel.onEvent(BogoRutaEvent.SelectGeocodedPlace(isOrig, place))
                        },
                        onSwapEndpoints = { viewModel.onEvent(BogoRutaEvent.SwapEndpoints) },
                        onProfileChange = { viewModel.onEvent(BogoRutaEvent.SelectProfile(it)) },
                        onScenarioChange = { viewModel.onEvent(BogoRutaEvent.SelectScenario(it)) },
                        onMapLayersChange = { viewModel.onEvent(BogoRutaEvent.UpdateMapLayers(it)) },
                        onMapModeChange = { viewModel.onEvent(BogoRutaEvent.SelectMapMode(it)) },
                        onOpenEngineLab = { viewModel.onEvent(BogoRutaEvent.SelectTab(BogoTab.ENGINE)) },
                        onStartNavigation = { viewModel.onEvent(BogoRutaEvent.StartNavigation) },
                        onNextNavigationStep = { viewModel.onEvent(BogoRutaEvent.NextNavigationStep) },
                        onPreviousNavigationStep = { viewModel.onEvent(BogoRutaEvent.PreviousNavigationStep) },
                        onStopNavigation = { viewModel.onEvent(BogoRutaEvent.StopNavigation) },
                        onToggleVoice = { viewModel.onEvent(BogoRutaEvent.ToggleVoiceGuidance(it)) },
                        onRequestGpsLocation = {
                            platformServices.requestCurrentLocation { pt, msg ->
                                viewModel.onEvent(BogoRutaEvent.ApplyGpsLocation(pt, msg))
                            }
                        },
                        onReportIncident = { nid, type -> viewModel.onEvent(BogoRutaEvent.ReportIncident(nid, type)) },
                        onDismissIncident = { viewModel.onEvent(BogoRutaEvent.DismissIncident(it)) },
                    )

                    BogoTab.FLEET -> FleetCoordinatorScreen(
                        catalog = uiState.catalog,
                        depotId = uiState.fleetDepotId,
                        stops = uiState.deliveryStops,
                        result = uiState.fleetResult,
                        selectedVehicleFilterId = uiState.selectedFleetVehicleId,
                        scenario = uiState.selectedScenario,
                        mapMode = uiState.mapMode,
                        mapLayers = uiState.mapLayers,
                        activeIncidents = uiState.activeIncidents,
                        onMapModeChange = { viewModel.onEvent(BogoRutaEvent.SelectMapMode(it)) },
                        onMapLayersChange = { viewModel.onEvent(BogoRutaEvent.UpdateMapLayers(it)) },
                        onSelectDepot = { viewModel.onEvent(BogoRutaEvent.SelectFleetDepot(it)) },
                        onSelectVehicleFilter = { viewModel.onEvent(BogoRutaEvent.SelectFleetVehicleFilter(it)) },
                        onAddVehicle = { name, digit, cap, vol, cop, type ->
                            viewModel.onEvent(BogoRutaEvent.AddFleetVehicle(name, digit, cap, vol, cop, type))
                        },
                        onRemoveVehicle = { viewModel.onEvent(BogoRutaEvent.RemoveFleetVehicle(it)) },
                        onAddStop = { nid, client, kg, vol, ws, we ->
                            viewModel.onEvent(BogoRutaEvent.AddDeliveryStop(nid, client, kg, vol, ws, we))
                        },
                        onRemoveStop = { viewModel.onEvent(BogoRutaEvent.RemoveDeliveryStop(it)) },
                        onShareManifest = {
                            uiState.fleetResult?.let { fleetRes ->
                                val text = ReportExportFormatter.formatFleetManifest(fleetRes, uiState.selectedScenario)
                                platformServices.shareText("Manifiesto Flota BogoRuta", text)
                            }
                        },
                    )

                    BogoTab.DATA -> OpenDataExplorerScreen(
                        catalog = uiState.catalog,
                    )

                    BogoTab.VEHICLE -> if (pypStatus != null) {
                        VehiclePicoYPlacaScreen(
                            vehicle = uiState.vehicle,
                            scenario = uiState.selectedScenario,
                            pypStatus = pypStatus,
                            privacyMode = uiState.privacyMode,
                            themeModeLabel = strings.themeLabel(uiState.themeMode),
                            languageLabel = if (uiState.language.code == "system") {
                                "${strings.languageSystemOption} (${resolvedLanguage.nativeLabel})"
                            } else {
                                uiState.language.nativeLabel
                            },
                            onVehicleChange = { viewModel.onEvent(BogoRutaEvent.UpdateVehicle(it)) },
                            onScenarioChange = { viewModel.onEvent(BogoRutaEvent.SelectScenario(it)) },
                            onPrivacyModeChange = { viewModel.onEvent(BogoRutaEvent.TogglePrivacyMode(it)) },
                            onOpenSettings = { viewModel.onEvent(BogoRutaEvent.ToggleSettingsDialog(true)) },
                        )
                    }

                    BogoTab.ENGINE -> BsreEngineLabScreen(
                        weights = uiState.customWeights,
                        useCustomWeights = uiState.useCustomWeights,
                        selectedProfile = uiState.selectedProfile,
                        benchmarks = uiState.benchmarks,
                        securityAudit = uiState.securityAudit,
                        privacyMode = uiState.privacyMode,
                        onToggleCustomWeights = { viewModel.onEvent(BogoRutaEvent.ToggleCustomWeights(it)) },
                        onWeightsChange = { viewModel.onEvent(BogoRutaEvent.UpdateWeights(it)) },
                        onResetWeights = { viewModel.onEvent(BogoRutaEvent.ResetWeights) },
                        onInspectCorridorOnMap = { orig, dest ->
                            viewModel.onEvent(BogoRutaEvent.InspectCorridorOnMap(orig, dest))
                        },
                        onShareBenchmark = {
                            val text = ReportExportFormatter.formatCorridorBenchmarkReport(
                                benchmarks = uiState.benchmarks,
                                scenario = uiState.selectedScenario,
                                vehicle = uiState.vehicle,
                            )
                            platformServices.shareText("Benchmark Corredores BogoRuta BSRE", text)
                        },
                    )
                }
            }
        }

                // Pantalla inicial obligatoria: Autores + Términos y Condiciones (Ley 1581) + Setup vehículo
                if (settingsHydrated && (!uiState.termsAccepted || !uiState.onboardingCompleted)) {
                    OnboardingOverlay(
                        strings = strings,
                        termsAlreadyAccepted = uiState.termsAccepted,
                        selectedThemeMode = uiState.themeMode,
                        selectedLanguage = uiState.language,
                        initialDigit = uiState.vehicle.plateLastDigit,
                        initialVehicleType = uiState.vehicle.vehicleType,
                        initialProfile = uiState.selectedProfile,
                        onSelectThemeMode = { viewModel.onEvent(BogoRutaEvent.SelectThemeMode(it)) },
                        onSelectLanguage = { viewModel.onEvent(BogoRutaEvent.SelectLanguage(it)) },
                        onAcceptTerms = { viewModel.onEvent(BogoRutaEvent.AcceptTerms) },
                        onFinish = { digit, vType, prof ->
                            viewModel.onEvent(BogoRutaEvent.CompleteOnboarding(digit, vType, prof))
                        },
                        onSkipVehicleSetup = { viewModel.onEvent(BogoRutaEvent.SkipOnboarding) },
                    )
                }

                // Panel de Configuración (Temas, 5 Idiomas + Sistema, Privacidad, Términos y Autores)
                if (uiState.showSettingsDialog) {
                    SettingsDialog(
                        strings = strings,
                        selectedThemeMode = uiState.themeMode,
                        selectedLanguage = uiState.language,
                        systemLanguageCode = systemLanguageCode,
                        privacyMode = uiState.privacyMode,
                        voiceGuidanceEnabled = uiState.voiceGuidanceEnabled,
                        termsAccepted = uiState.termsAccepted,
                        onSelectThemeMode = { viewModel.onEvent(BogoRutaEvent.SelectThemeMode(it)) },
                        onSelectLanguage = { viewModel.onEvent(BogoRutaEvent.SelectLanguage(it)) },
                        onTogglePrivacyMode = { viewModel.onEvent(BogoRutaEvent.TogglePrivacyMode(it)) },
                        onToggleVoiceGuidance = { viewModel.onEvent(BogoRutaEvent.ToggleVoiceGuidance(it)) },
                        onDismiss = { viewModel.onEvent(BogoRutaEvent.ToggleSettingsDialog(false)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BogoTopBar(
    strings: BogoStrings,
    plateBadgeText: String,
    isRestricted: Boolean,
    onOpenSettings: () -> Unit,
    onTapPicoYPlaca: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BogoColors.Navy)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(Res.drawable.logo_bogoruta_mark),
                    contentDescription = "Logo BogoRuta",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Bogo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Ruta",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF22D3EE),
                        )
                    }
                    Text(
                        text = strings.appSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isRestricted) BogoColors.AlertCrimson else BogoColors.SafeEmerald,
                    modifier = Modifier.clickable(onClick = onTapPicoYPlaca),
                ) {
                    Text(
                        text = plateBadgeText,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = BogoIcons.Settings,
                            contentDescription = strings.settingsLabel,
                            tint = BogoColors.GoldSoft,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = strings.settingsLabel,
                            color = BogoColors.GoldSoft,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
