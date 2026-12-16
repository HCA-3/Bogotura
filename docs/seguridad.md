# Seguridad y Privacidad de BogoRuta v3.1 (OWASP MASVS + Ley 1581 de 2012)

Este documento describe los controles de seguridad de aplicación móvil (AppSec), consentimiento expreso inicial, gestión mínima de permisos, protección de datos personales y verificación de integridad implementados en **BogoRuta v3.1**.

---

## 1. Endurecimiento de Plataforma Android (`androidApp/`)

| Control | Archivo | Objetivo de Seguridad (OWASP MASVS) |
| :--- | :--- | :--- |
| **Bloqueo de tráfico HTTP en texto plano** | `AndroidManifest.xml` + `res/xml/network_security_config.xml` + `BogotaStreetServices.android.kt` | `usesCleartextTraffic="false"` y `cleartextTrafficPermitted="false"`, exigiendo HTTPS (tiles OpenStreetMap, geometría OSRM y geocodificador Nominatim) y confiando solo en CAs del sistema (`MASVS-NETWORK`). |
| **Bloqueo de respaldos y extracción ADB/Nube** | `AndroidManifest.xml` + `res/xml/data_extraction_rules.xml` | `allowBackup="false"` y exclusión explícita de `sharedpref`, `database`, `file` y `root` en copias en la nube y transferencias entre dispositivos (`MASVS-STORAGE`). |
| **Principio de Mínimo Privilegio en Permisos** | `AndroidManifest.xml` + `PlatformServices.android.kt` | `INTERNET`/`ACCESS_NETWORK_STATE` solo para tiles HTTPS OSM, OSRM y Nominatim bajo demanda (sin autocompletado por tecla y con `User-Agent` propio); caché de OSMDroid en `context.cacheDir` privado; `ACCESS_FINE_LOCATION` solicitado únicamente bajo demanda al pulsar **Mi GPS** o durante **Conducción Activa** (`LocationListener` detenido automáticamente al salir). |
| **Persistencia Privada Local** | `PlatformServices.android.kt` + `PersistenceCodec.kt` | Uso exclusivo de `SharedPreferences` en `Context.MODE_PRIVATE` guardando preferencias, tema, idioma, consentimiento legal versionado (`v3.1`), flotas e incidentes sin almacenar jamás placas completas ni historiales de ubicación en la nube. |
| **Ofuscación R8 y eliminación de logs** | `androidApp/build.gradle.kts` + `proguard-rules.pro` | `isMinifyEnabled = true`, `isShrinkResources = true` y remoción automática de llamadas `Log.v/d/i` en compilaciones `release` (`MASVS-RESILIENCE`). |

---

## 2. Seguridad en Lógica Compartida (`shared/core/security/`)

* **`InputSanitizer.kt`:**
  * Sanitiza cadenas de búsqueda, nombres de vehículos/clientes y notas de incidentes eliminando caracteres de control (`< 0x20`) y símbolos peligrosos (`<`, `>`, `;`, `'`, `"`, `\`, `` ` ``) con longitud acotada a 64 caracteres.
  * Valida identificadores de nodos contra una lista blanca estricta (`^[a-z0-9_]{2,40}$`) y existencia real en el grafo antes de recalcular rutas o asignar entregas.
  * Acota los pesos de la función BSRE $w_i \in [0.0, 1.0]$ y capacidades CVRPTW rechazando valores `NaN` o `±Infinity`.
  * Valida geovalla oficial **WGS84 de Bogotá D.C.** ($\text{lat} \in [4.30, 4.95]$, $\text{lon} \in [-74.35, -73.90]$) tanto sobre los datos abiertos como sobre las lecturas GPS entrantes.
* **`PrivacyMasker.kt` + `OnboardingOverlay.kt` (Ley 1581 de 2012 — Habeas Data Colombia):**
  * **Consentimiento previo, expreso e informado (Opt-In):** en el primer arranque (o si cambia la versión de términos), la aplicación presenta los Términos y Condiciones, la Política de Privacidad, los Autores académicos y las atribuciones OpenStreetMap ODbL con una **casilla desmarcada por defecto**. No permite ingresar sin aceptación expresa.
  * **Derechos ARCO:** canal de atención documentado (`dscastelblanco57@ucatolica.edu.co`) y borrado inmediato desde el dispositivo.
  * **Minimización de datos:** BogoRuta jamás solicita ni almacena la placa vehicular completa; únicamente procesa el último dígito (`0–9`).
  * **Modo Privacidad:** switch en **Ajustes** y **Vehículo** (persistido localmente) que oculta el dígito en la placa visual (`••• · •••`) y en la barra superior (`PyP Activo`), y difumina coordenadas a ±1.1 km.
* **`DataIntegrityVerifier.kt` + `RunSecurityAuditUseCase.kt`:**
  * Ejecuta en tiempo real 4 verificaciones auditables visibles en el **Panel de Auditoría de Seguridad** (pestaña **Motor**):
    1. `SEC-GEO`: 100% de nodos, Cámaras Salvavidas y estaciones TransMilenio dentro de la geovalla WGS84 de Bogotá.
    2. `SEC-GRAPH`: Integridad referencial de los 158 arcos dirigidos sin nodos huérfanos.
    3. `SEC-METRICS`: Invariantes numéricos de riesgo IPAT $[0, 1]$, pavimento ICP $[0, 100]$ y límites legales $[20, 90\text{ km/h}]$.
    4. `SEC-MASVS`: Cumplimiento de políticas de transporte, respaldo y minimización de datos.
