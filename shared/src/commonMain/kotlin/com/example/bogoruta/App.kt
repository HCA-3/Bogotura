package com.example.bogoruta

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.engine.PicoYPlacaEvaluator
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.presentation.features.enginelab.BsreEngineLabScreen
import com.example.bogoruta.presentation.features.opendata.OpenDataExplorerScreen
import com.example.bogoruta.presentation.features.routes.RoutePlannerScreen
import com.example.bogoruta.presentation.features.vehicle.VehiclePicoYPlacaScreen
import com.example.bogoruta.presentation.state.BogoRutaUiState
import com.example.bogoruta.presentation.state.BogoTab
import com.example.bogoruta.presentation.theme.BogoColors
import com.example.bogoruta.presentation.theme.BogoRutaTheme

@Composable
@Preview
fun App() {
    val engine = remember { BsreRoutingEngine() }
    var uiState by remember { mutableStateOf(BogoRutaUiState()) }

    val activeRoute = remember(
        uiState.originId,
        uiState.destinationId,
        uiState.selectedProfile,
        uiState.selectedScenario,
        uiState.vehicle,
        uiState.useCustomWeights,
        uiState.customWeights,
    ) {
        engine.calculateRoute(
            originId = uiState.originId,
            destinationId = uiState.destinationId,
            profile = uiState.selectedProfile,
            vehicle = uiState.vehicle,
            scenario = uiState.selectedScenario,
            customWeights = if (uiState.useCustomWeights) uiState.customWeights else null,
        )
    }

    val comparisonRoute = remember(
        uiState.originId,
        uiState.destinationId,
        uiState.selectedScenario,
        uiState.vehicle,
    ) {
        engine.calculateRoute(
            originId = uiState.originId,
            destinationId = uiState.destinationId,
            profile = RoutingProfile.FASTEST_CONVENTIONAL,
            vehicle = uiState.vehicle,
            scenario = uiState.selectedScenario,
        )
    }

    val benchmarks = remember(uiState.vehicle, uiState.selectedScenario) {
        engine.evaluateThesisCorridors(uiState.vehicle, uiState.selectedScenario)
    }

    val pypStatus = remember(uiState.vehicle, uiState.selectedScenario) {
        PicoYPlacaEvaluator.evaluate(uiState.vehicle, uiState.selectedScenario)
    }

    BogoRutaTheme(darkTheme = uiState.darkTheme) {
        Scaffold(
            topBar = {
                BogoTopBar(
                    plateDigit = uiState.vehicle.plateLastDigit,
                    isRestricted = pypStatus.isRestricted,
                    darkTheme = uiState.darkTheme,
                    onToggleTheme = { uiState = uiState.copy(darkTheme = !uiState.darkTheme) },
                    onTapPicoYPlaca = { uiState = uiState.copy(activeTab = BogoTab.VEHICLE) },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    BogoTab.entries.forEach { tab ->
                        val selected = tab == uiState.activeTab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { uiState = uiState.copy(activeTab = tab) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BogoColors.Navy,
                                selectedTextColor = if (uiState.darkTheme) BogoColors.Gold else BogoColors.Navy,
                                indicatorColor = BogoColors.GoldSoft,
                                unselectedIconColor = BogoColors.TextMuted,
                                unselectedTextColor = BogoColors.TextMuted,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (uiState.activeTab) {
                    BogoTab.ROUTES -> RoutePlannerScreen(
                        originId = uiState.originId,
                        destinationId = uiState.destinationId,
                        selectedProfile = uiState.selectedProfile,
                        selectedScenario = uiState.selectedScenario,
                        vehicle = uiState.vehicle,
                        useCustomWeights = uiState.useCustomWeights,
                        activeRoute = activeRoute,
                        comparisonRoute = comparisonRoute,
                        mapLayers = uiState.mapLayers,
                        onOriginChange = { uiState = uiState.copy(originId = it) },
                        onDestinationChange = { uiState = uiState.copy(destinationId = it) },
                        onSwapEndpoints = {
                            uiState = uiState.copy(
                                originId = uiState.destinationId,
                                destinationId = uiState.originId,
                            )
                        },
                        onProfileChange = { profile ->
                            uiState = uiState.copy(
                                selectedProfile = profile,
                                useCustomWeights = false,
                                customWeights = profile.weights,
                            )
                        },
                        onScenarioChange = { sc ->
                            uiState = uiState.copy(
                                selectedScenario = sc,
                                mapLayers = if (sc == TimeScenario.SUNDAY_CICLOVIA) {
                                    uiState.mapLayers.copy(showCiclovia = true)
                                } else {
                                    uiState.mapLayers
                                },
                            )
                        },
                        onMapLayersChange = { uiState = uiState.copy(mapLayers = it) },
                        onOpenEngineLab = { uiState = uiState.copy(activeTab = BogoTab.ENGINE) },
                    )

                    BogoTab.DATA -> OpenDataExplorerScreen()

                    BogoTab.VEHICLE -> VehiclePicoYPlacaScreen(
                        vehicle = uiState.vehicle,
                        scenario = uiState.selectedScenario,
                        onVehicleChange = { uiState = uiState.copy(vehicle = it) },
                        onScenarioChange = { sc ->
                            uiState = uiState.copy(
                                selectedScenario = sc,
                                mapLayers = if (sc == TimeScenario.SUNDAY_CICLOVIA) {
                                    uiState.mapLayers.copy(showCiclovia = true)
                                } else {
                                    uiState.mapLayers
                                },
                            )
                        },
                    )

                    BogoTab.ENGINE -> BsreEngineLabScreen(
                        weights = uiState.customWeights,
                        useCustomWeights = uiState.useCustomWeights,
                        selectedProfile = uiState.selectedProfile,
                        benchmarks = benchmarks,
                        onToggleCustomWeights = { uiState = uiState.copy(useCustomWeights = it) },
                        onWeightsChange = { uiState = uiState.copy(customWeights = it) },
                        onResetWeights = {
                            uiState = uiState.copy(
                                useCustomWeights = false,
                                customWeights = uiState.selectedProfile.weights,
                            )
                        },
                        onInspectCorridorOnMap = { orig, dest ->
                            uiState = uiState.copy(
                                originId = orig,
                                destinationId = dest,
                                activeTab = BogoTab.ROUTES,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BogoTopBar(
    plateDigit: Int,
    isRestricted: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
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
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Bogo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Ruta",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BogoColors.Gold,
                    )
                }
                Text(
                    text = "Ruteo Inteligente Multicriterio · Bogotá D.C.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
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
                        text = if (isRestricted) "PyP · Placa $plateDigit" else "Libre · $plateDigit",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.clickable(onClick = onToggleTheme),
                ) {
                    Text(
                        text = if (darkTheme) "Claro" else "Oscuro",
                        color = BogoColors.GoldSoft,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}
