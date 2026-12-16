package com.example.bogoruta.domain.usecase

import com.example.bogoruta.domain.model.CicloviaCorridor
import com.example.bogoruta.domain.model.CrashHotspot
import com.example.bogoruta.domain.model.LocalityCrashStat
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RoadSegment
import com.example.bogoruta.domain.model.RoadWorkPmt
import com.example.bogoruta.domain.model.SpeedCamera
import com.example.bogoruta.domain.model.TrafficSensor
import com.example.bogoruta.domain.model.TransitStation
import com.example.bogoruta.domain.repository.BogotaMobilityRepository

/**
 * Instantánea inmutable de dominio con la red vial y todas las capas de datos abiertos
 * de Bogotá D.C., evitando que la capa de presentación dependa de `data/datasource`.
 */
data class BogotaCatalogSnapshot(
    val totalIpatRecords: Int,
    val totalIpatInjured: Int,
    val totalIpatFatal: Int,
    val totalVerifiedDatasets: Int,
    val totalRoutingVariables: Int,
    val nodes: List<RoadNode>,
    val nodesById: Map<String, RoadNode>,
    val segments: List<RoadSegment>,
    val speedCameras: List<SpeedCamera>,
    val transitStations: List<TransitStation>,
    val trafficSensors: List<TrafficSensor>,
    val crashHotspots: List<CrashHotspot>,
    val localityCrashStats: List<LocalityCrashStat>,
    val cicloviaCorridors: List<CicloviaCorridor>,
    val roadWorksPmt: List<RoadWorkPmt>,
) {
    companion object {
        val EMPTY = BogotaCatalogSnapshot(
            totalIpatRecords = 0,
            totalIpatInjured = 0,
            totalIpatFatal = 0,
            totalVerifiedDatasets = 0,
            totalRoutingVariables = 0,
            nodes = emptyList(),
            nodesById = emptyMap(),
            segments = emptyList(),
            speedCameras = emptyList(),
            transitStations = emptyList(),
            trafficSensors = emptyList(),
            crashHotspots = emptyList(),
            localityCrashStats = emptyList(),
            cicloviaCorridors = emptyList(),
            roadWorksPmt = emptyList(),
        )
    }
}

/**
 * Caso de uso: obtener la instantánea completa del catálogo de movilidad y datos abiertos.
 */
class GetMobilityCatalogUseCase(
    private val repository: BogotaMobilityRepository,
) {
    operator fun invoke(): BogotaCatalogSnapshot = BogotaCatalogSnapshot(
        totalIpatRecords = repository.totalIpatRecords,
        totalIpatInjured = repository.totalIpatInjured,
        totalIpatFatal = repository.totalIpatFatal,
        totalVerifiedDatasets = repository.totalVerifiedDatasets,
        totalRoutingVariables = repository.totalRoutingVariables,
        nodes = repository.nodes,
        nodesById = repository.nodesById,
        segments = repository.segments,
        speedCameras = repository.speedCameras,
        transitStations = repository.transitStations,
        trafficSensors = repository.trafficSensors,
        crashHotspots = repository.crashHotspots,
        localityCrashStats = repository.localityCrashStats,
        cicloviaCorridors = repository.cicloviaCorridors,
        roadWorksPmt = repository.roadWorksPmt,
    )
}
