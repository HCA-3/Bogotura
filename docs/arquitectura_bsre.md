# Arquitectura Técnica de BogoRuta (BSRE)

**BogoRuta** implementa una arquitectura limpia por capas y módulos funcionales sobre **Kotlin Multiplatform (KMP)** y **Compose Multiplatform**, alineada con el diseño de 4 capas definido en el trabajo de grado de Ingeniería Industrial (Universidad Católica de Colombia).

---

## Estructura de Carpetas del Repositorio

```text
BogoRuta/
├── androidApp/                                  # Aplicación Android (MainActivity, AndroidManifest, recursos)
├── iosApp/                                      # Aplicación iOS (SwiftUI Wrapper -> Shared Framework)
├── docs/                                        # Documentación técnica y trazabilidad académica
│   └── arquitectura_bsre.md
├── scripts/
│   └── etl/
│       └── etl_bogota_data.py                   # Capa 1: Pipeline ETL Geoespacial (IDECA, SDM, SIMUR, TM, IDU)
└── shared/
    └── src/
        ├── commonMain/kotlin/com/example/bogoruta/
        │   ├── App.kt                           # Shell principal de navegación (Material 3)
        │   ├── core/
        │   │   ├── platform/Platform.kt         # Abstracción multiplataforma (expect/actual)
        │   │   └── util/FormatUtils.kt          # Formateo numérico multiplataforma
        │   ├── data/
        │   │   ├── datasource/
        │   │   │   ├── BogotaOpenDataCatalog.kt # 128 cámaras, 152 TM, 30 hotspots IPAT, 20 CGT, 16 Ciclovía
        │   │   │   └── BogotaRoadNetworkData.kt # Grafo vial de 44 nodos y 158 arcos dirigidos
        │   │   └── repository/
        │   │       └── BogotaMobilityRepository.kt
        │   ├── domain/
        │   │   ├── model/
        │   │   │   ├── GeoModels.kt             # Entidades geoespaciales WGS84
        │   │   │   ├── RoadNetworkModels.kt     # Topología de grafo (nodos y arcos)
        │   │   │   └── RoutingModels.kt         # Perfiles, pesos BSRE, escenarios y resultados
        │   │   └── engine/
        │   │       ├── BsreRoutingEngine.kt     # Motor Dijkstra multicriterio + curva BPR
        │   │       └── PicoYPlacaEvaluator.kt   # Reglas normativas SDM Bogotá
        │   └── presentation/
        │       ├── state/BogoRutaUiState.kt     # Estado reactivo unificado y pestañas
        │       ├── theme/BogoRutaTheme.kt       # Paleta Bogotá (Navy, Gold, SafeEmerald, AlertCrimson)
        │       ├── components/
        │       │   ├── BogoIcons.kt             # Iconografía vectorial multiplataforma
        │       │   └── BogotaVectorMap.kt       # Mapa vectorial interactivo con 6 capas
        │       └── features/
        │           ├── routes/RoutePlannerScreen.kt
        │           ├── opendata/OpenDataExplorerScreen.kt
        │           ├── vehicle/VehiclePicoYPlacaScreen.kt
        │           └── enginelab/BsreEngineLabScreen.kt
        ├── androidMain/kotlin/com/example/bogoruta/core/platform/Platform.android.kt
        ├── iosMain/kotlin/com/example/bogoruta/
        │   ├── MainViewController.kt
        │   └── core/platform/Platform.ios.kt
        └── commonTest/kotlin/com/example/bogoruta/
            ├── data/repository/BogotaMobilityRepositoryTest.kt
            └── domain/engine/
                ├── BsreRoutingEngineTest.kt
                └── PicoYPlacaEvaluatorTest.kt
```

---

## Principios de Organización

1. **Separación por Capas (`core`, `data`, `domain`, `presentation`):** el motor de ruteo (`domain/engine`) depende únicamente del contrato `BogotaMobilityRepository`, facilitando sustituir los datos locales por una API REST/Valhalla/GraphHopper en futuras fases sin modificar la lógica matemática ni la interfaz gráfica.
2. **Modularidad por Funcionalidad (`presentation/features/`):** cada pestaña principal (`routes`, `opendata`, `vehicle`, `enginelab`) vive en su propio paquete, preparada para escalar con ViewModels o pantallas secundarias independientes.
3. **Trazabilidad Reproducible (`scripts/etl/`):** el pipeline Python de ingesta y cálculo espacial sobre los 199.143 registros IPAT y 128 Cámaras Salvavidas está versionado en el mismo repositorio para regenerar `data/datasource/` cuando se actualicen los datos abiertos del Distrito.
