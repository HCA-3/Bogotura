package com.example.bogoruta.presentation.viewmodel

import com.example.bogoruta.core.i18n.stringsFor
import com.example.bogoruta.core.platform.PersistedSettings
import com.example.bogoruta.core.preferences.AppLanguage
import com.example.bogoruta.core.preferences.AppThemeMode
import com.example.bogoruta.core.preferences.LegalMetadata
import com.example.bogoruta.di.AppContainer
import com.example.bogoruta.presentation.state.BogoRutaEvent
import com.example.bogoruta.presentation.state.BogoTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class BogoRutaPreferencesAndLegalTest {

    @Test
    fun appLanguageResolvesSystemAndAllFiveMainLanguages() {
        assertEquals(5, AppLanguage.FIVE_MAIN_LANGUAGES.size)
        assertEquals(AppLanguage.ES, AppLanguage.SYSTEM.resolve("es-CO"))
        assertEquals(AppLanguage.EN, AppLanguage.SYSTEM.resolve("en-US"))
        assertEquals(AppLanguage.PT, AppLanguage.SYSTEM.resolve("pt-BR"))
        assertEquals(AppLanguage.FR, AppLanguage.SYSTEM.resolve("fr-FR"))
        assertEquals(AppLanguage.DE, AppLanguage.SYSTEM.resolve("de-DE"))
        assertEquals(AppLanguage.ES, AppLanguage.SYSTEM.resolve("ja-JP")) // fallback seguro a ES

        // Cada uno de los 5 idiomas principales debe entregar textos no vacíos y diferenciados
        val labels = AppLanguage.FIVE_MAIN_LANGUAGES.map { lang ->
            val s = stringsFor(lang)
            assertTrue(s.welcomeTitle.isNotBlank())
            assertTrue(s.termsSection3Title.contains("1581"))
            assertTrue(s.openDataAttributionBody.contains("OpenStreetMap"))
            s.tabLabel(BogoTab.ROUTES)
        }
        assertEquals(5, labels.toSet().size)
    }

    @Test
    fun appThemeModeResolvesDarkAndFallbacksProperly() {
        assertTrue(AppThemeMode.SYSTEM.resolvesDark(systemIsDark = true))
        assertFalse(AppThemeMode.SYSTEM.resolvesDark(systemIsDark = false))
        assertTrue(AppThemeMode.DARK.resolvesDark(systemIsDark = false))
        assertFalse(AppThemeMode.LIGHT.resolvesDark(systemIsDark = true))
        assertFalse(AppThemeMode.HIGH_CONTRAST.resolvesDark(systemIsDark = true))

        assertEquals(AppThemeMode.HIGH_CONTRAST, AppThemeMode.fromKey("HIGH_CONTRAST"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromKey(null, fallbackDark = true))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey("UNKNOWN", fallbackDark = false))
    }

    @Test
    fun viewModelHandlesTermsAcceptanceThemeLanguageAndSettingsDialog() {
        val vm = AppContainer.createBogoRutaViewModel()
        assertFalse(vm.uiState.value.termsAccepted)
        assertEquals(AppThemeMode.SYSTEM, vm.uiState.value.themeMode)
        assertEquals(AppLanguage.SYSTEM, vm.uiState.value.language)
        assertFalse(vm.uiState.value.showSettingsDialog)

        vm.onEvent(BogoRutaEvent.AcceptTerms)
        assertTrue(vm.uiState.value.termsAccepted)
        assertEquals(LegalMetadata.CURRENT_TERMS_VERSION, vm.uiState.value.acceptedTermsVersion)

        vm.onEvent(BogoRutaEvent.SelectThemeMode(AppThemeMode.HIGH_CONTRAST))
        assertEquals(AppThemeMode.HIGH_CONTRAST, vm.uiState.value.themeMode)
        assertFalse(vm.uiState.value.darkTheme)

        vm.onEvent(BogoRutaEvent.SelectLanguage(AppLanguage.FR))
        assertEquals(AppLanguage.FR, vm.uiState.value.language)

        vm.onEvent(BogoRutaEvent.ToggleSettingsDialog(true))
        assertTrue(vm.uiState.value.showSettingsDialog)
        vm.onEvent(BogoRutaEvent.ToggleSettingsDialog(false))
        assertFalse(vm.uiState.value.showSettingsDialog)
    }

    @Test
    fun persistedSettingsRestoresThemeLanguageAndRePromptsIfTermsVersionChanges() {
        val vm = AppContainer.createBogoRutaViewModel()

        // Versión vigente de términos -> aceptado
        vm.onEvent(
            BogoRutaEvent.ApplyPersistedSettings(
                PersistedSettings(
                    plateLastDigit = 6,
                    vehicleTypeName = "ELECTRIC_CAR",
                    hasPicoYPlacaSolidario = false,
                    avoidTolls = false,
                    darkTheme = true,
                    privacyMode = true,
                    voiceEnabled = true,
                    mapModeName = "OSM_STREET",
                    profileName = "BALANCED",
                    scenarioName = "PEAK_MORNING",
                    onboardingCompleted = true,
                    themeModeName = "DARK",
                    languageCode = "en",
                    termsAccepted = true,
                    termsVersion = LegalMetadata.CURRENT_TERMS_VERSION,
                )
            )
        )
        assertEquals(AppThemeMode.DARK, vm.uiState.value.themeMode)
        assertEquals(AppLanguage.EN, vm.uiState.value.language)
        assertTrue(vm.uiState.value.termsAccepted)

        // Versión antigua de términos -> exige nueva aceptación
        vm.onEvent(
            BogoRutaEvent.ApplyPersistedSettings(
                PersistedSettings(
                    plateLastDigit = 6,
                    vehicleTypeName = "ELECTRIC_CAR",
                    hasPicoYPlacaSolidario = false,
                    avoidTolls = false,
                    darkTheme = false,
                    privacyMode = false,
                    voiceEnabled = true,
                    mapModeName = "OSM_STREET",
                    profileName = "BALANCED",
                    scenarioName = "PEAK_MORNING",
                    onboardingCompleted = true,
                    themeModeName = "HIGH_CONTRAST",
                    languageCode = "de",
                    termsAccepted = true,
                    termsVersion = "1.0",
                )
            )
        )
        assertEquals(AppThemeMode.HIGH_CONTRAST, vm.uiState.value.themeMode)
        assertEquals(AppLanguage.DE, vm.uiState.value.language)
        assertFalse(vm.uiState.value.termsAccepted)
        assertNotEquals(LegalMetadata.CURRENT_TERMS_VERSION, vm.uiState.value.acceptedTermsVersion)
    }
}
