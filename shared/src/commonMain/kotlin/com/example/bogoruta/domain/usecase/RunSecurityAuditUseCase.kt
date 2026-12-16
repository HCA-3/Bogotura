package com.example.bogoruta.domain.usecase

import com.example.bogoruta.core.security.DataIntegrityVerifier
import com.example.bogoruta.core.security.SecurityAuditReport
import com.example.bogoruta.domain.repository.BogotaMobilityRepository

/**
 * Caso de uso: ejecutar la auditoría de integridad de datos y controles de seguridad.
 */
class RunSecurityAuditUseCase(
    private val repository: BogotaMobilityRepository,
) {
    operator fun invoke(): SecurityAuditReport = DataIntegrityVerifier.audit(repository)
}
