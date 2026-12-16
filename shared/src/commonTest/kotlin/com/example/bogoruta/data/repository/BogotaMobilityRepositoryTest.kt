package com.example.bogoruta.data.repository

import com.example.bogoruta.domain.repository.BogotaMobilityRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BogotaMobilityRepositoryTest {

    private val repo: BogotaMobilityRepository = LocalBogotaMobilityRepository()

    @Test
    fun exposesAllVerifiedBogotaOpenDatasets() {
        assertEquals(128, repo.speedCameras.size)
        assertEquals(152, repo.transitStations.size)
        assertEquals(20, repo.trafficSensors.size)
        assertEquals(16, repo.cicloviaCorridors.size)
        assertEquals(8, repo.roadWorksPmt.size)
        assertEquals(30, repo.crashHotspots.size)
        assertEquals(199_143, repo.totalIpatRecords)
        assertEquals(19, repo.totalVerifiedDatasets)
        assertEquals(45, repo.totalRoutingVariables)
        assertEquals(44, repo.nodes.size)
        assertEquals(158, repo.segments.size)
        assertTrue(repo.nodesById.containsKey("u_catolica"))
        assertTrue(repo.nodesById.containsKey("aeropuerto"))
    }
}
