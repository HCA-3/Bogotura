<div align="center">

<img src="./docs/assets/logo_bogoruta.jpeg" alt="Logo BogoRuta" width="180" style="border-radius: 24px;" />

# BogoRuta v3.1

### Motor de Ruteo Inteligente Multicriterio (BSRE) y Coordinación de Flotas (CVRPTW + 2-Opt) para Bogotá D.C.

![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin_Multiplatform-2.5.0-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Material_3-1.13.0-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-API_29%2B-3DDC84?logo=android&logoColor=white)
![OpenStreetMap](https://img.shields.io/badge/Map-OSM_%2B_OSRM_%2B_Nominatim_%2B_Offline-0E9F6E)
![Security](https://img.shields.io/badge/Security-OWASP_MASVS_%2B_Ley_1581-0A1D37)

**Trabajo de Grado · Ingeniería Industrial · Universidad Católica de Colombia**  
Autor: **David Santiago Castelblanco Artunduaga** · Asesora: **Ing. Francy Rocío Castellanos Oviedo, M.Sc.**

</div>

---

## Acerca del Proyecto

**BogoRuta** es una aplicación móvil multiplataforma (**Android & iOS**) que materializa el **Bogotá Smart Routing Engine (BSRE)** y un motor de logística urbana **CVRPTW + 2-Opt**. Supera el paradigma tradicional centrado únicamente en tiempo mínimo incorporando datos abiertos oficiales de Bogotá D.C. (siniestralidad histórica IPAT, 128 Cámaras Salvavidas, 152 estaciones TransMilenio, frentes de obra PMT del Metro L1 e IDU, Ciclovía Recreativa dominical, pendientes topográficas y reglas de Pico y Placa).

---

## Fundamento Matemático (BSRE + CVRPTW)

### 1. Función de Costo Generalizado Multicriterio (Ruteo Individual)

$$C(e, t, v) = w_t \cdot T(e, t) + w_d \cdot D(e) + w_{seg} \cdot S_{riesgo}(e, t) + w_{pav} \cdot P_{det}(e) + w_{cam} \cdot C_{cam}(e) + w_{eco} \cdot E(e, v) + B_{op}(e, t, v)$$

* **Curva BPR de congestión urbana:** $T(e, t) = T_0 \cdot [1 + 0.15 \cdot (V / C_{eff})^4]$, ajustada por franja horaria y reducción de capacidad en frentes de obra PMT (`0.50–0.72`).
* **6 perfiles de navegación:**
  1. **BSRE Equilibrada** (`42% tiempo · 20% seguridad · 13% distancia · 10% pavimento · 8% cámaras · 7% eco`)
  2. **Ruta Segura (Safe Routing)** — prioriza corredores iluminados y minimiza exposición a zonas IPAT/ANSV (`55% seguridad`).
  3. **Protección Mecánica** — evita vías con bajo Índice de Condición de Pavimento (ICP) y obras severas (`48% pavimento`).
  4. **Cero Infracciones** — minimiza paso por Cámaras Salvavidas SDM y refuerza control legal (`45% cámaras`).
  5. **Eco / Vehículo Eléctrico** — modela consumo (L o kWh), regeneración en pendientes descendentes y CO₂ (`45% eco`).
  6. **Solo Tiempo (Referencia)** — línea base convencional para comparación directa sobre el mapa.

### 2. Coordinación de Flotas Multi-Vehículo (CVRPTW + 2-Opt)

* **Capacidad 2D simultánea:** peso máximo (`kg`) y volumen máximo (`m³`) por vehículo.
* **Ventanas horarias:** validación de horarios de entrega y cargue/descargue con estimación de llegada (`HH:MM`).
* **Pico y Placa automático:** bloquea vehículos restringidos y prioriza flotas eléctricas/híbridas exentas o placas habilitadas.
* **Búsqueda local 2-Opt:** elimina cruces en la secuencia de paradas preservando las ventanas horarias y reportando los kilómetros ahorrados.
* **Costos operativos en COP:** calcula energía (Gasolina `$16.000/L`, ACPM `$10.800/L`, Eléctrico `$920/kWh`) más tarifa horaria del vehículo/operador.

---

## Funcionalidades Principales (v3.1)

| Pestaña | Capacidades Destacadas |
| :--- | :--- |
| **Rutas** | Mapa híbrido **OpenStreetMap real (HTTPS via OSMDroid)** con **trazado real siguiendo calles (OSRM HTTPS)** y cambio en 1 toque a **Vectorial Offline**, **auto-zoom inteligente**, **buscador de direcciones reales de Bogotá (Nominatim HTTPS)** con anclaje al nodo arterial más cercano, 6 capas activables, botón **Mi Ubicación GPS**, favoritos de 1 toque, **Modo Conducción Activa** con **seguimiento GPS continuo** (auto-avance de maniobras a `< 220 m`, **recálculo automático fuera de ruta `> 650 m`** y **guía por voz offline `es-CO`**), escudo de velocidad / Cámaras Salvavidas, costo energético en COP y **reportes ciudadanos** (huecos, choques, inundaciones, cierres) con recálculo dinámico BSRE. |
| **Flota** | Mapa híbrido con **todas las rutas de la flota en colores distintos siguiendo calles reales (OSRM)**, **filtro interactivo por vehículo** (`Todas` o vehículo individual), selector de depósito, gestión de vehículos (`kg`, `m³`, `COP/h`) y pedidos con ventanas horarias, refinamiento **2-Opt** y botón **Compartir Manifiesto** (WhatsApp / Correo). |
| **Datos** | Observatorio interactivo y buscador sobre 128 Cámaras Salvavidas, top 10 localidades y 30 hotspots IPAT, 152 estaciones TransMilenio, 8 obras PMT, 16 Ciclovías y 20 sensores CGT. |
| **Vehículo** | Placa visual colombiana, selector de dígito `0–9`, matriz energética (Gasolina, Diésel, Híbrido, Eléctrico, Moto, Carga), Pico y Placa Solidario, **Modo Privacidad (Ley 1581)** y **persistencia local completa** (preferencias, flota personalizada, pedidos, depósito, incidentes ciudadanos y estado de bienvenida). |
| **Motor** | Ecuación BSRE, **calibrador de pesos $w_i$ en vivo**, benchmark experimental de los 4 corredores críticos con botón **Exportar**, y **Panel de Auditoría de Seguridad (4/4 OK)**. |
| **Bienvenida y Legal** | **Pantalla inicial obligatoria (2 pasos)** al arrancar por primera vez: muestra **Autores y Créditos Académicos** (Universidad Católica de Colombia), **Términos y Condiciones**, **Política de Privacidad (Ley 1581 de 2012 y Derechos ARCO)** y **Atribuciones OpenStreetMap ODbL / OSRM / Nominatim** con consentimiento expreso (*opt-in* desmarcado por defecto), seguido de configuración rápida de placa, vehículo y prioridad BSRE. |
| **Ajustes (Temas e Idiomas)** | Panel centralizado en Material 3 accesible desde la barra superior y desde Vehículo: **4 modos de tema** (`Sistema`, `Claro`, `Oscuro`, `Alto Contraste WCAG AAA`), **idioma automático según el sistema + 5 idiomas principales** (`Español`, `English`, `Português`, `Français`, `Deutsch`) con **sincronización automática del motor de voz TTS**, privacidad, Términos y Autores. |

---

## Datos Abiertos Oficiales Integrados (Capa ETL)

Generados de forma reproducible mediante [`scripts/etl/etl_bogota_data.py`](./scripts/etl/etl_bogota_data.py) a partir de las 19 bases oficiales verificadas y 45 variables maestras de Bogotá D.C.:

| Capa Geoespacial | Fuente Oficial | Registros Integrados |
| :--- | :--- | :---: |
| **Histórico Siniestros IPAT** | Secretaría Distrital de Movilidad (SDM) | **199.143** (30 hotspots + 20 localidades) |
| **Cámaras Salvavidas (Fotodetección)** | SDM / SIMUR | **128** puntos georreferenciados |
| **Estaciones Troncales TransMilenio** | TransMilenio S.A. (GIS) | **152** estaciones (Park & Ride) |
| **Sensores de Aforo Vehicular** | Centro de Gestión de Tránsito (CGT) | **20** estaciones sensorizadas |
| **Ciclovía Recreativa (Domingos 7–14h)** | IDRD / IDU | **16** corredores (127 km) |
| **Frentes de Obra PMT** | Empresa Metro de Bogotá / IDU | **8** zonas críticas activas |
| **Red Vial Arterial de Bogotá** | IDECA POT Decreto 555 + OSM | **44** nodos / **158** arcos dirigidos |

---

## Arquitectura y Estructura del Repositorio

BogoRuta sigue **Clean Architecture + MVVM + Unidirectional Data Flow (UDF)** con cero fugas entre `presentation/` y `data/`:

```text
BogoRuta/
├── androidApp/                 # Entry point Android (MainActivity, Manifest, Network Sec, R8, íconos)
├── iosApp/                     # Entry point iOS (SwiftUI -> Shared Framework, AppIcon 1024px)
├── documentacion/              # Documentación integral y manuales de uso (Word .docx y PDF 17 págs.)
├── requisitos/                 # Especificación SRS ISO/IEC/IEEE 29148 & ISO 25010 (Word .docx y PDF)
├── docs/                       # Guías técnicas (arquitectura_bsre.md, seguridad.md, assets/)
├── scripts/
│   ├── etl/                    # Pipeline geoespacial Python (etl_bogota_data.py)
│   └── docs/                   # Generadores automáticos de informes Word/PDF
└── shared/src/
    ├── commonMain/kotlin/com/example/bogoruta/
    │   ├── App.kt              # Shell Material 3 (TopBar, NavigationBar 5 pestañas, Onboarding, GPS continuo, TTS, Persistencia)
    │   ├── core/               # i18n/ (5 idiomas + Sistema), preferences/ (Temas + Legal), network/ (OSRM + Nominatim HTTPS), platform/, security/, util/
    │   ├── di/AppContainer.kt  # Contenedor DI multiplataforma
    │   ├── data/               # datasource/ (Catálogos ETL) + repository/ (LocalBogotaMobilityRepository)
    │   ├── domain/             # model/ (4 archivos), repository/ (Interfaz), engine/ (BSRE, PyP, CVRPTW+2Opt), usecase/ (6 casos)
    │   └── presentation/       # state/, viewmodel/, theme/ (4 modos M3), components/ (HybridBogotaMap, OnboardingOverlay, SettingsDialog, LegalAndAuthors), features/ (5 pantallas)
    ├── androidMain/            # OSMDroid + OSRM/Nominatim HTTPS, SharedPreferences, TextToSpeech multi-idioma, LocationListener GPS, Share Intent
    ├── iosMain/                # MainViewController, NSUserDefaults, NSLocale, Mapa Vectorial, Stubs StreetServices
    └── commonTest/             # 8 suites automatizadas (Repo, BSRE, PyP, Fleet+2Opt+GPS, ViewModel, Seguridad, Funcional v3.0, Temas/Idiomas/Legal v3.1)
```

---

## Seguridad y Privacidad (OWASP MASVS + Ley 1581 de 2012)

* **Tráfico seguro (`MASVS-NETWORK`):** `usesCleartextTraffic="false"` y `network_security_config.xml` exigiendo HTTPS (tiles OpenStreetMap, geometría vial OSRM y geocodificador Nominatim estrictamente sobre HTTPS).
* **Almacenamiento seguro (`MASVS-STORAGE`):** `allowBackup="false"` y `data_extraction_rules.xml` bloqueando extracción ADB/nube.
* **Endurecimiento Release (`MASVS-RESILIENCE`):** R8 activado (`isMinifyEnabled = true`, `isShrinkResources = true`) con eliminación de `Log.v/d/i`.
* **Privacidad por diseño (Ley 1581):** nunca solicita ni almacena placas completas; incluye **Modo Privacidad** para ocultar el dígito en pantalla y difuminar coordenadas (±1.1 km).
* **Auditoría en ejecución:** `DataIntegrityVerifier` valida en vivo 4 controles (`SEC-GEO`, `SEC-GRAPH`, `SEC-METRICS`, `SEC-MASVS`).

---

## Documentación Oficial y Manuales

* **Documentación Técnica y Manuales de Uso (17 páginas):**
  * Word: [`documentacion/BogoRuta_Documentacion_Completa_y_Manuales.docx`](./documentacion/BogoRuta_Documentacion_Completa_y_Manuales.docx)
  * PDF: [`documentacion/BogoRuta_Documentacion_Completa_y_Manuales.pdf`](./documentacion/BogoRuta_Documentacion_Completa_y_Manuales.pdf)
* **Especificación de Requisitos SRS (ISO/IEC/IEEE 29148 & ISO 25010):**
  * Word: [`requisitos/BogoRuta_SRS_Especificacion_Requisitos_ISO29148.docx`](./requisitos/BogoRuta_SRS_Especificacion_Requisitos_ISO29148.docx)
  * PDF: [`requisitos/BogoRuta_SRS_Especificacion_Requisitos_ISO29148.pdf`](./requisitos/BogoRuta_SRS_Especificacion_Requisitos_ISO29148.pdf)
* **Guías técnicas Markdown:** [`docs/arquitectura_bsre.md`](./docs/arquitectura_bsre.md) · [`docs/seguridad.md`](./docs/seguridad.md)

---

## Compilación, Pruebas e Instalación en Celular Android

```bash
# 1. Ejecutar las 8 suites de pruebas unitarias
./gradlew :shared:testAndroidHostTest

# 2. Compilar APK Debug instalable para celular Android (API 29+)
./gradlew :androidApp:assembleDebug
# Salida: androidApp/build/outputs/apk/debug/androidApp-debug.apk

# 3. Compilar APK Release endurecido con R8
./gradlew :androidApp:assembleRelease

# 4. (Opcional) Regenerar catálogos Kotlin desde las bases limpias de Bogotá
python scripts/etl/etl_bogota_data.py
```

### Ejecución desde Android Studio
1. Abre la carpeta raíz del repositorio en **Android Studio** y espera la sincronización de Gradle.
2. Conecta tu celular Android con **Depuración USB** (o inicia un emulador API 29+).
3. Selecciona la configuración `androidApp` y presiona **Run (▶)**.
