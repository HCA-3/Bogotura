"""
Capa 1 (ETL Geoespacial) — BogoRuta (Bogotá Smart Routing Engine)
Transforma los conjuntos de datos oficiales depurados de Bogotá D.C.
(IDECA, SDM, SIMUR, TransMilenio, IDU/IDRD, ANSV) en fuentes tipadas
multiplataforma para Kotlin Multiplatform (Android & iOS).
"""

import csv
import json
import math
import os
from collections import Counter, defaultdict

THESIS_DATA_DIR = r"c:\Users\dsant\Desktop\U CATOLICA\ING INDUSTRIAL\Trabajo de grado\Plantilla\Datos trabajo de grado\ruteo_bogota\bases_de_datos\datos_limpios"
OUT_DIR = r"C:\Users\dsant\Desktop\BogoRuta\shared\src\commonMain\kotlin\com\example\bogoruta\data\datasource"


def kt_str(val) -> str:
    if val is None:
        return '""'
    s = str(val).replace("\\", "\\\\").replace('"', '\\"').replace("\n", " ").replace("\r", " ").strip()
    return f'"{s}"'


def haversine_m(lat1, lon1, lat2, lon2):
    r = 6371000.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return r * 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))


def point_to_segment_dist_m(plat, plon, lat1, lon1, lat2, lon2):
    # Flat-earth projection around Bogotá (4.65 N) accurate to <1% over city edges
    cos_lat = math.cos(math.radians(4.65))
    kx = 111320.0 * cos_lat
    ky = 110540.0
    px, py = plon * kx, plat * ky
    x1, y1 = lon1 * kx, lat1 * ky
    x2, y2 = lon2 * kx, lat2 * ky
    dx, dy = x2 - x1, y2 - y1
    seg_len_sq = dx * dx + dy * dy
    if seg_len_sq < 1e-6:
        return math.hypot(px - x1, py - y1)
    t = max(0.0, min(1.0, ((px - x1) * dx + (py - y1) * dy) / seg_len_sq))
    proj_x = x1 + t * dx
    proj_y = y1 + t * dy
    return math.hypot(px - proj_x, py - proj_y)


def load_cameras():
    path = os.path.join(THESIS_DATA_DIR, "sdm_camaras_salvavidas_20261017_limpio.geojson")
    with open(path, encoding="utf-8") as f:
        gj = json.load(f)
    cams = []
    for feat in gj.get("features", []):
        p = feat.get("properties", {})
        coords = feat.get("geometry", {}).get("coordinates", [])
        if len(coords) < 2:
            continue
        lon, lat = float(coords[0]), float(coords[1])
        if not (4.40 <= lat <= 4.88 and -74.26 <= lon <= -73.98):
            continue
        speed = p.get("velocidad_fiscalizacion")
        try:
            speed_int = int(float(speed)) if speed is not None else 50
        except Exception:
            speed_int = 50
        cams.append({
            "id": p.get("id") or f"CAM-{p.get('objectid', len(cams)+1)}",
            "address": p.get("direccion_fotodeteccion") or "Corredor Bogotá",
            "corridor": p.get("corredor") or "Red Arterial",
            "locality": str(p.get("localidad") or "D.C."),
            "speed": speed_int,
            "type": p.get("tipo_fotodeteccion") or "Fijo",
            "infractions": p.get("infracciones") or "C29",
            "status": p.get("observaciones") or p.get("estado_punto") or "OPERATIVA",
            "lat": round(lat, 6),
            "lon": round(lon, 6),
        })
    return cams


def load_transmilenio():
    path = os.path.join(THESIS_DATA_DIR, "transmilenio_estaciones_troncales_20261017_limpio.geojson")
    with open(path, encoding="utf-8") as f:
        gj = json.load(f)
    stations = []
    for feat in gj.get("features", []):
        p = feat.get("properties", {})
        coords = feat.get("geometry", {}).get("coordinates", [])
        if len(coords) < 2:
            continue
        lon, lat = float(coords[0]), float(coords[1])
        if not (4.45 <= lat <= 4.85 and -74.25 <= lon <= -73.98):
            continue
        stations.append({
            "code": str(p.get("numero_estacion") or p.get("objectid") or len(stations) + 1),
            "name": p.get("nombre_estacion") or "Estación TM",
            "address": p.get("ubicacion_estacion") or "",
            "trunk": p.get("troncal_estacion") or "Troncal",
            "wagons": int(p.get("numero_vagones_estacion") or 1),
            "hasBike": bool(p.get("biciparqueadero_estacion") or int(p.get("capacidad_biciestacion_estacion") or 0) > 0),
            "bikeCap": int(p.get("capacidad_biciestacion_estacion") or 0),
            "lat": round(lat, 6),
            "lon": round(lon, 6),
        })
    return stations


def load_cgt_sensors():
    path = os.path.join(THESIS_DATA_DIR, "sdm_aforos_conteo_vehiculos_20261017_limpio.geojson")
    with open(path, encoding="utf-8") as f:
        gj = json.load(f)
    sensors = []
    for feat in gj.get("features", []):
        p = feat.get("properties", {})
        coords = feat.get("geometry", {}).get("coordinates", [])
        if len(coords) < 2:
            continue
        lon, lat = float(coords[0]), float(coords[1])
        sensors.append({
            "siteId": int(p.get("siteid") or p.get("fid") or len(sensors) + 1),
            "name": p.get("name") or "Sensor CGT",
            "address": p.get("address") or "",
            "locality": p.get("location") or "Bogotá D.C.",
            "lat": round(lat, 6),
            "lon": round(lon, 6),
        })
    return sensors


