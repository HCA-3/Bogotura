package com.example.bogoruta.di

import com.example.bogoruta.data.repository.LocalBogotaMobilityRepository
import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.repository.BogotaMobilityRepository

/**
 * Contenedor liviano de Inyección de Dependencias (manual DI multiplataforma).
 * Ensambla la capa de datos, el motor de dominio BSRE y los casos de uso.
 */
object AppContainer {
    val mobilityRepository: BogotaMobilityRepository by lazy {
        LocalBogotaMobilityRepository()
    }

    val routingEngine: BsreRoutingEngine by lazy {
        BsreRoutingEngine(repository = mobilityRepository)
    }
}
