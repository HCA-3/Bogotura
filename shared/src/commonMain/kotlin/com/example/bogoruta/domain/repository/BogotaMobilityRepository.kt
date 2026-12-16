package com.example.bogoruta.domain.repository

import com.example.bogoruta.domain.model.CicloviaCorridor
import com.example.bogoruta.domain.model.CrashHotspot
import com.example.bogoruta.domain.model.LocalityCrashStat
import com.example.bogoruta.domain.model.RoadNode
import com.example.bogoruta.domain.model.RoadSegment
import com.example.bogoruta.domain.model.RoadWorkPmt
import com.example.bogoruta.domain.model.SpeedCamera
import com.example.bogoruta.domain.model.TrafficSensor
import com.example.bogoruta.domain.model.TransitStation

/**
 * Contrato de dominio (Dependency Inversion Principle) para los datos abiertos
 * y la topología vial de Bogotá D.C.
 */
interface BogotaMobilityRepository {
    val totalIpatRecords: Int
    val totalIpatInjured: Int
    val totalIpatFatal: Int
    val totalVerifiedDatasets: Int
    val totalRoutingVariables: Int

    val nodes: List<RoadNode>
    val nodesById: Map<String, RoadNode>
    val segments: List<RoadSegment>
    val speedCameras: List<SpeedCamera>
    val transitStations: List<TransitStation>
    val trafficSensors: List<TrafficSensor>
    val crashHotspots: List<CrashHotspot>
    val localityCrashStats: List<LocalityCrashStat>
    val cicloviaCorridors: List<CicloviaCorridor>
    val roadWorksPmt: List<RoadWorkPmt>
}
