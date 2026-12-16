package com.example.bogoruta.core.platform

import com.example.bogoruta.core.security.InputSanitizer
import com.example.bogoruta.domain.model.CitizenIncident
import com.example.bogoruta.domain.model.DeliveryStop
import com.example.bogoruta.domain.model.FleetVehicle
import com.example.bogoruta.domain.model.IncidentType
import com.example.bogoruta.domain.model.VehicleType

/**
 * Codificador liviano multiplataforma (sin librerías externas) para persistir
 * flotas, entregas e incidentes ciudadanos localmente con sanitización defensiva.
 */
object PersistenceCodec {
    private const val ROW_SEP = "\n"
    private const val COL_SEP = "|"

    private fun cleanField(raw: String): String =
        InputSanitizer.sanitizeSearchQuery(raw).replace(COL_SEP, " ").replace("\n", " ").trim()

    fun encodeFleetVehicles(vehicles: List<FleetVehicle>): String =
        vehicles.joinToString(ROW_SEP) { v ->
            listOf(
                cleanField(v.id),
                cleanField(v.name),
                v.plateLastDigit.toString(),
                v.capacityKg.toString(),
                v.capacityVolumeM3.toString(),
                v.vehicleType.name,
                v.hasPicoYPlacaSolidario.toString(),
                v.hourlyOperatingCostCop.toString(),
                v.routeColorArgb.toString(),
            ).joinToString(COL_SEP)
        }

    fun decodeFleetVehicles(raw: String?): List<FleetVehicle>? {
        if (raw.isNullOrBlank()) return null
        val list = raw.split(ROW_SEP).mapNotNull { line ->
            val p = line.split(COL_SEP)
            if (p.size < 9) return@mapNotNull null
            val vType = VehicleType.entries.firstOrNull { it.name == p[5] } ?: VehicleType.CARGO_TRUCK
            FleetVehicle(
                id = p[0].ifBlank { return@mapNotNull null },
                name = p[1].ifBlank { "Vehículo" },
                plateLastDigit = InputSanitizer.sanitizePlateDigit(p[2].toIntOrNull() ?: 4),
                capacityKg = (p[3].toIntOrNull() ?: 1200).coerceIn(100, 25_000),
                capacityVolumeM3 = (p[4].toDoubleOrNull() ?: 10.0).coerceIn(1.0, 90.0),
                vehicleType = vType,
                hasPicoYPlacaSolidario = p[6].toBooleanStrictOrNull() ?: false,
                hourlyOperatingCostCop = (p[7].toIntOrNull() ?: 42_000).coerceIn(15_000, 250_000),
                routeColorArgb = p[8].toLongOrNull() ?: 0xFF0E9F6E,
            )
        }
        return list.ifEmpty { null }
    }

    fun encodeDeliveryStops(stops: List<DeliveryStop>): String =
        stops.joinToString(ROW_SEP) { s ->
            listOf(
                cleanField(s.id),
                cleanField(s.nodeId),
                cleanField(s.clientName),
                s.demandKg.toString(),
                s.demandVolumeM3.toString(),
                s.windowStartHour.toString(),
                s.windowEndHour.toString(),
                s.serviceMinutes.toString(),
            ).joinToString(COL_SEP)
        }

    fun decodeDeliveryStops(raw: String?, validNodeIds: Set<String>): List<DeliveryStop>? {
        if (raw == null) return null
        if (raw.isBlank()) return emptyList()
        return raw.split(ROW_SEP).mapNotNull { line ->
            val p = line.split(COL_SEP)
            if (p.size < 8) return@mapNotNull null
            val nodeId = p[1]
            if (!InputSanitizer.isValidNodeId(nodeId) || nodeId !in validNodeIds) return@mapNotNull null
            val ws = (p[5].toIntOrNull() ?: 7).coerceIn(6, 20)
            val we = (p[6].toIntOrNull() ?: 18).coerceIn(ws + 1, 22)
            DeliveryStop(
                id = p[0].ifBlank { return@mapNotNull null },
                nodeId = nodeId,
                clientName = p[2].ifBlank { "Entrega" },
                demandKg = (p[3].toIntOrNull() ?: 300).coerceIn(10, 15_000),
                demandVolumeM3 = (p[4].toDoubleOrNull() ?: 2.0).coerceIn(0.1, 45.0),
                windowStartHour = ws,
                windowEndHour = we,
                serviceMinutes = (p[7].toIntOrNull() ?: 15).coerceIn(5, 90),
            )
        }
    }

    fun encodeIncidents(incidents: List<CitizenIncident>): String =
        incidents.joinToString(ROW_SEP) { inc ->
            listOf(
                cleanField(inc.id),
                cleanField(inc.nodeId),
                cleanField(inc.nodeName),
                inc.type.name,
                cleanField(inc.note),
            ).joinToString(COL_SEP)
        }

    fun decodeIncidents(raw: String?, validNodeIds: Set<String>): List<CitizenIncident> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(ROW_SEP).mapNotNull { line ->
            val p = line.split(COL_SEP)
            if (p.size < 5) return@mapNotNull null
            val nodeId = p[1]
            if (!InputSanitizer.isValidNodeId(nodeId) || nodeId !in validNodeIds) return@mapNotNull null
            val type = IncidentType.entries.firstOrNull { it.name == p[3] } ?: return@mapNotNull null
            CitizenIncident(
                id = p[0].ifBlank { return@mapNotNull null },
                nodeId = nodeId,
                nodeName = p[2].ifBlank { nodeId },
                type = type,
                note = p[4],
            )
        }
    }
}
