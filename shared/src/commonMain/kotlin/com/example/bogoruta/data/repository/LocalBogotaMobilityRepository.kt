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
import com.example.bogoruta.domain.repository.BogotaMobilityRepository

/**
 * Implementación local/offline del repositorio respaldada por las capas oficiales
 * depuradas de Bogotá D.C. (generadas por scripts/etl/etl_bogota_data.py).
 */
class LocalBogotaMobilityRepository : BogotaMobilityRepository {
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
