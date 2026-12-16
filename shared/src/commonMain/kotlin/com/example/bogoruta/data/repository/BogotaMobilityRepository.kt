package com.example.bogoruta.data.repository

import com.example.bogoruta.data.datasource.BogotaOpenDataCatalog
import com.example.bogoruta.data.datasource.BogotaRoadNetworkData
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
 * Repositorio central de movilidad y datos abiertos de Bogotá D.C.
 * Desacopla el motor BSRE y las pantallas de la fuente de almacenamiento subyacente.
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

object DefaultBogotaMobilityRepository : BogotaMobilityRepository {
    override val totalIpatRecords: Int get() = BogotaOpenDataCatalog.TOTAL_IPAT_RECORDS
    override val totalIpatInjured: Int get() = BogotaOpenDataCatalog.TOTAL_IPAT_INJURED
    override val totalIpatFatal: Int get() = BogotaOpenDataCatalog.TOTAL_IPAT_FATAL
    override val totalVerifiedDatasets: Int get() = BogotaOpenDataCatalog.TOTAL_VERIFIED_DATASETS
    override val totalRoutingVariables: Int get() = BogotaOpenDataCatalog.TOTAL_ROUTING_VARIABLES

    override val nodes: List<RoadNode> get() = BogotaRoadNetworkData.nodes
    override val nodesById: Map<String, RoadNode> get() = BogotaRoadNetworkData.nodesById
    override val segments: List<RoadSegment> get() = BogotaRoadNetworkData.segments
    override val speedCameras: List<SpeedCamera> get() = BogotaOpenDataCatalog.speedCameras
    override val transitStations: List<TransitStation> get() = BogotaOpenDataCatalog.transitStations
    override val trafficSensors: List<TrafficSensor> get() = BogotaOpenDataCatalog.trafficSensors
    override val crashHotspots: List<CrashHotspot> get() = BogotaOpenDataCatalog.crashHotspots
    override val localityCrashStats: List<LocalityCrashStat> get() = BogotaOpenDataCatalog.localityCrashStats
    override val cicloviaCorridors: List<CicloviaCorridor> get() = BogotaOpenDataCatalog.cicloviaCorridors
    override val roadWorksPmt: List<RoadWorkPmt> get() = BogotaOpenDataCatalog.roadWorksPmt
}
