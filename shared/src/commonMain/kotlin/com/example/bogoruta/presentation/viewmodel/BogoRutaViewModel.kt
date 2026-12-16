package com.example.bogoruta.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.usecase.CalculateSmartRouteUseCase
import com.example.bogoruta.domain.usecase.EvaluatePicoYPlacaUseCase
import com.example.bogoruta.domain.usecase.GetMobilityCatalogUseCase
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
 * Aplica validación defensiva sobre todos los eventos entrantes y ejecuta la auditoría de seguridad.
 */
class BogoRutaViewModel(
    private val calculateSmartRoute: CalculateSmartRouteUseCase,
    private val evaluatePicoYPlaca: EvaluatePicoYPlacaUseCase,
    private val runCorridorBenchmark: RunCorridorBenchmarkUseCase,
    getMobilityCatalog: GetMobilityCatalogUseCase,
    runSecurityAudit: RunSecurityAuditUseCase,
) : ViewModel() {

    private val catalogSnapshot = getMobilityCatalog()
    private val auditReport = runSecurityAudit()

    private val _uiState = MutableStateFlow(
        recalculate(
            base = BogoRutaUiState(
                catalog = catalogSnapshot,
                securityAudit = auditReport,
            ),
            recomputeBenchmarks = true,
        )
    )
    val uiState: StateFlow<BogoRutaUiState> = _uiState.asStateFlow()

    fun onEvent(event: BogoRutaEvent) {
        when (event) {
            is BogoRutaEvent.SelectTab -> {
                _uiState.update { it.copy(activeTab = event.tab) }
            }

            BogoRutaEvent.ToggleTheme -> {
                _uiState.update { it.copy(darkTheme = !it.darkTheme) }
            }

            is BogoRutaEvent.TogglePrivacyMode -> {
                _uiState.update { it.copy(privacyMode = event.enabled) }
            }

            is BogoRutaEvent.SelectOrigin -> {
                if (!isKnownNode(event.nodeId)) return
                _uiState.update { recalculate(it.copy(originId = event.nodeId), recomputeBenchmarks = false) }
            }

            is BogoRutaEvent.SelectDestination -> {
                if (!isKnownNode(event.nodeId)) return
                _uiState.update { recalculate(it.copy(destinationId = event.nodeId), recomputeBenchmarks = false) }
            }

            BogoRutaEvent.SwapEndpoints -> {
                _uiState.update {
                    recalculate(
                        it.copy(originId = it.destinationId, destinationId = it.originId),
                        recomputeBenchmarks = false,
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
                        ),
                        recomputeBenchmarks = false,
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
                    )
                }
            }

            is BogoRutaEvent.UpdateVehicle -> {
                val safeVehicle = event.vehicle.copy(
                    plateLastDigit = InputSanitizer.sanitizePlateDigit(event.vehicle.plateLastDigit),
                )
                _uiState.update {
                    recalculate(it.copy(vehicle = safeVehicle), recomputeBenchmarks = true)
                }
            }

            is BogoRutaEvent.ToggleCustomWeights -> {
                _uiState.update {
                    recalculate(it.copy(useCustomWeights = event.enabled), recomputeBenchmarks = false)
                }
            }

            is BogoRutaEvent.UpdateWeights -> {
                val safeWeights = InputSanitizer.sanitizeWeights(event.weights)
                _uiState.update {
                    recalculate(
                        it.copy(useCustomWeights = true, customWeights = safeWeights),
                        recomputeBenchmarks = false,
                    )
                }
            }

            BogoRutaEvent.ResetWeights -> {
                _uiState.update {
                    recalculate(
                        it.copy(useCustomWeights = false, customWeights = it.selectedProfile.weights),
                        recomputeBenchmarks = false,
                    )
                }
            }

            is BogoRutaEvent.UpdateMapLayers -> {
                _uiState.update { it.copy(mapLayers = event.layers) }
            }

            is BogoRutaEvent.InspectCorridorOnMap -> {
                if (!isKnownNode(event.originId) || !isKnownNode(event.destinationId)) return
                _uiState.update {
                    recalculate(
                        it.copy(
                            originId = event.originId,
                            destinationId = event.destinationId,
                            activeTab = BogoTab.ROUTES,
                        ),
                        recomputeBenchmarks = false,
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
    ): BogoRutaUiState {
        val routeEval = calculateSmartRoute(
            originId = base.originId,
            destinationId = base.destinationId,
            profile = base.selectedProfile,
            vehicle = base.vehicle,
            scenario = base.selectedScenario,
            customWeights = if (base.useCustomWeights) base.customWeights else null,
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
        return base.copy(
            activeRoute = routeEval.activeRoute,
            comparisonRoute = routeEval.comparisonFastestRoute,
            picoYPlacaStatus = pyp,
            benchmarks = updatedBenchmarks,
        )
    }
}
