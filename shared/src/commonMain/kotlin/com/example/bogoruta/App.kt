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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.engine.PicoYPlacaEvaluator
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.RoutingProfile
import com.example.bogoruta.domain.model.TimeScenario
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.presentation.components.BogoIcons
import com.example.bogoruta.presentation.components.MapLayerVisibility
import com.example.bogoruta.ui.screens.BsreEngineLabScreen
import com.example.bogoruta.ui.screens.OpenDataExplorerScreen
import com.example.bogoruta.ui.screens.RoutePlannerScreen
import com.example.bogoruta.ui.screens.VehiclePicoYPlacaScreen
import com.example.bogoruta.presentation.theme.BogoColors
import com.example.bogoruta.presentation.theme.BogoRutaTheme

private enum class BogoTab(
    val label: String,
    val icon: ImageVector,
) {
    ROUTES("Rutas", BogoIcons.Route),
    DATA("Datos", BogoIcons.Database),
    VEHICLE("Vehículo", BogoIcons.Car),
    ENGINE("Motor", BogoIcons.Engine),
}

@Composable
@Preview
fun App() {
    var darkTheme by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(BogoTab.ROUTES) }

    // Estado central de BogoRuta
    val engine = remember { BsreRoutingEngine() }
    var originId by remember { mutableStateOf("u_catolica") }
    var destinationId by remember { mutableStateOf("aeropuerto") }
    var selectedProfile by remember { mutableStateOf(RoutingProfile.BALANCED) }
    var selectedScenario by remember { mutableStateOf(TimeScenario.PEAK_MORNING) }
    var vehicle by remember { mutableStateOf(VehicleProfile(plateLastDigit = 4)) }
    var useCustomWeights by remember { mutableStateOf(false) }
    var customWeights by remember { mutableStateOf(RoutingProfile.BALANCED.weights) }
    var mapLayers by remember { mutableStateOf(MapLayerVisibility()) }

    val effectiveWeights: BsreWeights? = if (useCustomWeights) customWeights else null

    val activeRoute = remember(originId, destinationId, selectedProfile, selectedScenario, vehicle, useCustomWeights, customWeights) {
        engine.calculateRoute(
            originId = originId,
            destinationId = destinationId,
            profile = selectedProfile,
            vehicle = vehicle,
            scenario = selectedScenario,
            customWeights = effectiveWeights,
        )
    }

    val comparisonRoute = remember(originId, destinationId, selectedScenario, vehicle) {
        engine.calculateRoute(
            originId = originId,
            destinationId = destinationId,
            profile = RoutingProfile.FASTEST_CONVENTIONAL,
            vehicle = vehicle,
            scenario = selectedScenario,
        )
    }

    val benchmarks = remember(vehicle, selectedScenario) {
        engine.evaluateThesisCorridors(vehicle, selectedScenario)
    }

    val pypStatus = remember(vehicle, selectedScenario) {
        PicoYPlacaEvaluator.evaluate(vehicle, selectedScenario)
    }

    BogoRutaTheme(darkTheme = darkTheme) {
        Scaffold(
            topBar = {
                BogoTopBar(
                    plateDigit = vehicle.plateLastDigit,
                    isRestricted = pypStatus.isRestricted,
                    darkTheme = darkTheme,
                    onToggleTheme = { darkTheme = !darkTheme },
                    onTapPicoYPlaca = { activeTab = BogoTab.VEHICLE },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    BogoTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { activeTab = tab },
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
                                selectedTextColor = if (darkTheme) BogoColors.Gold else BogoColors.Navy,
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
                when (activeTab) {
                    BogoTab.ROUTES -> RoutePlannerScreen(
                        originId = originId,
                        destinationId = destinationId,
                        selectedProfile = selectedProfile,
                        selectedScenario = selectedScenario,
                        vehicle = vehicle,
                        useCustomWeights = useCustomWeights,
                        activeRoute = activeRoute,
                        comparisonRoute = comparisonRoute,
                        mapLayers = mapLayers,
                        onOriginChange = { originId = it },
                        onDestinationChange = { destinationId = it },
                        onSwapEndpoints = {
                            val tmp = originId
                            originId = destinationId
                            destinationId = tmp
                        },
                        onProfileChange = { profile ->
                            selectedProfile = profile
                            useCustomWeights = false
                            customWeights = profile.weights
                        },
                        onScenarioChange = { sc ->
                            selectedScenario = sc
                            if (sc == TimeScenario.SUNDAY_CICLOVIA) {
                                mapLayers = mapLayers.copy(showCiclovia = true)
                            }
                        },
                        onMapLayersChange = { mapLayers = it },
                        onOpenEngineLab = { activeTab = BogoTab.ENGINE },
                    )

                    BogoTab.DATA -> OpenDataExplorerScreen()

                    BogoTab.VEHICLE -> VehiclePicoYPlacaScreen(
                        vehicle = vehicle,
                        scenario = selectedScenario,
                        onVehicleChange = { vehicle = it },
                        onScenarioChange = { sc ->
                            selectedScenario = sc
                            if (sc == TimeScenario.SUNDAY_CICLOVIA) {
                                mapLayers = mapLayers.copy(showCiclovia = true)
                            }
                        },
                    )

                    BogoTab.ENGINE -> BsreEngineLabScreen(
                        weights = customWeights,
                        useCustomWeights = useCustomWeights,
                        selectedProfile = selectedProfile,
                        benchmarks = benchmarks,
                        onToggleCustomWeights = { useCustomWeights = it },
                        onWeightsChange = { customWeights = it },
                        onResetWeights = {
                            useCustomWeights = false
                            customWeights = selectedProfile.weights
                        },
                        onInspectCorridorOnMap = { orig, dest ->
                            originId = orig
                            destinationId = dest
                            activeTab = BogoTab.ROUTES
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
