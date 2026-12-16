package com.example.bogoruta.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.example.bogoruta.core.platform.PersistenceCodec
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.core.preferences.LegalMetadata
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleType
import com.example.bogoruta.presentation.components.MapRenderMode
import com.example.bogoruta.domain.usecase.CalculateSmartRouteUseCase
import com.example.bogoruta.domain.usecase.EvaluatePicoYPlacaUseCase
import com.example.bogoruta.domain.usecase.GetMobilityCatalogUseCase
import com.example.bogoruta.domain.usecase.OptimizeFleetUseCase
import com.example.bogoruta.domain.usecase.RunCorridorBenchmarkUseCase
import com.example.bogoruta.domain.usecase.RunSecurityAuditUseCase
import com.example.bogoruta.presentation.state.BogoRutaEvent
import com.example.bogoruta.presentation.state.BogoRutaUiState
import com.example.bogoruta.presentation.state.BogoTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel multiplataforma (MVVM + Unidirectional Data Flow) para BogoRuta.
 * Gestiona ruteo BSRE, Modo Conducción Activa, reportes ciudadanos y flotas CVRP.
 */
class BogoRutaViewModel(
    private val calculateSmartRoute: CalculateSmartRouteUseCase,
    private val evaluatePicoYPlaca: EvaluatePicoYPlacaUseCase,
    private val runCorridorBenchmark: RunCorridorBenchmarkUseCase,
    getMobilityCatalog: GetMobilityCatalogUseCase,
    runSecurityAudit: RunSecurityAuditUseCase,
    private val optimizeFleet: OptimizeFleetUseCase,
) : ViewModel() {

    private val catalogSnapshot = getMobilityCatalog()
    private val auditReport = runSecurityAudit()
    private var idSequence = 100

    private val _uiState = MutableStateFlow(
        recalculate(
            base = BogoRutaUiState(
                catalog = catalogSnapshot,
                securityAudit = auditReport,
            ),
            recomputeBenchmarks = true,
            recomputeFleet = true,
        )
    )
    val uiState: StateFlow<BogoRutaUiState> = _uiState.asStateFlow()

    fun onEvent(event: BogoRutaEvent) {
        when (event) {
            is BogoRutaEvent.SelectTab -> {
                _uiState.update { it.copy(activeTab = event.tab) }
            }

            BogoRutaEvent.ToggleTheme -> {
                _uiState.update { state ->
                    val nextDark = !state.darkTheme
                    state.copy(
                        darkTheme = nextDark,
                        themeMode = if (nextDark) AppThemeMode.DARK else AppThemeMode.LIGHT,
                    )
                }
            }

            is BogoRutaEvent.SelectThemeMode -> {
                _uiState.update {
                    it.copy(
                        themeMode = event.mode,
                        darkTheme = event.mode == AppThemeMode.DARK,
                    )
                }
            }

            is BogoRutaEvent.SelectLanguage -> {
                _uiState.update { it.copy(language = event.language) }
            }

            BogoRutaEvent.AcceptTerms -> {
                _uiState.update {
                    it.copy(
                        termsAccepted = true,
                        acceptedTermsVersion = LegalMetadata.CURRENT_TERMS_VERSION,
                    )
                }
            }

            is BogoRutaEvent.ToggleSettingsDialog -> {
                _uiState.update { it.copy(showSettingsDialog = event.open) }
            }

            is BogoRutaEvent.TogglePrivacyMode -> {
                _uiState.update { it.copy(privacyMode = event.enabled) }
            }

            is BogoRutaEvent.ToggleVoiceGuidance -> {
                _uiState.update { it.copy(voiceGuidanceEnabled = event.enabled) }
            }

            is BogoRutaEvent.ApplyPersistedSettings -> {
                val s = event.settings
                val vType = VehicleType.entries.firstOrNull { it.name == s.vehicleTypeName } ?: VehicleType.GASOLINE_CAR
                val mMode = MapRenderMode.entries.firstOrNull { it.name == s.mapModeName } ?: MapRenderMode.OSM_STREET
                val prof = RoutingProfile.entries.firstOrNull { it.name == s.profileName } ?: RoutingProfile.BALANCED
                val scen = TimeScenario.entries.firstOrNull { it.name == s.scenarioName } ?: TimeScenario.PEAK_MORNING
                val validIds = catalogSnapshot.nodesById.keys
                val restoredDepot = if (isKnownNode(s.fleetDepotId)) s.fleetDepotId else "corferias"
                val restoredFleet = PersistenceCodec.decodeFleetVehicles(s.encodedFleetVehicles)
                val restoredStops = PersistenceCodec.decodeDeliveryStops(s.encodedDeliveryStops, validIds)
                val restoredIncidents = PersistenceCodec.decodeIncidents(s.encodedIncidents, validIds)
                val restoredTheme = AppThemeMode.fromKey(s.themeModeName, fallbackDark = s.darkTheme)
                val restoredLang = AppLanguage.fromCode(s.languageCode)
                val restoredTermsAccepted = s.termsAccepted &&
                    (s.termsVersion.isBlank() || s.termsVersion == LegalMetadata.CURRENT_TERMS_VERSION)
                _uiState.update { state ->
                    recalculate(
                        state.copy(
                            darkTheme = restoredTheme == AppThemeMode.DARK || (restoredTheme == AppThemeMode.SYSTEM && s.darkTheme),
                            themeMode = restoredTheme,
                            language = restoredLang,
                            termsAccepted = restoredTermsAccepted,
                            acceptedTermsVersion = if (restoredTermsAccepted) s.termsVersion.ifBlank { LegalMetadata.CURRENT_TERMS_VERSION } else "",
                            privacyMode = s.privacyMode,
                            voiceGuidanceEnabled = s.voiceEnabled,
                            onboardingCompleted = s.onboardingCompleted,
                            mapMode = mMode,
                            selectedProfile = prof,
                            selectedScenario = scen,
                            customWeights = prof.weights,
                            fleetDepotId = restoredDepot,
                            fleetVehicles = restoredFleet ?: state.fleetVehicles,
                            deliveryStops = restoredStops ?: state.deliveryStops,
                            activeIncidents = restoredIncidents,
                            vehicle = state.vehicle.copy(
                                plateLastDigit = InputSanitizer.sanitizePlateDigit(s.plateLastDigit),
                                vehicleType = vType,
                                hasPicoYPlacaSolidario = s.hasPicoYPlacaSolidario,
                                avoidTolls = s.avoidTolls,
                            ),
                        ),
                        recomputeBenchmarks = true,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.CompleteOnboarding -> {
                _uiState.update { state ->
                    recalculate(
                        state.copy(
                            onboardingCompleted = true,
                            selectedProfile = event.profile,
                            useCustomWeights = false,
                            customWeights = event.profile.weights,
                            vehicle = state.vehicle.copy(
                                plateLastDigit = InputSanitizer.sanitizePlateDigit(event.plateDigit),
                                vehicleType = event.vehicleType,
                            ),
                        ),
                        recomputeBenchmarks = true,
                        recomputeFleet = true,
                    )
                }
            }

            BogoRutaEvent.SkipOnboarding -> {
                _uiState.update { it.copy(onboardingCompleted = true) }
            }

            is BogoRutaEvent.SelectGeocodedPlace -> {
                if (!InputSanitizer.isWithinBogotaGeofence(event.place.location)) return
                val nearest = catalogSnapshot.nodes.minByOrNull { it.location.distanceMetersTo(event.place.location) } ?: return
                val label = "${event.place.shortName} (vía ${nearest.shortName})"
                _uiState.update { state ->
                    val next = if (event.isOrigin) {
                        state.copy(originId = nearest.id, customOriginLabel = label, isNavigating = false, activeNavigationStepIndex = 0)
                    } else {
                        state.copy(destinationId = nearest.id, customDestinationLabel = label, isNavigating = false, activeNavigationStepIndex = 0)
                    }
                    recalculate(next, recomputeBenchmarks = false, recomputeFleet = false)
                }
            }

            is BogoRutaEvent.SelectFleetVehicleFilter -> {
                _uiState.update { state ->
                    val nextFilter = if (state.selectedFleetVehicleId == event.vehicleId) null else event.vehicleId
                    state.copy(selectedFleetVehicleId = nextFilter)
                }
            }

            is BogoRutaEvent.OnLiveGpsUpdate -> {
                val pt = event.point
                if (!InputSanitizer.isWithinBogotaGeofence(pt)) return
                _uiState.update { state ->
                    val route = state.activeRoute
                    if (!state.isNavigating || route == null || route.steps.isEmpty()) {
                        return@update state.copy(userGpsLocation = pt)
                    }
                    val stepIdx = state.activeNavigationStepIndex.coerceIn(0, route.steps.lastIndex)
                    val currentStep = route.steps[stepIdx]
                    val distToNextNode = pt.distanceMetersTo(currentStep.toNode.location)
                    if (distToNextNode <= 220.0 && stepIdx < route.steps.lastIndex) {
                        return@update state.copy(
                            userGpsLocation = pt,
                            activeNavigationStepIndex = stepIdx + 1,
                            gpsStatusMessage = "GPS · Avanzado automáticamente al paso ${stepIdx + 2}",
                        )
                    }
                    val minDistToRoute = route.nodes.minOfOrNull { it.location.distanceMetersTo(pt) } ?: 0.0
                    if (minDistToRoute > 650.0) {
                        val nearest = catalogSnapshot.nodes.minByOrNull { it.location.distanceMetersTo(pt) }
                        if (nearest != null && nearest.id != state.originId && nearest.id != state.destinationId) {
                            return@update recalculate(
                                state.copy(
                                    userGpsLocation = pt,
                                    originId = nearest.id,
                                    customOriginLabel = "GPS · ${nearest.shortName}",
                                    activeNavigationStepIndex = 0,
                                    gpsStatusMessage = "GPS · Ruta recalculada desde ${nearest.shortName}",
                                ),
                                recomputeBenchmarks = false,
                                recomputeFleet = false,
                            )
                        }
                    }
                    state.copy(userGpsLocation = pt)
                }
            }

            is BogoRutaEvent.ApplyGpsLocation -> {
                val pt = event.point
                if (pt != null && InputSanitizer.isWithinBogotaGeofence(pt)) {
                    val nearestNode = catalogSnapshot.nodes.minByOrNull { it.location.distanceMetersTo(pt) }
                    _uiState.update { state ->
                        val newOrigin = nearestNode?.id ?: state.originId
                        val msg = if (nearestNode != null) {
                            "GPS en Bogotá · Origen ajustado a ${nearestNode.shortName}"
                        } else {
                            event.message
                        }
                        recalculate(
                            state.copy(
                                userGpsLocation = pt,
                                gpsStatusMessage = msg,
                                originId = newOrigin,
                            ),
                            recomputeBenchmarks = false,
                            recomputeFleet = false,
                        )
                    }
                } else {
                    _uiState.update { it.copy(gpsStatusMessage = event.message) }
                }
            }

            is BogoRutaEvent.SelectOrigin -> {
                if (!isKnownNode(event.nodeId)) return
                _uiState.update {
                    recalculate(
                        it.copy(
                            originId = event.nodeId,
                            customOriginLabel = null,
                            isNavigating = false,
                            activeNavigationStepIndex = 0,
                        ),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            is BogoRutaEvent.SelectDestination -> {
                if (!isKnownNode(event.nodeId)) return
                _uiState.update {
                    recalculate(
                        it.copy(
                            destinationId = event.nodeId,
                            customDestinationLabel = null,
                            isNavigating = false,
                            activeNavigationStepIndex = 0,
                        ),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            BogoRutaEvent.SwapEndpoints -> {
                _uiState.update {
                    recalculate(
                        it.copy(
                            originId = it.destinationId,
                            destinationId = it.originId,
                            customOriginLabel = it.customDestinationLabel,
                            customDestinationLabel = it.customOriginLabel,
                            isNavigating = false,
                            activeNavigationStepIndex = 0,
                        ),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            is BogoRutaEvent.SelectProfile -> {
                _uiState.update {
                    recalculate(
                        it.copy(
                            selectedProfile = event.profile,
                            useCustomWeights = false,
                            customWeights = event.profile.weights,
                            activeNavigationStepIndex = 0,
                        ),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.SelectScenario -> {
                _uiState.update { state ->
                    val updatedLayers = if (event.scenario == TimeScenario.SUNDAY_CICLOVIA) {
                        state.mapLayers.copy(showCiclovia = true)
                    } else {
                        state.mapLayers
                    }
                    recalculate(
                        state.copy(selectedScenario = event.scenario, mapLayers = updatedLayers),
                        recomputeBenchmarks = true,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.UpdateVehicle -> {
                val safeVehicle = event.vehicle.copy(
                    plateLastDigit = InputSanitizer.sanitizePlateDigit(event.vehicle.plateLastDigit),
                )
                _uiState.update {
                    recalculate(it.copy(vehicle = safeVehicle), recomputeBenchmarks = true, recomputeFleet = false)
                }
            }

            is BogoRutaEvent.ToggleCustomWeights -> {
                _uiState.update {
                    recalculate(it.copy(useCustomWeights = event.enabled), recomputeBenchmarks = false, recomputeFleet = false)
                }
            }

            is BogoRutaEvent.UpdateWeights -> {
                val safeWeights = InputSanitizer.sanitizeWeights(event.weights)
                _uiState.update {
                    recalculate(
                        it.copy(useCustomWeights = true, customWeights = safeWeights),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            BogoRutaEvent.ResetWeights -> {
                _uiState.update {
                    recalculate(
                        it.copy(useCustomWeights = false, customWeights = it.selectedProfile.weights),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            is BogoRutaEvent.UpdateMapLayers -> {
                _uiState.update { it.copy(mapLayers = event.layers) }
            }

            is BogoRutaEvent.SelectMapMode -> {
                _uiState.update { it.copy(mapMode = event.mode) }
            }

            is BogoRutaEvent.InspectCorridorOnMap -> {
                if (!isKnownNode(event.originId) || !isKnownNode(event.destinationId)) return
                _uiState.update {
                    recalculate(
                        it.copy(
                            originId = event.originId,
                            destinationId = event.destinationId,
                            activeTab = BogoTab.ROUTES,
                            isNavigating = false,
                            activeNavigationStepIndex = 0,
                        ),
                        recomputeBenchmarks = false,
                        recomputeFleet = false,
                    )
                }
            }

            BogoRutaEvent.StartNavigation -> {
                _uiState.update { state ->
                    if (state.activeRoute?.steps.orEmpty().isEmpty()) state
                    else state.copy(isNavigating = true, activeNavigationStepIndex = 0)
                }
            }

            BogoRutaEvent.NextNavigationStep -> {
                _uiState.update { state ->
                    val maxIdx = (state.activeRoute?.steps?.lastIndex ?: 0).coerceAtLeast(0)
                    val next = (state.activeNavigationStepIndex + 1).coerceAtMost(maxIdx)
                    state.copy(activeNavigationStepIndex = next)
                }
            }

            BogoRutaEvent.PreviousNavigationStep -> {
                _uiState.update { state ->
                    val prev = (state.activeNavigationStepIndex - 1).coerceAtLeast(0)
                    state.copy(activeNavigationStepIndex = prev)
                }
            }

            BogoRutaEvent.StopNavigation -> {
                _uiState.update { it.copy(isNavigating = false, activeNavigationStepIndex = 0) }
            }

            is BogoRutaEvent.ReportIncident -> {
                if (!isKnownNode(event.nodeId)) return
                val node = catalogSnapshot.nodesById[event.nodeId] ?: return
                val cleanNote = InputSanitizer.sanitizeSearchQuery(event.note)
                val newIncident = CitizenIncident(
                    id = "INC-${++idSequence}",
                    nodeId = event.nodeId,
                    nodeName = node.shortName,
                    type = event.type,
                    note = cleanNote,
                )
                _uiState.update { state ->
                    val updated = state.activeIncidents + newIncident
                    recalculate(
                        state.copy(activeIncidents = updated),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.DismissIncident -> {
                _uiState.update { state ->
                    val updated = state.activeIncidents.filterNot { it.id == event.incidentId }
                    recalculate(
                        state.copy(activeIncidents = updated),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.SelectFleetDepot -> {
                if (!isKnownNode(event.nodeId)) return
                _uiState.update {
                    recalculate(it.copy(fleetDepotId = event.nodeId), recomputeBenchmarks = false, recomputeFleet = true)
                }
            }

            is BogoRutaEvent.AddFleetVehicle -> {
                val safeName = InputSanitizer.sanitizeSearchQuery(event.name).ifBlank { "Vehículo ${++idSequence}" }
                val safeDigit = InputSanitizer.sanitizePlateDigit(event.plateDigit)
                val safeCap = event.capacityKg.coerceIn(100, 25_000)
                val safeVol = if (event.capacityVolumeM3.isFinite()) event.capacityVolumeM3.coerceIn(1.0, 90.0) else 10.0
                val safeHourly = event.hourlyCostCop.coerceIn(15_000, 250_000)
                val palette = listOf(0xFF0E9F6E, 0xFF0284C7, 0xFF7C3AED, 0xFFD97706, 0xFFDC2626, 0xFF0D9488)
                val nextColor = palette[_uiState.value.fleetVehicles.size % palette.size]
                val newVeh = FleetVehicle(
                    id = "VEH-${++idSequence}",
                    name = safeName,
                    plateLastDigit = safeDigit,
                    capacityKg = safeCap,
                    capacityVolumeM3 = safeVol,
                    vehicleType = event.type,
                    hourlyOperatingCostCop = safeHourly,
                    routeColorArgb = nextColor,
                )
                _uiState.update { state ->
                    recalculate(
                        state.copy(fleetVehicles = state.fleetVehicles + newVeh),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.RemoveFleetVehicle -> {
                _uiState.update { state ->
                    val updated = state.fleetVehicles.filterNot { it.id == event.vehicleId }
                    recalculate(
                        state.copy(fleetVehicles = updated),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.AddDeliveryStop -> {
                if (!isKnownNode(event.nodeId)) return
                val safeClient = InputSanitizer.sanitizeSearchQuery(event.clientName)
                    .ifBlank { catalogSnapshot.nodesById[event.nodeId]?.shortName ?: "Entrega" }
                val safeDemand = event.demandKg.coerceIn(10, 15_000)
                val safeVol = if (event.demandVolumeM3.isFinite()) event.demandVolumeM3.coerceIn(0.1, 45.0) else 1.5
                val winStart = event.windowStartHour.coerceIn(6, 20)
                val winEnd = event.windowEndHour.coerceIn(winStart + 1, 22)
                val newStop = DeliveryStop(
                    id = "ENT-${++idSequence}",
                    nodeId = event.nodeId,
                    clientName = safeClient,
                    demandKg = safeDemand,
                    demandVolumeM3 = safeVol,
                    windowStartHour = winStart,
                    windowEndHour = winEnd,
                )
                _uiState.update { state ->
                    recalculate(
                        state.copy(deliveryStops = state.deliveryStops + newStop),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }

            is BogoRutaEvent.RemoveDeliveryStop -> {
                _uiState.update { state ->
                    val updated = state.deliveryStops.filterNot { it.id == event.stopId }
                    recalculate(
                        state.copy(deliveryStops = updated),
                        recomputeBenchmarks = false,
                        recomputeFleet = true,
                    )
                }
            }
        }
    }

    private fun isKnownNode(nodeId: String): Boolean {
        return InputSanitizer.isValidNodeId(nodeId) && nodeId in catalogSnapshot.nodesById
    }

    private fun recalculate(
        base: BogoRutaUiState,
        recomputeBenchmarks: Boolean,
        recomputeFleet: Boolean,
    ): BogoRutaUiState {
        val routeEval = calculateSmartRoute(
            originId = base.originId,
            destinationId = base.destinationId,
            profile = base.selectedProfile,
            vehicle = base.vehicle,
            scenario = base.selectedScenario,
            customWeights = if (base.useCustomWeights) base.customWeights else null,
            activeIncidents = base.activeIncidents,
        )
        val pyp = evaluatePicoYPlaca(
            vehicle = base.vehicle,
            scenario = base.selectedScenario,
        )
        val updatedBenchmarks = if (recomputeBenchmarks || base.benchmarks.isEmpty()) {
            runCorridorBenchmark(base.vehicle, base.selectedScenario)
        } else {
            base.benchmarks
        }
        val updatedFleet = if (recomputeFleet || base.fleetResult == null) {
            optimizeFleet(
                depotNodeId = base.fleetDepotId,
                vehicles = base.fleetVehicles,
                stops = base.deliveryStops,
                profile = base.selectedProfile,
                scenario = base.selectedScenario,
                activeIncidents = base.activeIncidents,
            )
        } else {
            base.fleetResult
        }
        return base.copy(
            activeRoute = routeEval.activeRoute,
            comparisonRoute = routeEval.comparisonFastestRoute,
            picoYPlacaStatus = pyp,
            benchmarks = updatedBenchmarks,
            fleetResult = updatedFleet,
        )
    }
}
