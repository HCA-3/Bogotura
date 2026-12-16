package com.example.bogoruta.di

import com.example.bogoruta.data.repository.LocalBogotaMobilityRepository
import com.example.bogoruta.domain.engine.BsreRoutingEngine
import com.example.bogoruta.domain.repository.BogotaMobilityRepository
import com.example.bogoruta.domain.usecase.CalculateSmartRouteUseCase
import com.example.bogoruta.domain.usecase.EvaluatePicoYPlacaUseCase
import com.example.bogoruta.domain.usecase.GetMobilityCatalogUseCase
import com.example.bogoruta.domain.usecase.RunCorridorBenchmarkUseCase
import com.example.bogoruta.domain.usecase.RunSecurityAuditUseCase
import com.example.bogoruta.presentation.viewmodel.BogoRutaViewModel

/**
 * Contenedor liviano de Inyección de Dependencias (manual DI multiplataforma).
 * Ensambla repositorio, motor BSRE y casos de uso de dominio.
 */
object AppContainer {
    val mobilityRepository: BogotaMobilityRepository by lazy {
        LocalBogotaMobilityRepository()
    }

    val routingEngine: BsreRoutingEngine by lazy {
        BsreRoutingEngine(repository = mobilityRepository)
    }

    val calculateSmartRouteUseCase: CalculateSmartRouteUseCase by lazy {
        CalculateSmartRouteUseCase(engine = routingEngine)
    }

    val evaluatePicoYPlacaUseCase: EvaluatePicoYPlacaUseCase by lazy {
        EvaluatePicoYPlacaUseCase()
    }

    val runCorridorBenchmarkUseCase: RunCorridorBenchmarkUseCase by lazy {
        RunCorridorBenchmarkUseCase(engine = routingEngine)
    }

    val getMobilityCatalogUseCase: GetMobilityCatalogUseCase by lazy {
        GetMobilityCatalogUseCase(repository = mobilityRepository)
    }

    val runSecurityAuditUseCase: RunSecurityAuditUseCase by lazy {
        RunSecurityAuditUseCase(repository = mobilityRepository)
    }

    fun createBogoRutaViewModel(): BogoRutaViewModel = BogoRutaViewModel(
        calculateSmartRoute = calculateSmartRouteUseCase,
        evaluatePicoYPlaca = evaluatePicoYPlacaUseCase,
        runCorridorBenchmark = runCorridorBenchmarkUseCase,
        getMobilityCatalog = getMobilityCatalogUseCase,
        runSecurityAudit = runSecurityAuditUseCase,
    )
}