def load_ciclovia():
    path = os.path.join(THESIS_DATA_DIR, "idu_ciclovia_recreativa_20261017_limpio.geojson")
    with open(path, encoding="utf-8") as f:
        gj = json.load(f)
    corridors = []
    for feat in gj.get("features", []):
        p = feat.get("properties", {})
        geom = feat.get("geometry", {})
        gtype = geom.get("type")
        raw_coords = geom.get("coordinates", [])
        pts = []
        if gtype == "LineString":
            pts = raw_coords
        elif gtype == "MultiLineString":
            for part in raw_coords:
                pts.extend(part)
        # Downsample polyline for crisp fast rendering on mobile Canvas
        step = max(1, len(pts) // 18)
        sampled = [(round(float(c[1]), 5), round(float(c[0]), 5)) for c in pts[::step] if len(c) >= 2]
        if pts and len(pts[-1]) >= 2:
            last = (round(float(pts[-1][1]), 5), round(float(pts[-1][0]), 5))
            if not sampled or sampled[-1] != last:
                sampled.append(last)
        corridors.append({
            "id": p.get("identificador_del_tramo") or f"CIC-{len(corridors)+1}",
            "name": p.get("nombre_tramo") or "Tramo Ciclovía",
            "direction": p.get("dirección") or p.get("direccion") or "",
            "schedule": p.get("horario") or "7:00 a 14:00",
            "status": p.get("estado") or "Activa domingos y festivos",
            "pts": sampled,
        })
    return corridors


def load_ipat_crashes():
    path = os.path.join(THESIS_DATA_DIR, "sdm_historico_siniestros_viales_limpio.csv")
    cell_size = 0.0045  # ~500m spatial grid for Bogotá hotspots
    grid = defaultdict(lambda: {"total": 0, "injured": 0, "fatal": 0, "lat_sum": 0.0, "lon_sum": 0.0, "locs": Counter(), "addrs": Counter()})
    loc_stats = defaultdict(lambda: {"total": 0, "injured": 0, "fatal": 0})
    crash_points = []  # (lat, lon, severity_weight)
    total_rows = 0
    total_injured = 0
    total_fatal = 0

    with open(path, encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            total_rows += 1
            loc = (row.get("LOCALIDAD") or "SIN DATO").strip().title()
            grav = (row.get("GRAVEDAD") or "").upper()
            is_fatal = "MUERT" in grav
            is_injured = "HERID" in grav
            if is_fatal:
                total_fatal += 1
            if is_injured:
                total_injured += 1

            loc_stats[loc]["total"] += 1
            if is_injured:
                loc_stats[loc]["injured"] += 1
            if is_fatal:
                loc_stats[loc]["fatal"] += 1

            try:
                lat = float(row.get("LATITUD") or 0)
                lon = float(row.get("LONGITUD") or 0)
            except ValueError:
                continue
            if not (4.45 <= lat <= 4.84 and -74.24 <= lon <= -73.99):
                continue

            weight = 5.0 if is_fatal else (2.0 if is_injured else 1.0)
            crash_points.append((lat, lon, weight))

            gx = int(lon / cell_size)
            gy = int(lat / cell_size)
            bucket = grid[(gx, gy)]
            bucket["total"] += 1
            if is_injured:
                bucket["injured"] += 1
            if is_fatal:
                bucket["fatal"] += 1
            bucket["lat_sum"] += lat
            bucket["lon_sum"] += lon
            bucket["locs"][loc] += 1
            addr = (row.get("DIRECCION") or "").strip()
            if addr:
                # Simplify address to corridor name
                short_addr = addr.split(" 0")[0][:36]
                bucket["addrs"][short_addr] += 1

    # Rank hotspots by weighted severity score
    scored = []
    for key, b in grid.items():
        if b["total"] < 120:
            continue
        weighted = b["total"] + b["injured"] * 2.5 + b["fatal"] * 12.0
        scored.append((weighted, b))
    scored.sort(key=lambda x: x[0], reverse=True)
    top30 = scored[:30]
    max_w = top30[0][0] if top30 else 1.0

    hotspots = []
    for idx, (w, b) in enumerate(top30, start=1):
        lat_c = b["lat_sum"] / b["total"]
        lon_c = b["lon_sum"] / b["total"]
        top_loc = b["locs"].most_common(1)[0][0]
        top_addr = b["addrs"].most_common(1)[0][0] if b["addrs"] else f"Sector Crítico {top_loc}"
        hotspots.append({
            "id": f"HS-{idx:02d}",
            "name": top_addr.title(),
            "locality": top_loc,
            "total": b["total"],
            "injured": b["injured"],
            "fatal": b["fatal"],
            "risk": round(min(1.0, max(0.35, w / max_w)), 3),
            "lat": round(lat_c, 6),
            "lon": round(lon_c, 6),
        })

    # Locality stats sorted by total crashes
    loc_list = []
    for loc, st in sorted(loc_stats.items(), key=lambda x: x[1]["total"], reverse=True):
        if loc and loc.lower() not in ("sin dato", ""):
            loc_list.append({"locality": loc, **st})

    # Spatially bin crash_points for ultra-fast edge proximity calculation
    spatial_index = defaultdict(list)
    bin_deg = 0.01
    for lat, lon, w in crash_points:
        spatial_index[(int(lat / bin_deg), int(lon / bin_deg))].append((lat, lon, w))

    return {
        "totalRows": total_rows,
        "totalInjured": total_injured,
        "totalFatal": total_fatal,
        "hotspots": hotspots,
        "locStats": loc_list[:20],
        "spatialIndex": spatial_index,
        "binDeg": bin_deg,
    }


# 44 Real Bogotá intersections & landmarks (WGS84 verified)
BOGOTA_NODES = [
    ("portal_norte", "Portal Norte (Autonorte Cl 170)", "Portal Norte", "Usaquén", "Norte", 4.7546, -74.0460, "Portal Norte"),
    ("cl170_boyaca", "Av. Boyacá con Calle 170", "Boyacá Cl 170", "Suba", "Norte", 4.7568, -74.0630, "Portal Norte"),
    ("suba_portal", "Portal Suba (Av. Suba Cl 145)", "Portal Suba", "Suba", "Noroccidente", 4.7468, -74.0948, "Portal Suba"),
    ("usaquen_116", "Usaquén (Cra 7 con Calle 116)", "Usaquén Cra 7", "Usaquén", "Norte", 4.6948, -74.0315, "Pepe Sierra"),
    ("unicentro", "Unicentro (Cra 15 con Calle 127)", "Unicentro", "Usaquén", "Norte", 4.7021, -74.0412, "Calle 127"),
    ("autonorte_127", "Autopista Norte con Calle 127", "Autonorte Cl 127", "Usaquén", "Norte", 4.7058, -74.0522, "Calle 127"),
    ("boyaca_127", "Av. Boyacá con Calle 127", "Boyacá Cl 127", "Suba", "Norte", 4.7118, -74.0722, "Niza - Calle 127"),
    ("suba_127", "Av. Suba con Calle 127", "Suba Cl 127", "Suba", "Noroccidente", 4.7145, -74.0846, "Niza - Calle 127"),
    ("parque_93", "Parque 93 (Cra 11 con Calle 93)", "Parque 93", "Chapinero", "Norte", 4.6767, -74.0483, "Virrey"),
    ("autonorte_100", "Autopista Norte con Calle 100", "Autonorte Cl 100", "Usaquén", "Norte", 4.6858, -74.0566, "Calle 100"),
    ("suba_100", "Av. Suba con Calle 100", "Suba Cl 100", "Suba", "Norte", 4.6889, -74.0642, "Suba - Calle 100"),
    ("boyaca_80", "Titán Plaza (Av. Boyacá Cl 80)", "Titán Plaza", "Engativá", "Noroccidente", 4.6952, -74.0865, "Av. Boyacá"),
    ("portal_80", "Portal 80 (Av. Cali con Cl 80)", "Portal 80", "Engativá", "Noroccidente", 4.7096, -74.1105, "Portal de la 80"),
    ("calle72_7a", "Zona Financiera (Cl 72 con Cra 7)", "Calle 72 Cra 7", "Chapinero", "Centro-Norte", 4.6562, -74.0558, "Calle 72"),
    ("calle72_caracas", "Calle 72 con Av. Caracas (Obra Metro)", "Cl 72 Caracas", "Chapinero", "Centro-Norte", 4.6584, -74.0628, "Calle 72"),
    ("nqs_72", "Av. NQS (Cra 30) con Calle 72", "NQS Cl 72", "Barrios Unidos", "Centro-Norte", 4.6656, -74.0728, "Av. Chile"),
    ("av68_80", "Av. 68 con Calle 80 (Obra Troncal)", "Av. 68 Cl 80", "Engativá", "Noroccidente", 4.6838, -74.0790, "Avenida 68"),
    ("chapinero_alto", "Chapinero Alto (Circunvalar Cl 63)", "Chapinero Alto", "Chapinero", "Centro-Norte", 4.6445, -74.0555, "Calle 63"),
    ("el_campin", "Estadio El Campín (NQS Cl 53)", "El Campín", "Teusaquillo", "Centro", 4.6459, -74.0775, "Campín - UAN"),
    ("u_catolica", "Univ. Católica de Colombia (Cl 46)", "U. Católica", "Chapinero", "Centro", 4.6336, -74.0663, "Calle 45"),
    ("simon_bolivar", "Parque Simón Bolívar (Av. 68 Cl 63)", "Simón Bolívar", "Teusaquillo", "Occidente", 4.6582, -74.0938, "Movistar Arena"),
    ("aeropuerto", "Aeropuerto Int. El Dorado", "Aeropuerto", "Fontibón", "Occidente", 4.7016, -74.1469, "Portal Eldorado"),
    ("cali_26", "Av. Ciudad de Cali con Calle 26", "Cali Cl 26", "Fontibón", "Occidente", 4.6776, -74.1228, "Portal Eldorado"),
    ("boyaca_26", "Av. Boyacá con Calle 26", "Boyacá Cl 26", "Fontibón", "Occidente", 4.6675, -74.1095, "Normandía"),
    ("terminal_salitre", "Terminal de Transporte Salitre", "Terminal Salitre", "Fontibón", "Occidente", 4.6542, -74.1145, "El Tiempo - Maloka"),
    ("av68_26", "Av. 68 con Calle 26", "Av. 68 Cl 26", "Teusaquillo", "Occidente", 4.6552, -74.0992, "Salitre - El Greco"),
    ("corferias", "Corferias (Av. Esperanza Cra 37)", "Corferias", "Teusaquillo", "Centro", 4.6298, -74.0901, "Corferias"),
    ("fontibon_centro", "Fontibón Centro (Cra 100 Cl 17)", "Fontibón", "Fontibón", "Occidente", 4.6736, -74.1445, "Portal Eldorado"),
    ("cali_13", "Av. Ciudad de Cali con Calle 13", "Cali Cl 13", "Fontibón", "Occidente", 4.6498, -74.1380, "Banderas"),
    ("boyaca_13", "Av. Boyacá con Calle 13", "Boyacá Cl 13", "Kennedy", "Occidente", 4.6458, -74.1215, "Marsella"),
    ("centro_int", "Centro Internacional (Cra 7 Cl 26)", "Centro Int.", "Santa Fe", "Centro", 4.6147, -74.0695, "Museo Nacional"),
    ("plaza_bolivar", "Plaza de Bolívar (Centro Histórico)", "Plaza Bolívar", "La Candelaria", "Centro", 4.5981, -74.0760, "Museo del Oro"),
    ("nqs_26", "Av. NQS (Cra 30) con Calle 26", "NQS Cl 26", "Teusaquillo", "Centro", 4.6285, -74.0825, "CAD"),
    ("nqs_13", "Paloquemao (NQS con Calle 13)", "Paloquemao", "Los Mártires", "Centro", 4.6165, -74.0912, "Ricaurte"),
    ("av68_americas", "Av. 68 con Av. Américas", "Av. 68 Américas", "Puente Aranda", "Suroccidente", 4.6262, -74.1128, "Pradera"),
    ("banderas", "Glorieta Banderas (Américas Boyacá)", "Banderas", "Kennedy", "Suroccidente", 4.6313, -74.1455, "Banderas"),
    ("portal_americas", "Portal Américas (Av. Cali Sur)", "Portal Américas", "Kennedy", "Suroccidente", 4.6295, -74.1725, "Portal Américas"),
    ("primero_mayo_boyaca", "Av. Primero de Mayo con Boyacá", "1ro Mayo Boyacá", "Kennedy", "Suroccidente", 4.6190, -74.1355, "Banderas"),
    ("venecia_68", "Venecia (Autopista Sur con Av. 68)", "Venecia", "Tunjuelito", "Sur", 4.5955, -74.1275, "Venecia"),
    ("caracas_primero_mayo", "Av. Caracas con Primero de Mayo", "Caracas 1ro Mayo", "Antonio Nariño", "Sur", 4.5872, -74.0985, "Calle 22 Sur"),
    ("portal_sur", "Portal Sur (Autopista Sur)", "Portal Sur", "Bosa", "Sur", 4.5975, -74.1695, "Portal del Sur"),
    ("portal_tunal", "Portal Tunal (Av. Boyacá Sur)", "Portal Tunal", "Tunjuelito", "Sur", 4.5688, -74.1398, "Portal del Tunal"),
    ("portal_20_julio", "Portal 20 de Julio (Cra 10 Sur)", "20 de Julio", "San Cristóbal", "Sur", 4.5665, -74.0968, "Portal 20 de Julio"),
    ("bosa_centro", "Bosa Centro (Av. Cali Sur)", "Bosa Centro", "Bosa", "Suroccidente", 4.6122, -74.1858, "Portal del Sur"),
]

# Bidirectional corridor connections:
# (u, v, corridorName, hierarchy, lanes, speedLimit, baseVC, peakMult, slopePct_u_to_v, pci, cicloviaSun, roadWorkPmt, pmtCapFactor, nightLight, tollCop)
BOGOTA_EDGES = [
    # --- AUTOPISTA NORTE (Corredor Experimental 1 Tesis) ---
    ("portal_norte", "autonorte_127", "Autopista Norte", "ARTERIAL_PRINCIPAL", 4, 50, 0.56, 1.48, -0.4, 72, False, False, 1.0, 0.90, 0),
    ("autonorte_127", "autonorte_100", "Autopista Norte", "ARTERIAL_PRINCIPAL", 4, 50, 0.62, 1.52, -0.3, 70, False, False, 1.0, 0.92, 0),
    ("autonorte_100", "calle72_caracas", "Autopista Norte / Av. Caracas", "ARTERIAL_PRINCIPAL", 3, 50, 0.68, 1.55, 0.2, 54, False, True, 0.58, 0.85, 0),
    ("autonorte_100", "nqs_72", "Av. NQS (Conexión Calle 100)", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.42, -0.2, 74, False, False, 1.0, 0.90, 0),

    # --- CARRERA 7 / EJE ORIENTAL & CERROS ---
    ("portal_norte", "unicentro", "Av. Carrera 9 / Calle 147", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.44, 1.28, 1.2, 76, True, False, 1.0, 0.88, 0),
    ("unicentro", "usaquen_116", "Calle 127 / Carrera 7", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.48, 1.32, 2.5, 80, True, False, 1.0, 0.92, 0),
    ("usaquen_116", "parque_93", "Carrera 7 (Corredor Oriental)", "ARTERIAL_PRINCIPAL", 3, 50, 0.54, 1.40, 1.8, 78, True, False, 1.0, 0.94, 0),
    ("parque_93", "calle72_7a", "Carrera 7 / Carrera 11", "ARTERIAL_PRINCIPAL", 3, 50, 0.56, 1.44, 1.4, 75, True, False, 1.0, 0.95, 0),
    ("calle72_7a", "chapinero_alto", "Av. Circunvalar / Carrera 7 Alta", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.42, 1.25, 6.8, 82, False, False, 1.0, 0.86, 0),
    ("chapinero_alto", "u_catolica", "Carrera 7 / Calle 46", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.50, 1.35, -3.5, 76, True, False, 1.0, 0.90, 0),
    ("chapinero_alto", "centro_int", "Av. Circunvalar (Cerros Orientales)", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.40, 1.22, 5.5, 81, False, False, 1.0, 0.78, 0),
    ("u_catolica", "centro_int", "Carrera 7 / Av. Caracas Centro", "ARTERIAL_PRINCIPAL", 3, 50, 0.62, 1.45, 0.5, 58, True, True, 0.62, 0.88, 0),
    ("centro_int", "plaza_bolivar", "Carrera 7 / Carrera 10 Centro", "ARTERIAL_COMPLEMENTARIA", 2, 30, 0.58, 1.35, 1.2, 66, True, True, 0.72, 0.84, 0),

    # --- AVENIDA BOYACÁ (Corredor Experimental 2 Tesis) ---
    ("portal_norte", "cl170_boyaca", "Calle 170 (Conexión Norte)", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.52, 1.38, -0.5, 64, False, False, 1.0, 0.80, 0),
    ("cl170_boyaca", "boyaca_127", "Av. Boyacá Norte", "ARTERIAL_PRINCIPAL", 3, 50, 0.54, 1.45, -0.3, 74, True, False, 1.0, 0.88, 0),
    ("boyaca_127", "boyaca_80", "Av. Boyacá (Cl 127 - Cl 80)", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.48, -0.2, 72, True, False, 1.0, 0.90, 0),
    ("boyaca_80", "boyaca_26", "Av. Boyacá (Cl 80 - Cl 26)", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.50, -0.1, 70, True, False, 1.0, 0.90, 0),
    ("boyaca_26", "boyaca_13", "Av. Boyacá (Cl 26 - Cl 13)", "ARTERIAL_PRINCIPAL", 3, 50, 0.56, 1.46, 0.0, 68, True, False, 1.0, 0.86, 0),
    ("boyaca_13", "primero_mayo_boyaca", "Av. Boyacá (Cl 13 - 1ro de Mayo)", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.48, 0.2, 62, True, False, 1.0, 0.82, 0),
    ("primero_mayo_boyaca", "portal_tunal", "Av. Boyacá Sur", "ARTERIAL_PRINCIPAL", 3, 50, 0.52, 1.38, 0.6, 65, True, False, 1.0, 0.78, 0),

    # --- AVENIDA CIUDAD DE CALI (Corredor Experimental 3 Tesis) ---
    ("suba_portal", "portal_80", "Av. Ciudad de Cali Norte", "ARTERIAL_PRINCIPAL", 3, 50, 0.56, 1.46, -0.2, 60, False, False, 1.0, 0.80, 0),
    ("portal_80", "cali_26", "Av. Ciudad de Cali (Cl 80 - Cl 26)", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.48, -0.1, 56, False, True, 0.70, 0.82, 0),
    ("cali_26", "cali_13", "Av. Ciudad de Cali (Cl 26 - Cl 13)", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.50, 0.0, 48, False, True, 0.62, 0.78, 0),
    ("cali_13", "portal_americas", "Av. Ciudad de Cali (Obra Troncal)", "ARTERIAL_PRINCIPAL", 3, 50, 0.64, 1.54, 0.1, 44, False, True, 0.56, 0.76, 0),
    ("portal_americas", "bosa_centro", "Av. Ciudad de Cali Sur", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.60, 1.48, 0.2, 46, False, True, 0.65, 0.72, 0),

    # --- AVENIDA SUBA & CONECTORES NOROCCIDENTE ---
    ("cl170_boyaca", "suba_portal", "Av. Suba / Calle 170 Occidente", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.54, 1.40, 0.8, 66, False, False, 1.0, 0.82, 0),
    ("suba_portal", "suba_127", "Av. Suba", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.48, -0.4, 68, False, False, 1.0, 0.85, 0),
    ("suba_127", "suba_100", "Av. Suba (Cl 127 - Cl 100)", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.44, -0.3, 72, False, False, 1.0, 0.88, 0),
    ("suba_100", "av68_80", "Av. Suba / Av. 68 (Obra Troncal)", "ARTERIAL_PRINCIPAL", 3, 50, 0.65, 1.52, -0.2, 50, False, True, 0.58, 0.84, 0),
    ("suba_100", "autonorte_100", "Calle 100 (Conexión Suba - Autonorte)", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.46, 0.3, 76, False, False, 1.0, 0.92, 0),

    # --- CORREDORES TRANSVERSALES NORTE (Cl 127, Cl 100, Cl 80, Cl 72) ---
    ("unicentro", "autonorte_127", "Calle 127", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.50, 1.35, -0.5, 82, False, False, 1.0, 0.94, 0),
    ("autonorte_127", "boyaca_127", "Calle 127 (Autonorte - Boyacá)", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.52, 1.36, -0.4, 78, False, False, 1.0, 0.90, 0),
    ("boyaca_127", "suba_127", "Calle 127 Occidente", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.48, 1.30, -0.2, 74, False, False, 1.0, 0.86, 0),
    ("parque_93", "autonorte_100", "Calle 100 / Cra 15", "ARTERIAL_PRINCIPAL", 3, 50, 0.55, 1.42, -0.6, 80, False, False, 1.0, 0.95, 0),
    ("calle72_7a", "calle72_caracas", "Calle 72 (Obra Intercambiador Metro)", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.68, 1.52, -0.4, 48, False, True, 0.52, 0.88, 0),
    ("calle72_caracas", "nqs_72", "Calle 72 (Caracas - NQS)", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.56, 1.40, -0.3, 66, False, False, 1.0, 0.90, 0),
    ("nqs_72", "av68_80", "Calle 80 / Carrera 30", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.44, -0.2, 68, False, False, 1.0, 0.88, 0),
    ("av68_80", "boyaca_80", "Calle 80 (Av. 68 - Boyacá)", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.45, -0.1, 72, False, False, 1.0, 0.88, 0),
    ("boyaca_80", "portal_80", "Calle 80 (Boyacá - Portal 80)", "ARTERIAL_PRINCIPAL", 3, 50, 0.56, 1.44, -0.1, 70, False, False, 1.0, 0.86, 0),

    # --- AV. CARACAS, NQS (CRA 30) & AV. 68 ---
    ("calle72_caracas", "u_catolica", "Av. Caracas (Obra Metro L1)", "ARTERIAL_PRINCIPAL", 2, 40, 0.72, 1.58, 0.1, 45, False, True, 0.50, 0.82, 0),
    ("nqs_72", "el_campin", "Av. NQS (Carrera 30)", "ARTERIAL_PRINCIPAL", 4, 50, 0.56, 1.44, 0.0, 76, False, False, 1.0, 0.92, 0),
    ("el_campin", "u_catolica", "Calle 53 / Calle 45", "INTERMEDIA", 2, 40, 0.48, 1.32, 0.8, 72, False, False, 1.0, 0.88, 0),
    ("el_campin", "nqs_26", "Av. NQS (El Campín - Calle 26)", "ARTERIAL_PRINCIPAL", 4, 50, 0.58, 1.45, 0.1, 75, False, False, 1.0, 0.90, 0),
    ("el_campin", "simon_bolivar", "Calle 63 / Calle 53 (Parque Simón Bolívar)", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.44, 1.28, -0.3, 84, False, False, 1.0, 0.90, 0),
    ("av68_80", "simon_bolivar", "Av. 68 (Obra Troncal IDU)", "ARTERIAL_PRINCIPAL", 2, 40, 0.68, 1.56, 0.0, 46, False, True, 0.54, 0.82, 0),
    ("simon_bolivar", "av68_26", "Av. 68 (Obra Troncal IDU)", "ARTERIAL_PRINCIPAL", 2, 40, 0.66, 1.54, 0.0, 48, False, True, 0.55, 0.84, 0),
    ("av68_26", "av68_americas", "Av. 68 (Cl 26 - Américas Obra IDU)", "ARTERIAL_PRINCIPAL", 2, 40, 0.68, 1.56, 0.1, 46, False, True, 0.54, 0.82, 0),
    ("av68_americas", "venecia_68", "Av. 68 Sur (Obra Troncal)", "ARTERIAL_PRINCIPAL", 2, 40, 0.64, 1.50, 0.2, 50, False, True, 0.58, 0.78, 0),

    # --- CALLE 26 (AV. EL DORADO) & CONECTORES AEROPUERTO / SALITRE ---
    ("aeropuerto", "cali_26", "Av. El Dorado (Calle 26)", "ARTERIAL_PRINCIPAL", 4, 50, 0.42, 1.26, 0.1, 90, False, False, 1.0, 0.96, 0),
    ("aeropuerto", "fontibon_centro", "Av. Mutis / Calle 17 Fontibón", "INTERMEDIA", 2, 40, 0.52, 1.38, 0.0, 56, False, False, 1.0, 0.78, 0),
    ("cali_26", "boyaca_26", "Av. El Dorado (Calle 26)", "ARTERIAL_PRINCIPAL", 4, 50, 0.46, 1.30, 0.1, 88, True, False, 1.0, 0.95, 0),
    ("boyaca_26", "av68_26", "Av. El Dorado (Calle 26)", "ARTERIAL_PRINCIPAL", 4, 50, 0.48, 1.32, 0.1, 88, True, False, 1.0, 0.95, 0),
    ("boyaca_26", "terminal_salitre", "Av. Boyacá / Av. Esperanza Salitre", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.46, 1.30, 0.0, 82, False, False, 1.0, 0.90, 0),
    ("terminal_salitre", "av68_26", "Av. La Esperanza (Salitre - Av. 68)", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.48, 1.32, 0.1, 84, False, False, 1.0, 0.92, 0),
    ("terminal_salitre", "boyaca_13", "Av. Boyacá / Av. Ferrocarril", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.52, 1.36, 0.0, 74, False, False, 1.0, 0.85, 0),
    ("av68_26", "corferias", "Av. La Esperanza / Calle 26", "ARTERIAL_PRINCIPAL", 3, 50, 0.50, 1.35, 0.2, 85, True, False, 1.0, 0.94, 0),
    ("corferias", "nqs_26", "Av. El Dorado / Av. Esperanza", "ARTERIAL_PRINCIPAL", 3, 50, 0.52, 1.36, 0.2, 84, True, False, 1.0, 0.94, 0),
    ("nqs_26", "centro_int", "Calle 26 (NQS - Centro Int.)", "ARTERIAL_PRINCIPAL", 3, 50, 0.54, 1.40, 0.6, 82, True, False, 1.0, 0.92, 0),
    ("simon_bolivar", "boyaca_26", "Av. Calle 53 / Av. Rojas", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.45, 1.28, -0.1, 82, False, False, 1.0, 0.90, 0),

    # --- CALLE 13, AMÉRICAS & SUROCCIDENTE ---
    ("fontibon_centro", "cali_13", "Calle 13 (Av. Centenario)", "ARTERIAL_PRINCIPAL", 3, 50, 0.68, 1.58, 0.0, 42, False, False, 1.0, 0.74, 0),
    ("cali_13", "boyaca_13", "Calle 13 (Av. Centenario)", "ARTERIAL_PRINCIPAL", 3, 50, 0.66, 1.56, 0.1, 44, False, False, 1.0, 0.76, 0),
    ("boyaca_13", "av68_americas", "Av. Américas / Calle 13", "ARTERIAL_PRINCIPAL", 3, 50, 0.58, 1.46, 0.1, 66, False, False, 1.0, 0.84, 0),
    ("av68_americas", "nqs_13", "Av. Américas / Calle 13", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.48, 0.2, 64, False, False, 1.0, 0.84, 0),
    ("nqs_26", "nqs_13", "Av. NQS (Cl 26 - Paloquemao)", "ARTERIAL_PRINCIPAL", 4, 50, 0.58, 1.45, 0.0, 74, False, False, 1.0, 0.88, 0),
    ("nqs_13", "plaza_bolivar", "Calle 13 / Av. Jiménez", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.60, 1.42, 0.8, 62, False, False, 1.0, 0.82, 0),
    ("av68_americas", "banderas", "Av. de las Américas", "ARTERIAL_PRINCIPAL", 3, 50, 0.60, 1.48, -0.1, 68, False, False, 1.0, 0.86, 0),
    ("banderas", "portal_americas", "Av. Ciudad de Villavicencio / Américas", "ARTERIAL_PRINCIPAL", 3, 50, 0.62, 1.50, -0.1, 58, False, False, 1.0, 0.82, 0),
    ("banderas", "primero_mayo_boyaca", "Av. Boyacá / Kennedy Central", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.58, 1.44, 0.1, 62, False, False, 1.0, 0.80, 0),
    ("cali_13", "banderas", "Av. Guayacanes (Nuevo Corredor)", "ARTERIAL_PRINCIPAL", 3, 50, 0.42, 1.24, 0.0, 92, False, False, 1.0, 0.92, 0),

    # --- SUR (AUTOPISTA SUR, PRIMERO DE MAYO, CARACAS SUR, 20 DE JULIO) ---
    ("nqs_13", "venecia_68", "Av. NQS / Autopista Sur", "ARTERIAL_PRINCIPAL", 3, 50, 0.64, 1.52, 0.0, 62, False, False, 1.0, 0.82, 0),
    ("venecia_68", "portal_sur", "Autopista Sur", "ARTERIAL_PRINCIPAL", 3, 50, 0.68, 1.56, 0.0, 56, False, False, 1.0, 0.80, 0),
    ("portal_sur", "bosa_centro", "Av. Bosa / Autopista Sur", "ARTERIAL_COMPLEMENTARIA", 2, 50, 0.62, 1.48, 0.0, 52, False, False, 1.0, 0.76, 0),
    ("primero_mayo_boyaca", "venecia_68", "Av. Primero de Mayo (Obra Metro L1)", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.66, 1.52, 0.2, 46, False, True, 0.56, 0.78, 0),
    ("venecia_68", "caracas_primero_mayo", "Av. Primero de Mayo (Obra Metro L1)", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.66, 1.52, 0.4, 48, False, True, 0.58, 0.80, 0),
    ("caracas_primero_mayo", "plaza_bolivar", "Av. Caracas / Carrera 10 Sur-Centro", "ARTERIAL_PRINCIPAL", 2, 40, 0.64, 1.48, 0.6, 52, False, True, 0.60, 0.80, 0),
    ("caracas_primero_mayo", "portal_20_julio", "Carrera 10 Sur", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.54, 1.38, 1.8, 66, False, False, 1.0, 0.80, 0),
    ("venecia_68", "portal_tunal", "Av. Boyacá / Carrera 24 Sur", "ARTERIAL_COMPLEMENTARIA", 3, 50, 0.52, 1.36, 0.5, 68, False, False, 1.0, 0.80, 0),
    ("portal_tunal", "portal_20_julio", "Av. Villavicencio / Calle 44 Sur", "ARTERIAL_COMPLEMENTARIA", 2, 40, 0.50, 1.34, 2.2, 64, False, False, 1.0, 0.76, 0),
    ("portal_tunal", "portal_sur", "Av. Ciudad de Villavicencio Sur", "ARTERIAL_PRINCIPAL", 3, 50, 0.56, 1.42, -0.4, 62, False, False, 1.0, 0.78, 0),
]

ROAD_WORKS_PMT = [
    ("PMT-01", "Intercambiador Calle 72 — Metro L1", "Calle 72 / Av. Caracas", "Empresa Metro de Bogotá", "Crítico", 0.48, "Cierre parcial y desvíos por construcción del paso deprimido y viaducto de la Primera Línea del Metro.", 4.6584, -74.0628),
    ("PMT-02", "Viaducto Av. Caracas (Cl 26 - Cl 72)", "Av. Caracas", "Empresa Metro de Bogotá", "Crítico", 0.50, "Reducción a un carril mixto por frentes de cimentación del viaducto elevado.", 4.6395, -74.0668),
    ("PMT-03", "Troncal Alimentadora Av. 68 (Tramo Norte)", "Avenida 68 (Cl 63 - Cl 80)", "IDU", "Alto", 0.46, "Intervención de calzadas mixtas y carriles exclusivos TransMilenio.", 4.6710, -74.0865),
    ("PMT-04", "Troncal Alimentadora Av. 68 (Tramo Centro-Sur)", "Avenida 68 (Cl 26 - Venecia)", "IDU", "Alto", 0.45, "Rehabilitación estructural, puentes vehiculares y estaciones troncales.", 4.6140, -74.1195),
    ("PMT-05", "Troncal Av. Ciudad de Cali (Américas - Cl 13)", "Av. Ciudad de Cali", "IDU", "Alto", 0.42, "Ampliación de calzadas y conexión con la Primera Línea del Metro.", 4.6390, -74.1550),
    ("PMT-06", "Viaducto Av. Primero de Mayo — Metro L1", "Av. Primero de Mayo", "Empresa Metro de Bogotá", "Crítico", 0.44, "Pilotes y vigas cabezales entre Av. Boyacá y Av. Caracas.", 4.6025, -74.1160),
    ("PMT-07", "Av. Caracas Sur — Demolición Estaciones", "Av. Caracas Sur", "Empresa Metro de Bogotá", "Alto", 0.40, "Adecuación de corredor troncal y desvíos hacia Carrera 10.", 4.5910, -74.0920),
    ("PMT-08", "Estación Central Calle 26 / Carrera 13", "Centro Internacional", "Empresa Metro / IDU", "Moderado", 0.28, "Manejo de tránsito en zona de integración troncal y peatonal.", 4.6147, -74.0695),
]


def compute_edge_metrics(u_node, v_node, cams, ipat_index, bin_deg):
    lat1, lon1 = u_node[5], u_node[6]
    lat2, lon2 = v_node[5], v_node[6]
    raw_dist = haversine_m(lat1, lon1, lat2, lon2)
    length_m = round(raw_dist * 1.12, 1)  # Urban corridor curvature factor

    # Count real SDM Cámaras Salvavidas within 380m of the corridor segment
    cam_count = 0
    min_cam_speed = 50
    for c in cams:
        d = point_to_segment_dist_m(c["lat"], c["lon"], lat1, lon1, lat2, lon2)
        if d <= 380.0:
            cam_count += 1
            if c["speed"] < min_cam_speed:
                min_cam_speed = c["speed"]

    # Aggregate real IPAT crashes within 350m of the corridor segment
    min_lat = min(lat1, lat2) - 0.005
    max_lat = max(lat1, lat2) + 0.005
    min_lon = min(lon1, lon2) - 0.005
    max_lon = max(lon1, lon2) + 0.005

    b_lat_min, b_lat_max = int(min_lat / bin_deg), int(max_lat / bin_deg)
    b_lon_min, b_lon_max = int(min_lon / bin_deg), int(max_lon / bin_deg)

    crash_count = 0
    weighted_risk = 0.0
    for bx in range(b_lat_min, b_lat_max + 1):
        for by in range(b_lon_min, b_lon_max + 1):
            for plat, plon, w in ipat_index.get((bx, by), ()):
                if point_to_segment_dist_m(plat, plon, lat1, lon1, lat2, lon2) <= 350.0:
                    crash_count += 1
                    weighted_risk += w

    # Normalize risk density per km
    km = max(0.5, length_m / 1000.0)
    risk_per_km = weighted_risk / km
    return length_m, cam_count, min_cam_speed, crash_count, risk_per_km


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    print("Cargando capas limpias oficiales de Bogotá D.C....")
    cams = load_cameras()
    stations = load_transmilenio()
    sensors = load_cgt_sensors()
    ciclovia = load_ciclovia()
    ipat = load_ipat_crashes()

    print(f"  Cámaras Salvavidas SDM: {len(cams)}")
    print(f"  Estaciones TransMilenio: {len(stations)}")
    print(f"  Sensores CGT Aforos: {len(sensors)}")
    print(f"  Corredores Ciclovía IDRD: {len(ciclovia)}")
    print(f"  Registros IPAT procesados: {ipat['totalRows']} (Heridos: {ipat['totalInjured']}, Fatales: {ipat['totalFatal']})")
    print(f"  Hotspots IPAT extraídos: {len(ipat['hotspots'])}")

    # 1. Generate BogotaOpenDataCatalog.kt
    cat_lines = [
        "package com.example.bogoruta.data.datasource",
        "",
        "import com.example.bogoruta.domain.model.*",
        "",
        "/**",
        " * Catálogo oficial depurado de datos abiertos de Bogotá D.C.",
        " * Generado automáticamente por tools/etl_bogota_data.py a partir de las bases limpias del trabajo de grado.",
        " */",
        "object BogotaOpenDataCatalog {",
        f"    const val TOTAL_IPAT_RECORDS: Int = {ipat['totalRows']}",
        f"    const val TOTAL_IPAT_INJURED: Int = {ipat['totalInjured']}",
        f"    const val TOTAL_IPAT_FATAL: Int = {ipat['totalFatal']}",
        "    const val TOTAL_VERIFIED_DATASETS: Int = 19",
        "    const val TOTAL_ROUTING_VARIABLES: Int = 45",
        "",
        "    val speedCameras: List<SpeedCamera> = listOf(",
    ]
    for c in cams:
        cat_lines.append(
            f"        SpeedCamera({kt_str(c['id'])}, {kt_str(c['address'])}, {kt_str(c['corridor'])}, "
            f"{kt_str(c['locality'])}, {c['speed']}, {kt_str(c['type'])}, {kt_str(c['infractions'])}, "
            f"{kt_str(c['status'])}, GeoPoint({c['lat']}, {c['lon']})),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val transitStations: List<TransitStation> = listOf(")
    for s in stations:
        cat_lines.append(
            f"        TransitStation({kt_str(s['code'])}, {kt_str(s['name'])}, {kt_str(s['address'])}, "
            f"{kt_str(s['trunk'])}, {s['wagons']}, {str(s['hasBike']).lower()}, {s['bikeCap']}, "
            f"GeoPoint({s['lat']}, {s['lon']})),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val trafficSensors: List<TrafficSensor> = listOf(")
    for s in sensors:
        cat_lines.append(
            f"        TrafficSensor({s['siteId']}, {kt_str(s['name'])}, {kt_str(s['address'])}, "
            f"{kt_str(s['locality'])}, GeoPoint({s['lat']}, {s['lon']})),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val crashHotspots: List<CrashHotspot> = listOf(")
    for h in ipat["hotspots"]:
        cat_lines.append(
            f"        CrashHotspot({kt_str(h['id'])}, {kt_str(h['name'])}, {kt_str(h['locality'])}, "
            f"{h['total']}, {h['injured']}, {h['fatal']}, {h['risk']}, GeoPoint({h['lat']}, {h['lon']})),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val localityCrashStats: List<LocalityCrashStat> = listOf(")
    for ls in ipat["locStats"]:
        cat_lines.append(
            f"        LocalityCrashStat({kt_str(ls['locality'])}, {ls['total']}, {ls['injured']}, {ls['fatal']}),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val cicloviaCorridors: List<CicloviaCorridor> = listOf(")
    for cc in ciclovia:
        pts_str = ", ".join(f"GeoPoint({lat}, {lon})" for lat, lon in cc["pts"])
        cat_lines.append(
            f"        CicloviaCorridor({kt_str(cc['id'])}, {kt_str(cc['name'])}, {kt_str(cc['direction'])}, "
            f"{kt_str(cc['schedule'])}, {kt_str(cc['status'])}, listOf({pts_str})),"
        )
    cat_lines.append("    )")
    cat_lines.append("")

    cat_lines.append("    val roadWorksPmt: List<RoadWorkPmt> = listOf(")
    for rw in ROAD_WORKS_PMT:
        cat_lines.append(
            f"        RoadWorkPmt({kt_str(rw[0])}, {kt_str(rw[1])}, {kt_str(rw[2])}, {kt_str(rw[3])}, "
            f"{kt_str(rw[4])}, {rw[5]}, {kt_str(rw[6])}, GeoPoint({rw[7]}, {rw[8]})),"
        )
    cat_lines.append("    )")
    cat_lines.append("}")

    cat_path = os.path.join(OUT_DIR, "BogotaOpenDataCatalog.kt")
    with open(cat_path, "w", encoding="utf-8") as f:
        f.write("\n".join(cat_lines) + "\n")
    print(f"Generado: {cat_path}")

    # 2. Compute real spatial metrics for every Bogotá Road Network Edge
    node_map = {n[0]: n for n in BOGOTA_NODES}
    computed_edges = []
    max_risk_per_km = 1.0
    for edge in BOGOTA_EDGES:
        u_node = node_map[edge[0]]
        v_node = node_map[edge[1]]
        length_m, cam_count, cam_speed, crash_count, risk_per_km = compute_edge_metrics(
            u_node, v_node, cams, ipat["spatialIndex"], ipat["binDeg"]
        )
        if risk_per_km > max_risk_per_km:
            max_risk_per_km = risk_per_km
        computed_edges.append((edge, length_m, cam_count, cam_speed, crash_count, risk_per_km))

    net_lines = [
        "package com.example.bogoruta.data.datasource",
        "",
        "import com.example.bogoruta.domain.model.*",
        "",
        "/**",
        " * Grafo dirigido de la red arterial y conectores de Bogotá D.C.",
        " * Cada arco incorpora conteo real de Cámaras Salvavidas SDM y riesgo de siniestralidad",
        " * normalizado S_riesgo [0..1] calculado espacialmente sobre los 199.143 registros IPAT.",
        " */",
        "object BogotaRoadNetworkData {",
        "    val nodes: List<RoadNode> = listOf(",
    ]
    for n in BOGOTA_NODES:
        net_lines.append(
            f"        RoadNode({kt_str(n[0])}, {kt_str(n[1])}, {kt_str(n[2])}, {kt_str(n[3])}, "
            f"{kt_str(n[4])}, GeoPoint({n[5]}, {n[6]}), true, {kt_str(n[7])}),"
        )
    net_lines.append("    )")
    net_lines.append("")
    net_lines.append("    val nodesById: Map<String, RoadNode> = nodes.associateBy { it.id }")
    net_lines.append("")
    net_lines.append("    val segments: List<RoadSegment> = listOf(")

    seg_idx = 1
    for (edge, length_m, cam_count, cam_speed, crash_count, risk_per_km) in computed_edges:
        (u, v, cname, hier, lanes, spd, base_vc, peak_m, slope, pci, ciclovia_sun, pmt, pmt_fac, night_l, toll) = edge
        s_riesgo = round(min(1.0, max(0.08, (risk_per_km / max_risk_per_km) ** 0.75)), 3)
        base_cap = lanes * 1650
        # Forward direction (u -> v)
        net_lines.append(
            f"        RoadSegment(\"SEG-{seg_idx:03d}A\", {kt_str(u)}, {kt_str(v)}, {kt_str(cname)}, "
            f"RoadHierarchy.{hier}, {length_m}, {lanes}, {spd}, {base_cap}, {base_vc}, {peak_m}, "
            f"{slope}, {pci}, {s_riesgo}, {crash_count}, {cam_count}, {cam_speed}, "
            f"{str(ciclovia_sun).lower()}, {str(pmt).lower()}, {pmt_fac}, {night_l}, {toll}),"
        )
        # Reverse direction (v -> u) with inverted slope
        rev_slope = round(-slope, 2)
        net_lines.append(
            f"        RoadSegment(\"SEG-{seg_idx:03d}B\", {kt_str(v)}, {kt_str(u)}, {kt_str(cname)}, "
            f"RoadHierarchy.{hier}, {length_m}, {lanes}, {spd}, {base_cap}, {base_vc}, {peak_m}, "
            f"{rev_slope}, {pci}, {s_riesgo}, {crash_count}, {cam_count}, {cam_speed}, "
            f"{str(ciclovia_sun).lower()}, {str(pmt).lower()}, {pmt_fac}, {night_l}, {toll}),"
        )
        seg_idx += 1

    net_lines.append("    )")
    net_lines.append("}")

    net_path = os.path.join(OUT_DIR, "BogotaRoadNetworkData.kt")
    with open(net_path, "w", encoding="utf-8") as f:
        f.write("\n".join(net_lines) + "\n")
    print(f"Generado: {net_path} ({len(BOGOTA_NODES)} nodos, {(seg_idx - 1) * 2} arcos dirigidos)")


if __name__ == "__main__":
    main()
