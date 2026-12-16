package com.example.bogoruta.core.security

import com.example.bogoruta.data.repository.LocalBogotaMobilityRepository
import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.domain.model.BsreWeights
import com.example.bogoruta.domain.model.GeoPoint
import com.example.bogoruta.domain.model.VehicleProfile
import com.example.bogoruta.presentation.state.BogoRutaEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecurityHardeningTest {

    @Test
    fun inputSanitizerStripsDangerousCharsAndBoundsLength() {
        val malicious = "  <script>;'\"\\`alert(1)\u0000" + "a".repeat(100)
        val clean = InputSanitizer.sanitizeSearchQuery(malicious)
        assertFalse(clean.contains('<'))
        assertFalse(clean.contains('>'))
        assertFalse(clean.contains(';'))
        assertFalse(clean.contains('\''))
        assertFalse(clean.contains('"'))
        assertFalse(clean.contains('\\'))
        assertFalse(clean.contains('\u0000'))
        assertTrue(clean.length <= 64)
    }

    @Test
    fun inputSanitizerEnforcesBogotaGeofenceAndFiniteWeights() {
        assertTrue(InputSanitizer.isWithinBogotaGeofence(GeoPoint(4.6336, -74.0663))) // U. Católica Bogotá
        assertFalse(InputSanitizer.isWithinBogotaGeofence(GeoPoint(6.2442, -75.5812))) // Medellín
        assertFalse(InputSanitizer.isWithinBogotaGeofence(GeoPoint(Double.NaN, -74.07)))

        assertTrue(InputSanitizer.isValidNodeId("u_catolica"))
        assertFalse(InputSanitizer.isValidNodeId("../etc/passwd"))
        assertFalse(InputSanitizer.isValidNodeId("DROP TABLE nodes;"))

        val dirtyWeights = BsreWeights(
            wTime = Double.NaN,
            wDistance = Double.POSITIVE_INFINITY,
            wSafety = -5.0,
            wPavement = 99.0,
            wCameras = 0.5,
            wEco = Double.NEGATIVE_INFINITY,
        )
        val safe = InputSanitizer.sanitizeWeights(dirtyWeights)
        assertEquals(0.0, safe.wTime)
        assertEquals(0.0, safe.wDistance)
        assertEquals(0.0, safe.wSafety)
        assertEquals(1.0, safe.wPavement)
        assertEquals(0.5, safe.wCameras)
        assertEquals(0.0, safe.wEco)
    }

    @Test
    fun privacyMaskerHidesPlateAndBlursCoordinatesInPrivacyMode() {
        assertEquals("BOG · ••4", PrivacyMasker.formatPlateDisplay(4, privacyMode = false))
        assertEquals("••• · •••", PrivacyMasker.formatPlateDisplay(4, privacyMode = true))

        assertEquals("PyP Activo", PrivacyMasker.formatTopBarBadge(4, isRestricted = true, privacyMode = true))
        assertEquals("PyP · Placa 4", PrivacyMasker.formatTopBarBadge(4, isRestricted = true, privacyMode = false))

        val blurred = PrivacyMasker.formatCoordinates(GeoPoint(4.633612, -74.066399), privacyMode = true)
        assertTrue(blurred.contains("±1.1 km"))
    }

    @Test
    fun dataIntegrityVerifierPassesAllChecksOnOfficialBogotaCatalog() {
        val report = DataIntegrityVerifier.audit(LocalBogotaMobilityRepository())
        assertEquals(4, report.totalCount)
        assertTrue(report.allPassed, "Failed security checks: ${report.checks.filter { !it.passed }}")
    }

    @Test
    fun viewModelRejectsInvalidNodeIdsAndClampsPlateDigit() {
        val vm = AppContainer.createBogoRutaViewModel()
        val initialOrigin = vm.uiState.value.originId

        vm.onEvent(BogoRutaEvent.SelectOrigin("'; DROP TABLE nodes;--"))
        assertEquals(initialOrigin, vm.uiState.value.originId)

        vm.onEvent(BogoRutaEvent.UpdateVehicle(VehicleProfile(plateLastDigit = 99)))
        assertEquals(9, vm.uiState.value.vehicle.plateLastDigit)

        vm.onEvent(BogoRutaEvent.TogglePrivacyMode(true))
        assertTrue(vm.uiState.value.privacyMode)
    }
}
