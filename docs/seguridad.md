# Seguridad y Privacidad de BogoRuta (OWASP MASVS + Ley 1581 de 2012)

Este documento describe los controles de seguridad de aplicación móvil (AppSec), protección de datos personales y verificación de integridad implementados en **BogoRuta**.

---

## 1. Endurecimiento de Plataforma Android (`androidApp/`)

| Control | Archivo | Objetivo de Seguridad (OWASP MASVS) |
| :--- | :--- | :--- |
| **Bloqueo de tráfico HTTP en texto plano** | `AndroidManifest.xml` + `res/xml/network_security_config.xml` | `usesCleartextTraffic="false"` y `cleartextTrafficPermitted="false"`, confiando únicamente en autoridades certificadoras del sistema (`MASVS-NETWORK`). |
| **Bloqueo de respaldos y extracción ADB/Nube** | `AndroidManifest.xml` + `res/xml/data_extraction_rules.xml` | `allowBackup="false"` y exclusión explícita de `sharedpref`, `database`, `file` y `root` en copias en la nube y transferencias entre dispositivos (`MASVS-STORAGE`). |
| **Ofuscación R8 y eliminación de logs** | `androidApp/build.gradle.kts` + `proguard-rules.pro` | `isMinifyEnabled = true`, `isShrinkResources = true` y remoción automática de llamadas `Log.v/d/i` en compilaciones `release` (`MASVS-RESILIENCE`). |

---

## 2. Seguridad en Lógica Compartida (`shared/core/security/`)

* **`InputSanitizer.kt`:**
  * Sanitiza cadenas de búsqueda eliminando caracteres de control (`< 0x20`) y símbolos potencialmente peligrosos (`<`, `>`, `;`, `'`, `"`, `\`, `` ` ``) con longitud máxima acotada a 64 caracteres.
  * Valida identificadores de nodos contra una lista blanca estricta (`^[a-z0-9_]{2,40}$`) y existencia real en el grafo antes de recalcular rutas en `BogoRutaViewModel`.
  * Acota los pesos de la función BSRE $w_i \in [0.0, 1.0]$ rechazando valores `NaN` o `±Infinity`.
  * Valida geovalla oficial **WGS84 de Bogotá D.C.** ($\text{lat} \in [4.30, 4.95]$, $\text{lon} \in [-74.35, -73.90]$).
* **`PrivacyMasker.kt` (Ley 1581 de 2012 — Habeas Data Colombia):**
  * **Minimización de datos:** BogoRuta jamás solicita ni almacena la placa vehicular completa; únicamente procesa el último dígito (`0–9`) necesario para la regla de Pico y Placa.
  * **Modo Privacidad:** switch accesible en la pestaña **Vehículo** que oculta incluso el dígito en la placa visual (`••• · •••`) y en la barra superior (`PyP Activo`), y difumina coordenadas exactas a ±1.1 km.
* **`DataIntegrityVerifier.kt` + `RunSecurityAuditUseCase.kt`:**
  * Ejecuta en tiempo real 4 verificaciones auditables visibles en el **Panel de Auditoría de Seguridad** (pestaña **Motor**):
    1. `SEC-GEO`: 100% de nodos, Cámaras Salvavidas y estaciones TransMilenio dentro de la geovalla WGS84 de Bogotá.
    2. `SEC-GRAPH`: Integridad referencial de los 158 arcos dirigidos sin nodos huérfanos.
    3. `SEC-METRICS`: Invariantes numéricos de riesgo IPAT $[0, 1]$, pavimento ICP $[0, 100]$ y límites legales $[20, 90\text{ km/h}]$.
    4. `SEC-MASVS`: Cumplimiento de políticas de transporte, respaldo y minimización de datos.
