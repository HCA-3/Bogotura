# BogoRuta — Motor de Ruteo Inteligente Multicriterio para Bogotá D.C.

Aplicación **Kotlin Multiplatform (Android & iOS)** con interfaz **Compose Multiplatform (Material 3)** que materializa el **Bogotá Smart Routing Engine (BSRE)** formulado en el trabajo de grado de Ingeniería Industrial (Universidad Católica de Colombia).

---

## Fundamento Matemático (BSRE)

A diferencia de los navegadores tradicionales que optimizan únicamente el tiempo de viaje, **BogoRuta** minimiza una función de costo generalizado multicriterio sobre la red vial dirigida de Bogotá D.C.:

$$C(e, t, v) = w_t \cdot T(e, t) + w_d \cdot D(e) + w_{seg} \cdot S_{riesgo}(e) + w_{pav} \cdot P_{deterioro}(e) + w_{cam} \cdot C_{camara}(e, v) + w_{eco} \cdot E_{consumo}(e, v) + R_{pyp}(e, t, v)$$

* **Curva BPR de congestión urbana:** $T(e, t) = T_0 \cdot [1 + 0.15 \cdot (V / C_{eff})^4]$, incorporando reducción de capacidad por frentes de obra PMT (Primera Línea del Metro e IDU).
* **5 perfiles de navegación + modo convencional de comparación:**
  1. **BSRE Equilibrada**
  2. **Ruta Segura (Safe Routing)** — prioriza corredores iluminados y minimiza exposición a zonas IPAT/ANSV.
  3. **Protección Mecánica (Pavimento ICP)** — evita tramos deteriorados y obras severas.
  4. **Cero Infracciones** — alerta y minimiza pasos por Cámaras Salvavidas SDM.
  5. **Eco / Vehículo Eléctrico** — modela consumo energético (L o kWh), regeneración en pendientes y emisiones de CO₂.

---

## Datos Abiertos Oficiales Integrados (Capa ETL)

Generados mediante [`scripts/etl/etl_bogota_data.py`](./scripts/etl/etl_bogota_data.py) a partir de las 19 bases oficiales verificadas y depuradas (ver arquitectura completa en [`docs/arquitectura_bsre.md`](./docs/arquitectura_bsre.md)):

| Capa Geoespacial | Fuente Oficial | Registros Integrados |
| :--- | :--- | :---: |
| **Siniestralidad Vial Histórica (IPAT)** | Secretaría Distrital de Movilidad (SDM) | **199.143** (30 hotspots + 20 localidades) |
| **Cámaras Salvavidas (Fotodetección)** | SDM / SIMUR | **128** puntos georreferenciados |
| **Estaciones Troncales TransMilenio** | TransMilenio S.A. (GIS) | **152** estaciones (Park & Ride) |
| **Sensores de Aforo Vehicular** | Centro de Gestión de Tránsito (CGT) | **20** estaciones sensorizadas |
| **Ciclovía Recreativa (Domingos 7–14h)** | IDRD / IDU | **16** corredores (127 km) |
| **Frentes de Obra PMT** | Empresa Metro de Bogotá / IDU | **8** zonas críticas activas |
| **Grafo Vial Arterial de Bogotá** | IDECA POT + OpenStreetMap | **44** nodos / **158** arcos dirigidos |

---

## Módulos de la Aplicación (v2.0)

1. **Rutas:** Mapa híbrido (**OpenStreetMap callejero real HTTPS via OSMDroid** + respaldo **Vectorial Offline** en 1 toque), 6 capas activables, favoritos de un toque, simulador horario, **Modo Conducción Activa** y **reportes ciudadanos** con recálculo BSRE.
2. **Flota (CVRPTW):** Coordinador multi-vehículo con capacidad 2D (**peso kg + volumen m³**), **ventanas horarias** de cargue/descargue, **costos operativos en COP**, bloqueo por Pico y Placa y visualización de todas las rutas de flota en colores distintos sobre el mapa.
3. **Datos:** Observatorio interactivo y buscador sobre las 128 Cámaras Salvavidas, top localidades y hotspots IPAT, 152 estaciones de TransMilenio, obras PMT, Ciclovía y sensores CGT.
4. **Vehículo:** Placa interactiva colombiana, calculadora normativa de **Pico y Placa Bogotá**, **Modo Privacidad (Ley 1581)** y modelo energético por tipo de vehículo.
5. **Motor BSRE:** Formulación matemática interactiva con sliders en vivo para los pesos $w_i$, benchmark experimental de los 4 corredores críticos y **Panel de Auditoría de Seguridad (OWASP MASVS)**.

> Documentación detallada en Word y PDF disponible en [`documentacion/`](./documentacion/) y [`requisitos/`](./requisitos/).

---

## Compilación y Pruebas

```bash
# Ejecutar pruebas unitarias del motor BSRE y Pico y Placa
./gradlew :shared:testAndroidHostTest

# Compilar APK Debug para Android
./gradlew :androidApp:assembleDebug
```
