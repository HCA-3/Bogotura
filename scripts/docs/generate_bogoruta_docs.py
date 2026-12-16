"""
Generador oficial de documentación técnica integral y manuales de uso para BogoRuta.
Produce:
  - documentacion/BogoRuta_Documentacion_Completa_y_Manuales.docx
  - documentacion/BogoRuta_Documentacion_Completa_y_Manuales.pdf
  - documentacion/imagenes/*.png (diagramas técnicos y gráficas basadas en datos reales SDM)
"""

import os
import subprocess
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import matplotlib.patches as patches
import numpy as np
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn

REPO_DIR = r"C:\Users\dsant\Desktop\BogoRuta"
DOC_DIR = os.path.join(REPO_DIR, "documentacion")
IMG_DIR = os.path.join(DOC_DIR, "imagenes")
DOCX_PATH = os.path.join(DOC_DIR, "BogoRuta_Documentacion_Completa_y_Manuales.docx")
PDF_PATH = os.path.join(DOC_DIR, "BogoRuta_Documentacion_Completa_y_Manuales.pdf")

# Paleta corporativa BogoRuta
HEX_NAVY = "0A1D37"
HEX_NAVY_LIGHT = "143159"
HEX_GOLD = "F5A623"
HEX_GOLD_SOFT = "FFF6E0"
HEX_EMERALD = "0E9F6E"
HEX_EMERALD_SOFT = "E8F8F1"
HEX_CRIMSON = "DC2626"
HEX_BG_LIGHT = "F3F6FB"
HEX_ZEBRA = "F8FAFC"
HEX_BORDER = "CBD5E1"

RGB_NAVY = RGBColor(10, 29, 55)
RGB_NAVY_LIGHT = RGBColor(20, 49, 89)
RGB_GOLD_DARK = RGBColor(180, 105, 14)
RGB_EMERALD = RGBColor(14, 159, 110)
RGB_CRIMSON = RGBColor(220, 38, 38)
RGB_TEXT = RGBColor(15, 23, 42)
RGB_MUTED = RGBColor(71, 85, 105)


def generate_diagrams():
    os.makedirs(IMG_DIR, exist_ok=True)

    # ------------------------------------------------------------------
    # FIGURA 1: Arquitectura Clean Architecture + MVVM + UDF + DI
    # ------------------------------------------------------------------
    fig, ax = plt.subplots(figsize=(9.2, 5.2), dpi=220)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 6.2)
    ax.axis("off")
    fig.patch.set_facecolor("#FFFFFF")

    ax.text(5.0, 5.9, "Arquitectura Clean Architecture + MVVM + UDF — BogoRuta v3.1 (KMP)",
            ha="center", va="center", fontsize=12.5, fontweight="bold", color="#0A1D37")

    boxes = [
        (0.5, 4.35, 9.0, 1.15, "#0A1D37", "#FFFFFF",
         "CAPA DE PRESENTACIÓN (Compose Multiplatform · Android & iOS · 5 Pestañas + Onboarding + Ajustes)",
         "App.kt  |  RoutePlanner (OSRM + Nominatim + GPS continuo)  |  Fleet (CVRPTW + Filtro)  |  OpenData  |  Vehículo  |  Motor\n"
         "HybridBogotaMap (OSM + OSRM HTTPS + Vectorial)  |  Onboarding Legal (T&C/Autores)  |  Settings (4 Temas + 5 Idiomas)"),
        (0.5, 2.75, 9.0, 1.15, "#143159", "#FFFFFF",
         "CAPA DE DOMINIO (Reglas de Negocio Puras — Sin Dependencias de UI ni Almacenamiento)",
         "6 Use Cases: CalculateSmartRoute · OptimizeFleet · EvaluatePicoYPlaca · RunCorridorBenchmark · GetCatalog · RunSecurityAudit\n"
         "Motores: BsreRoutingEngine (Dijkstra + BPR + Incidentes) · FleetCvrpEngine (kg/m³/Ventanas/2-Opt/COP) · PicoYPlacaEvaluator"),
        (0.5, 1.15, 5.8, 1.15, "#0E9F6E", "#FFFFFF",
         "CAPA DE DATOS (Implementación Offline Verificada)",
         "LocalBogotaMobilityRepository  →  BogotaOpenDataCatalog & BogotaRoadNetworkData\n"
         "128 Cámaras SDM · 152 Est. TM · 30 Hotspots IPAT · 20 CGT · 16 Ciclovía · 44 Nodos / 158 Arcos"),
        (6.6, 1.15, 2.9, 1.15, "#F5A623", "#0A1D37",
         "TRANSVERSAL (Core & DI)",
         "di/AppContainer.kt · core/i18n (5+Sys)\n"
         "core/network (OSRM + Nominatim HTTPS)\n"
         "PlatformServices (Prefs/GPS/TTS/Share)"),
        (0.5, 0.12, 9.0, 0.68, "#E2E8F0", "#0A1D37",
         "CAPA 1 — PIPELINE ETL GEOESPACIAL (scripts/etl/etl_bogota_data.py)",
         "19 Bases Oficiales Depuradas: IDECA (POT 555/2021) · SDM IPAT (199.143 registros) · SIMUR · TransMilenio · IDU · IDRD · ANSV"),
    ]

    for (x, y, w, h, bg, fg, title, body) in boxes:
        rect = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.06,rounding_size=0.14",
                                      linewidth=1.2, edgecolor="#0A1D37", facecolor=bg)
        ax.add_patch(rect)
        ax.text(x + w / 2, y + h - 0.24, title, ha="center", va="center",
                fontsize=8.8, fontweight="bold", color=fg)
        ax.text(x + w / 2, y + h / 2 - 0.14, body, ha="center", va="center",
                fontsize=7.3, color=fg, linespacing=1.35)

    # Arrows
    arrow_kw = dict(arrowstyle="-|>", lw=1.8, color="#0A1D37", mutation_scale=13)
    ax.annotate("", xy=(5.0, 3.96), xytext=(5.0, 4.30), arrowprops=arrow_kw)
    ax.text(5.15, 4.13, "onEvent() / StateFlow", fontsize=7.2, color="#0A1D37", fontweight="bold")
    ax.annotate("", xy=(3.4, 2.70), xytext=(3.4, 2.36), arrowprops=dict(arrowstyle="-|>", lw=1.8, color="#0E9F6E", mutation_scale=13))
    ax.text(3.55, 2.52, "Inversión de Dependencias (implements)", fontsize=7.1, color="#0E9F6E", fontweight="bold")
    ax.annotate("", xy=(3.4, 1.10), xytext=(3.4, 0.85), arrowprops=arrow_kw)

    fig1_path = os.path.join(IMG_DIR, "fig1_arquitectura_clean.png")
    plt.tight_layout(pad=0.2)
    plt.savefig(fig1_path, dpi=220)
    plt.close(fig)

    # ------------------------------------------------------------------
    # FIGURA 2: Distribución de Pesos Multicriterio BSRE por Perfil
    # ------------------------------------------------------------------
    profiles = [
        "BSRE Equilibrada",
        "Ruta Segura",
        "Protección Pavimento",
        "Cero Infracciones",
        "Eco / Eléctrico",
        "Solo Tiempo (Ref.)",
    ]
    weights_matrix = np.array([
        [42, 13, 20, 10,  8,  7],
        [18,  7, 55,  8,  7,  5],
        [22,  8, 12, 48,  5,  5],
        [20,  8, 16,  6, 45,  5],
        [18, 15, 10,  7,  5, 45],
        [92,  8,  0,  0,  0,  0],
    ])
    labels = ["Tiempo (w_t)", "Distancia (w_d)", "Seguridad (w_seg)",
              "Pavimento (w_pav)", "Cámaras (w_cam)", "Energía/Eco (w_eco)"]
    colors = ["#0A1D37", "#F5A623", "#0E9F6E", "#0284C7", "#7C3AED", "#0D9488"]

    fig, ax = plt.subplots(figsize=(9.0, 4.3), dpi=220)
    y_pos = np.arange(len(profiles))
    left = np.zeros(len(profiles))
    for i in range(weights_matrix.shape[1]):
        vals = weights_matrix[:, i]
        bars = ax.barh(y_pos, vals, left=left, height=0.58, label=labels[i], color=colors[i], edgecolor="white", linewidth=0.8)
        for j, v in enumerate(vals):
            if v >= 10:
                ax.text(left[j] + v / 2, y_pos[j], f"{v}%", ha="center", va="center",
                        color="white", fontsize=7.8, fontweight="bold")
        left += vals

    ax.set_yticks(y_pos)
    ax.set_yticklabels(profiles, fontsize=8.8, fontweight="bold", color="#0A1D37")
    ax.invert_yaxis()
    ax.set_xlim(0, 100)
    ax.set_xlabel("Ponderación Normalizada (%)", fontsize=9, fontweight="bold", color="#0A1D37")
    ax.set_title("Distribución de Pesos w_i de la Función Multicriterio BSRE por Perfil",
                 fontsize=11.5, fontweight="bold", color="#0A1D37", pad=12)
    ax.legend(loc="lower center", bbox_to_anchor=(0.5, -0.26), ncol=3, frameon=False, fontsize=8)
    ax.spines["top"].set_visible(False)
    ax.spines["right"].set_visible(False)

    fig2_path = os.path.join(IMG_DIR, "fig2_pesos_bsre.png")
    plt.tight_layout()
    plt.savefig(fig2_path, dpi=220, bbox_inches="tight")
    plt.close(fig)

    # ------------------------------------------------------------------
    # FIGURA 3: Top 10 Localidades por Siniestralidad IPAT (Datos Reales SDM)
    # ------------------------------------------------------------------
    locs = ["Kennedy", "Engativá", "Usaquén", "Suba", "Fontibón",
            "Puente Aranda", "Chapinero", "Teusaquillo", "Barrios Unidos", "Bosa"]
    totals = [23661, 20928, 19292, 18972, 16376, 14143, 11696, 10167, 10094, 9417]

    fig, ax = plt.subplots(figsize=(9.0, 4.2), dpi=220)
    bar_colors = ["#DC2626" if t >= 18000 else ("#F5A623" if t >= 12000 else "#143159") for t in totals]
    y_pos = np.arange(len(locs))
    ax.barh(y_pos, totals, height=0.62, color=bar_colors, edgecolor="none")
    for idx, t in enumerate(totals):
        ax.text(t + 300, idx, f"{t:,}".replace(",", "."), va="center", ha="left",
                fontsize=8.2, fontweight="bold", color="#0A1D37")

    ax.set_yticks(y_pos)
    ax.set_yticklabels(locs, fontsize=8.8, fontweight="bold", color="#0A1D37")
    ax.invert_yaxis()
    ax.set_xlim(0, 27500)
    ax.set_xlabel("Siniestros Viales Históricos (IPAT — SDM Bogotá)", fontsize=9, fontweight="bold", color="#0A1D37")
    ax.set_title("Top 10 Localidades de Bogotá por Siniestralidad Vial (Base Real: 199.143 Registros IPAT)",
                 fontsize=10.8, fontweight="bold", color="#0A1D37", pad=10)
    ax.spines["top"].set_visible(False)
    ax.spines["right"].set_visible(False)
    ax.grid(axis="x", linestyle="--", alpha=0.35)

    fig3_path = os.path.join(IMG_DIR, "fig3_siniestralidad_localidades.png")
    plt.tight_layout()
    plt.savefig(fig3_path, dpi=220)
    plt.close(fig)

    return fig1_path, fig2_path, fig3_path


# ----------------------------------------------------------------------
# Utilidades de formato profesional para python-docx
# ----------------------------------------------------------------------
def set_cell_bg(cell, hex_color):
    shd = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{hex_color}"/>')
    cell._tc.get_or_add_tcPr().append(shd)


def set_cell_margins(cell, top=75, bottom=75, left=105, right=105):
    tcPr = cell._tc.get_or_add_tcPr()
    tcMar = parse_xml(
        f'<w:tcMar {nsdecls("w")}>'
        f'<w:top w:w="{top}" w:type="dxa"/><w:bottom w:w="{bottom}" w:type="dxa"/>'
        f'<w:left w:w="{left}" w:type="dxa"/><w:right w:w="{right}" w:type="dxa"/>'
        f'</w:tcMar>'
    )
    tcPr.append(tcMar)


def set_table_borders(table, color=HEX_BORDER):
    tblPr = table._tbl.tblPr
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="single" w:sz="4" w:space="0" w:color="{color}"/>'
        f'<w:bottom w:val="single" w:sz="6" w:space="0" w:color="{HEX_NAVY}"/>'
        f'<w:insideH w:val="single" w:sz="4" w:space="0" w:color="{color}"/>'
        f'<w:left w:val="none"/><w:right w:val="none"/><w:insideV w:val="none"/>'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)


def add_page_number(run):
    fldChar1 = parse_xml(r'<w:fldChar %s w:fldCharType="begin"/>' % nsdecls('w'))
    instrText = parse_xml(r'<w:instrText %s xml:space="preserve"> PAGE </w:instrText>' % nsdecls('w'))
    fldChar2 = parse_xml(r'<w:fldChar %s w:fldCharType="separate"/>' % nsdecls('w'))
    fldChar3 = parse_xml(r'<w:fldChar %s w:fldCharType="end"/>' % nsdecls('w'))
    run._r.append(fldChar1)
    run._r.append(instrText)
    run._r.append(fldChar2)
    run._r.append(fldChar3)


def add_h1(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(18)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.keep_with_next = True
    # Bottom accent border under H1
    pPr = p._p.get_or_add_pPr()
    pBdr = parse_xml(f'<w:pBdr {nsdecls("w")}><w:bottom w:val="single" w:sz="12" w:space="4" w:color="{HEX_GOLD}"/></w:pBdr>')
    pPr.append(pBdr)
    r = p.add_run(text)
    r.font.name = "Calibri"
    r.font.size = Pt(15)
    r.font.bold = True
    r.font.color.rgb = RGB_NAVY
    return p


def add_h2(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Calibri"
    r.font.size = Pt(12)
    r.font.bold = True
    r.font.color.rgb = RGB_NAVY_LIGHT
    return p


def add_h3(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Calibri"
    r.font.size = Pt(10.5)
    r.font.bold = True
    r.font.color.rgb = RGB_GOLD_DARK
    return p


def add_body(doc, text, bold_prefix=None):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(4.5)
    p.paragraph_format.line_spacing = 1.15
    if bold_prefix:
        rb = p.add_run(bold_prefix)
        rb.font.name = "Calibri"
        rb.font.size = Pt(10)
        rb.font.bold = True
        rb.font.color.rgb = RGB_NAVY
    r = p.add_run(text)
    r.font.name = "Calibri"
    r.font.size = Pt(10)
    r.font.color.rgb = RGB_TEXT
    return p


def add_bullet(doc, bold_lead, text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.12
    rb = p.add_run(bold_lead)
    rb.font.name = "Calibri"
    rb.font.size = Pt(9.8)
    rb.font.bold = True
    rb.font.color.rgb = RGB_NAVY
    r = p.add_run(text)
    r.font.name = "Calibri"
    r.font.size = Pt(9.8)
    r.font.color.rgb = RGB_TEXT
    return p


def add_callout(doc, title, body, border_hex=HEX_NAVY, bg_hex=HEX_BG_LIGHT):
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    cell = tbl.cell(0, 0)
    cell.width = Inches(6.5)
    set_cell_bg(cell, bg_hex)
    set_cell_margins(cell, top=110, bottom=110, left=150, right=130)
    tcPr = cell._tc.get_or_add_tcPr()
    borders = parse_xml(
        f'<w:tcBorders {nsdecls("w")}>'
        f'<w:left w:val="single" w:sz="30" w:space="0" w:color="{border_hex}"/>'
        f'<w:top w:val="none"/><w:right w:val="none"/><w:bottom w:val="none"/>'
        f'</w:tcBorders>'
    )
    tcPr.append(borders)
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(3)
    rt = p.add_run(title)
    rt.font.name = "Calibri"
    rt.font.size = Pt(10)
    rt.font.bold = True
    rt.font.color.rgb = RGB_NAVY
    for line in body.split("\n"):
        pl = cell.add_paragraph()
        pl.paragraph_format.space_before = Pt(0)
        pl.paragraph_format.space_after = Pt(2)
        pl.paragraph_format.line_spacing = 1.12
        rl = pl.add_run(line)
        rl.font.name = "Calibri"
        rl.font.size = Pt(9.3)
        rl.font.color.rgb = RGB_TEXT
    sp = doc.add_paragraph()
    sp.paragraph_format.space_after = Pt(3)


def add_code_block(doc, code_text):
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    cell = tbl.cell(0, 0)
    cell.width = Inches(6.5)
    set_cell_bg(cell, "0F172A")
    set_cell_margins(cell, top=95, bottom=95, left=120, right=120)
    p = cell.paragraphs[0]
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.05
    r = p.add_run(code_text)
    r.font.name = "Consolas"
    r.font.size = Pt(8.2)
    r.font.color.rgb = RGBColor(226, 232, 240)
    sp = doc.add_paragraph()
    sp.paragraph_format.space_after = Pt(3)


def add_styled_table(doc, headers, rows, col_widths):
    tbl = doc.add_table(rows=len(rows) + 1, cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    set_table_borders(tbl)

    # Header row
    hdr = tbl.rows[0]
    trPr = hdr._tr.get_or_add_trPr()
    trPr.append(parse_xml(f'<w:tblHeader {nsdecls("w")}/>'))
    for i, h_text in enumerate(headers):
        cell = hdr.cells[i]
        cell.width = Inches(col_widths[i])
        cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        set_cell_bg(cell, HEX_NAVY)
        set_cell_margins(cell, top=80, bottom=80, left=80, right=80)
        p = cell.paragraphs[0]
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        r = p.add_run(h_text)
        r.font.name = "Calibri"
        r.font.size = Pt(8.8)
        r.font.bold = True
        r.font.color.rgb = RGBColor(255, 255, 255)

    # Data rows
    for r_idx, row_vals in enumerate(rows, start=1):
        row = tbl.rows[r_idx]
        bg = HEX_ZEBRA if r_idx % 2 == 0 else "FFFFFF"
        for c_idx, val in enumerate(row_vals):
            cell = row.cells[c_idx]
            cell.width = Inches(col_widths[c_idx])
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            set_cell_bg(cell, bg)
            set_cell_margins(cell, top=65, bottom=65, left=80, right=80)
            p = cell.paragraphs[0]
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.08
            r = p.add_run(str(val))
            r.font.name = "Calibri"
            r.font.size = Pt(8.5)
            r.font.color.rgb = RGB_NAVY if c_idx == 0 else RGB_TEXT
            if c_idx == 0:
                r.font.bold = True

    sp = doc.add_paragraph()
    sp.paragraph_format.space_after = Pt(3)
    return tbl


def add_figure(doc, img_path, caption, width_in=6.3):
    p_img = doc.add_paragraph()
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.paragraph_format.space_before = Pt(6)
    p_img.paragraph_format.space_after = Pt(2)
    p_img.paragraph_format.keep_with_next = True
    p_img.add_run().add_picture(img_path, width=Inches(width_in))

    p_cap = doc.add_paragraph()
    p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_cap.paragraph_format.space_after = Pt(8)
    rc = p_cap.add_run(caption)
    rc.font.name = "Calibri"
    rc.font.size = Pt(8.8)
    rc.font.italic = True
    rc.font.color.rgb = RGB_MUTED


def get_git_commits():
    try:
        out = subprocess.check_output(
            ["git", "log", "--reverse", "--pretty=format:%h|%ad|%s", "--date=short"],
            cwd=REPO_DIR,
            text=True,
            encoding="utf-8",
        )
        rows = []
        for line in out.strip().splitlines():
            parts = line.split("|", 2)
            if len(parts) == 3:
                rows.append((parts[0], parts[1], parts[2]))
        return rows
    except Exception:
        return []


def build_document():
    os.makedirs(DOC_DIR, exist_ok=True)
    fig1, fig2, fig3 = generate_diagrams()

    doc = docx.Document()
    doc.core_properties.title = "BogoRuta — Documentación Técnica Integral y Manuales de Uso"
    doc.core_properties.author = "David Santiago Castelblanco Artunduaga"
    doc.core_properties.subject = "Motor de Ruteo Inteligente Multicriterio para Bogotá D.C. (BSRE)"

    for section in doc.sections:
        section.top_margin = Inches(0.9)
        section.bottom_margin = Inches(0.85)
        section.left_margin = Inches(0.95)
        section.right_margin = Inches(0.95)
        section.different_first_page_header_footer = True

        # Header páginas internas
        hdr = section.header.paragraphs[0]
        hdr.alignment = WD_ALIGN_PARAGRAPH.RIGHT
        rh = hdr.add_run("BogoRuta v3.1 · Documentación Técnica Integral y Manuales de Uso · Bogotá D.C.")
        rh.font.name = "Calibri"
        rh.font.size = Pt(8.2)
        rh.font.color.rgb = RGB_MUTED

        # Footer páginas internas con número de página
        ftr = section.footer.paragraphs[0]
        ftr.alignment = WD_ALIGN_PARAGRAPH.CENTER
        rf1 = ftr.add_run("Universidad Católica de Colombia · Ingeniería Industrial · Página ")
        rf1.font.name = "Calibri"
        rf1.font.size = Pt(8.2)
        rf1.font.color.rgb = RGB_MUTED
        rf_pg = ftr.add_run()
        rf_pg.font.name = "Calibri"
        rf_pg.font.size = Pt(8.2)
        rf_pg.font.bold = True
        rf_pg.font.color.rgb = RGB_NAVY
        add_page_number(rf_pg)

    # ==================================================================
    # PORTADA INSTITUCIONAL
    # ==================================================================
    cover_banner = doc.add_table(rows=1, cols=1)
    cover_banner.alignment = WD_TABLE_ALIGNMENT.CENTER
    cover_banner.autofit = False
    cb_cell = cover_banner.cell(0, 0)
    cb_cell.width = Inches(6.6)
    set_cell_bg(cb_cell, HEX_NAVY)
    set_cell_margins(cb_cell, top=260, bottom=260, left=220, right=220)

    p_inst = cb_cell.paragraphs[0]
    p_inst.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r_inst = p_inst.add_run("UNIVERSIDAD CATÓLICA DE COLOMBIA\nFACULTAD DE INGENIERÍA · PROGRAMA DE INGENIERÍA INDUSTRIAL")
    r_inst.font.name = "Calibri"
    r_inst.font.size = Pt(10)
    r_inst.font.bold = True
    r_inst.font.color.rgb = RGBColor(255, 243, 214)

    logo_path = os.path.join(REPO_DIR, "docs", "assets", "logo_bogoruta.jpeg")
    if os.path.exists(logo_path):
        p_logo = cb_cell.add_paragraph()
        p_logo.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_logo.paragraph_format.space_before = Pt(12)
        p_logo.add_run().add_picture(logo_path, width=Inches(1.55))

    p_brand = cb_cell.add_paragraph()
    p_brand.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_brand.paragraph_format.space_before = Pt(8)
    r_b1 = p_brand.add_run("Bogo")
    r_b1.font.name = "Calibri"
    r_b1.font.size = Pt(34)
    r_b1.font.bold = True
    r_b1.font.color.rgb = RGBColor(255, 255, 255)
    r_b2 = p_brand.add_run("Ruta")
    r_b2.font.name = "Calibri"
    r_b2.font.size = Pt(34)
    r_b2.font.bold = True
    r_b2.font.color.rgb = RGBColor(34, 211, 238)

    p_sub = cb_cell.add_paragraph()
    p_sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_sub.paragraph_format.space_before = Pt(6)
    r_sub = p_sub.add_run("DOCUMENTACIÓN TÉCNICA INTEGRAL, ARQUITECTURA DE SOFTWARE,\nSEGURIDAD Y MANUALES DE USO DEL SISTEMA")
    r_sub.font.name = "Calibri"
    r_sub.font.size = Pt(13)
    r_sub.font.bold = True
    r_sub.font.color.rgb = RGBColor(226, 232, 240)

    p_tag = cb_cell.add_paragraph()
    p_tag.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_tag.paragraph_format.space_before = Pt(10)
    r_tag = p_tag.add_run("Bogotá Smart Routing Engine (BSRE) · Kotlin Multiplatform (Android & iOS) · Compose Material 3")
    r_tag.font.name = "Calibri"
    r_tag.font.size = Pt(9.5)
    r_tag.font.color.rgb = RGBColor(255, 243, 214)

    doc.add_paragraph().paragraph_format.space_after = Pt(16)

    # Ficha técnica de portada
    add_styled_table(
        doc,
        ["Campo de Control Documental", "Especificación Oficial"],
        [
            ("Nombre de la Aplicación", "BogoRuta — Ruteo Inteligente Multicriterio para Bogotá D.C."),
            ("Autor / Investigador", "David Santiago Castelblanco Artunduaga (dscastelblanco57@ucatolica.edu.co)"),
            ("Directora / Docente Asesora", "Ing. Francy Rocío Castellanos Oviedo, M.Sc. (frcastellanos@ucatolica.edu.co)"),
            ("Institución Académica", "Universidad Católica de Colombia — Facultad de Ingeniería · Programa de Ingeniería Industrial"),
            ("Versión del Software", "v3.1.0 (Kotlin 2.5.0 · Compose Multiplatform 1.13.0 · OSMDroid 6.1.20 · OSRM/Nominatim HTTPS · Android API 29–37)"),
            ("Patrón Arquitectónico", "Clean Architecture + MVVM + UDF + DI Manual + i18n (5 idiomas + Sistema) + PlatformServices"),
            ("Estándares de Seguridad", "OWASP MASVS (Network, Storage, Resilience) + Ley 1581 de 2012 (Habeas Data Colombia)"),
            ("Fuentes de Datos Oficiales", "19 Bases Depuradas · 45 Variables Maestras (IDECA, SDM IPAT, SIMUR, TransMilenio, IDU, IDRD, ANSV, OSM)"),
            ("Repositorio GitHub Oficial", "https://github.com/HCA-3/Bogotura.git (Rama principal: main)"),
            ("Fecha de Emisión", "16 de diciembre de 2026 — Bogotá D.C., Colombia"),
        ],
        [2.3, 4.3],
    )

    add_callout(
        doc,
        "PROPÓSITO DE ESTE DOCUMENTO",
        "Este volumen reúne en un único documento maestro la totalidad de la especificación técnica, "
        "formulación matemática (BSRE), ingeniería de datos abiertos (ETL), arquitectura Clean Architecture + MVVM, "
        "controles de seguridad y privacidad, guía de instalación y compilación para desarrolladores, "
        "y el manual completo paso a paso para el usuario final de la aplicación BogoRuta.",
        border_hex=HEX_GOLD,
        bg_hex=HEX_GOLD_SOFT,
    )

    doc.add_page_break()

    # ==================================================================
    # TABLA DE CONTENIDO
    # ==================================================================
    add_h1(doc, "Tabla de Contenido")
    toc_items = [
        ("Capítulo 1.", "Resumen Ejecutivo, Contexto Urbano y Alcance Funcional"),
        ("Capítulo 2.", "Fundamento Matemático — Bogotá Smart Routing Engine (BSRE)"),
        ("Capítulo 3.", "Ingeniería de Datos Abiertos y Pipeline ETL Geoespacial"),
        ("Capítulo 4.", "Arquitectura de Software (Clean Architecture + MVVM + UDF + DI)"),
        ("Capítulo 5.", "Diccionario Completo de Módulos, Paquetes y Modelos de Dominio"),
        ("Capítulo 6.", "Seguridad Móvil, Privacidad y Cumplimiento (OWASP MASVS + Ley 1581)"),
        ("Capítulo 7.", "Manual de Instalación, Compilación y Desarrollo (Android Studio / Xcode / CLI)"),
        ("Capítulo 8.", "Manual de Usuario Final — Guía Paso a Paso de Todas las Pantallas"),
        ("Capítulo 9.", "Estrategia de Pruebas Unitarias, Verificación y Trazabilidad Git"),
        ("Capítulo 10.", "Preguntas Frecuentes (FAQ), Limitaciones Técnicas y Hoja de Ruta (CVRP / GPS)"),
        ("Capítulo 11.", "Glosario Técnico y Referencias Oficiales Verificadas"),
    ]
    add_styled_table(doc, ["Sección", "Descripción del Contenido"], toc_items, [1.3, 5.3])
    doc.add_page_break()

    # ==================================================================
    # CAPÍTULO 1: RESUMEN EJECUTIVO Y ALCANCE
    # ==================================================================
    add_h1(doc, "1. Resumen Ejecutivo, Contexto Urbano y Alcance Funcional")
    add_body(
        doc,
        "Bogotá D.C. enfrenta uno de los escenarios de movilidad urbana más complejos de América Latina: "
        "alta saturación en corredores arteriales, múltiples frentes de obra simultáneos (Primera Línea del Metro sobre la "
        "Av. Caracas y Av. Primero de Mayo, y troncales alimentadoras del IDU en la Av. 68 y Av. Ciudad de Cali), "
        "restricción vehicular dinámica por Pico y Placa, 127 kilómetros de Ciclovía Recreativa los domingos y festivos, "
        "deterioro heterogéneo del pavimento (ICP), zonas críticas de siniestralidad vial y 128 Cámaras Salvavidas de fotodetección.",
    )
    add_body(
        doc,
        "Los navegadores comerciales convencionales (como Google Maps o Waze) optimizan primordialmente una única dimensión: "
        "el tiempo mínimo de viaje. Como se demostró en la fase investigativa del trabajo de grado, este paradigma unidimensional "
        "desvía tráfico hacia barrios residenciales con vías deterioradas, ignora la siniestralidad histórica georreferenciada (IPAT) "
        "y no permite al conductor ponderar criterios de seguridad vial, protección mecánica del vehículo ni eficiencia energética "
        "con sensibilidad a la topografía de los Cerros Orientales.",
    )
    add_body(
        doc,
        "BogoRuta materializa el Bogotá Smart Routing Engine (BSRE) en una aplicación móvil multiplataforma nativa (Android e iOS) "
        "escrita en Kotlin Multiplatform con interfaz gráfica Jetpack Compose Material 3. Opera 100% sin necesidad de licencias "
        "ni API Keys comerciales, integrando directamente las capas de datos abiertos depuradas de Bogotá D.C.",
    )

    add_h2(doc, "1.1 Alcance Funcional Actual (Versión 3.1)")
    add_bullet(doc, "Ruteo multicriterio BSRE, Calles Reales (OSRM) y Direcciones (Nominatim): ",
               "Calcula rutas óptimas entre 44 nodos estratégicos y 158 arcos dirigidos bajo 6 perfiles y calibrador de pesos en vivo; traza polilíneas reales siguiendo las calles de Bogotá vía OSRM HTTPS y busca direcciones exactas vía Nominatim HTTPS con respaldo offline.")
    add_bullet(doc, "Modo Conducción Activa con GPS Continuo y Voz Multi-Idioma: ",
               "Seguimiento GPS en vivo (LocationListener) que avanza automáticamente maniobras (< 220 m), recalcula la ruta ante desvíos (> 650 m) y lee instrucciones/alertas por voz offline (TextToSpeech) sincronizada con el idioma activo.")
    add_bullet(doc, "Mapa Híbrido (OpenStreetMap Real HTTPS + Vectorial Offline): ",
               "Renderiza calles reales de Bogotá mediante OSMDroid sobre HTTPS con auto-zoom inteligente y conmutador en 1 toque al mapa vectorial offline con 6 capas geoespaciales.")
    add_bullet(doc, "Coordinador de Flotas Multi-Vehículo (CVRPTW + 2-Opt + Filtro Visual): ",
               "Asigna pedidos con capacidad 2D (kg y m³), ventanas horarias, bloqueo por Pico y Placa, búsqueda local 2-Opt, costos en COP, trazado multi-color sobre calles reales con filtro interactivo por vehículo y exportación de manifiesto.")
    add_bullet(doc, "Arranque Legal (T&C + Autores), 4 Temas y 5 Idiomas + Sistema: ",
               "Pantalla inicial obligatoria con créditos académicos, Términos y Condiciones, Política de Privacidad (Ley 1581 opt-in) y atribuciones OpenStreetMap ODbL; panel centralizado de Ajustes con 4 temas (Sistema, Claro, Oscuro, Alto Contraste WCAG AAA) y 5 idiomas principales (Español, English, Português, Français, Deutsch) + detección automática del sistema.")
    add_bullet(doc, "Persistencia Local Completa y Seguridad OWASP MASVS: ",
               "Guarda localmente preferencias, tema, idioma, aceptación legal versionada, flota personalizada, pedidos e incidentes ciudadanos; cumplimiento OWASP MASVS, auditoría runtime 4/4 OK y Modo Privacidad Ley 1581.")

    add_callout(
        doc,
        "EVOLUCIÓN v3.1 — FUNCIONALIDAD EN CALLE, LEGALIDAD LEY 1581, 4 TEMAS Y 5 IDIOMAS",
        "En la versión 3.1 BogoRuta alcanza madurez operativa completa en celular Android: trazado sobre calles reales "
        "(OSRM HTTPS), búsqueda de direcciones reales (Nominatim HTTPS), GPS continuo con auto-avance y recálculo "
        "automático, persistencia local integral (flota, pedidos, incidentes, tema, idioma y consentimiento legal), "
        "pantalla inicial obligatoria de Autores y Términos/Condiciones (Ley 1581 + ODbL), panel de Configuración con "
        "4 temas Material 3 (Sistema/Claro/Oscuro/Alto Contraste) y los 5 idiomas principales + Sistema con voz TTS.",
        border_hex=HEX_EMERALD,
        bg_hex=HEX_EMERALD_SOFT,
    )

    # ==================================================================
    # CAPÍTULO 2: FUNDAMENTO MATEMÁTICO BSRE
    # ==================================================================
    add_h1(doc, "2. Fundamento Matemático — Bogotá Smart Routing Engine (BSRE)")
    add_body(
        doc,
        "El núcleo computacional de BogoRuta (implementado en BsreRoutingEngine.kt) formula la selección de ruta como un "
        "problema de camino mínimo sobre un grafo dirigido ponderado G = (V, E), donde el costo generalizado C(e, t, v) de "
        "atravesar un arco vial e en el escenario temporal t con un perfil vehicular v se define mediante una combinación lineal "
        "normalizada de seis criterios técnicos más barreras operativas:",
    )

    add_callout(
        doc,
        "FUNCIÓN DE COSTO GENERALIZADO MULTICRITERIO BSRE",
        "C(e, t, v) = w_t · T(e, t) + w_d · D(e) + w_seg · S_riesgo(e, t) + w_pav · P_det(e) + w_cam · C_cam(e) + w_eco · E(e, v) + B_op(e, t, v)\n\n"
        "• T(e, t): Tiempo de viaje dinámico (min) según la curva Bureau of Public Roads (BPR): T(e, t) = T_0 · [1 + 0.15 · (V / C_eff)^4] + demora semafórica.\n"
        "• D(e): Componente proporcional a la longitud física del arco en kilómetros.\n"
        "• S_riesgo(e, t): Riesgo normalizado de siniestralidad [0..1] calculado espacialmente sobre 199.143 registros IPAT SDM, más penalización nocturna por baja iluminación.\n"
        "• P_det(e): Deterioro de pavimento = (100 - ICP)/100 + 0.25 si existe frente de obra PMT activo.\n"
        "• C_cam(e): Impedancia por número de Cámaras Salvavidas SDM reales sobre el tramo (mayor peso si el límite fiscalizado es 30 km/h).\n"
        "• E(e, v): Consumo energético físico en litros (L) o kilovatios-hora (kWh), sensible a la pendiente longitudinal theta(e), congestión y frenado regenerativo en EV.\n"
        "• B_op(e, t, v): Barreras operativas por restricción de peso de carga (> maxWeightTons), peajes evitados y cierres por Ciclovía Recreativa dominical (7:00–14:00).",
        border_hex=HEX_NAVY,
        bg_hex=HEX_BG_LIGHT,
    )

    add_h2(doc, "2.1 Curva BPR y Reducción de Capacidad por Obras PMT")
    add_body(
        doc,
        "Para estimar tiempos realistas en Bogotá sin depender de datos propietarios de floating car data, el motor calcula el "
        "tiempo de flujo libre T_0 = L / V_legal (limitado a 40 km/h en vehículos de carga > 5 t) y evalúa la relación "
        "Volumen/Capacidad efectiva (V / C_eff). Cuando un arco tiene frente de obra activo (Metro L1 en Av. Caracas / Calle 72 / "
        "Primero de Mayo o Troncal IDU en Av. 68 / Av. Ciudad de Cali), su capacidad efectiva se multiplica por roadWorkCapacityFactor "
        "(entre 0.50 y 0.72), elevando de forma no lineal la demora BPR mediante el exponente beta = 4.0.",
    )

    add_h2(doc, "2.2 Modelo Energético y Emisiones de CO₂")
    add_styled_table(
        doc,
        ["Tipo de Vehículo", "Exento PyP", "Consumo Base", "Unidad", "Factor CO₂", "Peso (t)", "Regeneración Bajada"],
        [
            ("Automóvil Gasolina", "No", "0.088 / km", "L", "2.31 kg/L", "1.40 t", "Estándar (2.5% por %)"),
            ("Camioneta Diésel", "No", "0.075 / km", "L", "2.68 kg/L", "2.10 t", "Estándar (2.5% por %)"),
            ("Vehículo Híbrido", "Sí", "0.048 / km", "L", "2.31 kg/L", "1.55 t", "Estándar (2.5% por %)"),
            ("Vehículo Eléctrico", "Sí", "0.165 / km", "kWh", "0.126 kg/kWh*", "1.75 t", "Freno regenerativo EV (4.5%)"),
            ("Motocicleta", "Sí", "0.032 / km", "L", "2.31 kg/L", "0.20 t", "Estándar (2.5% por %)"),
            ("Carga Urbana / Camión", "No", "0.240 / km", "L", "2.68 kg/L", "8.50 t", "Estándar (máx 40 km/h)"),
        ],
        [1.45, 0.65, 0.85, 0.55, 0.90, 0.65, 1.45],
    )
    add_body(doc, "*El factor de emisión de 0.126 kg CO₂/kWh refleja la matriz eléctrica colombiana predominantemente hidroeléctrica.")

    add_h2(doc, "2.3 Perfiles de Optimización BSRE")
    add_styled_table(
        doc,
        ["Perfil BSRE", "w_t", "w_d", "w_seg", "w_pav", "w_cam", "w_eco", "Objetivo Operativo"],
        [
            ("BSRE Equilibrada", "42%", "13%", "20%", "10%", "8%", "7%", "Balance integral tiempo, seguridad y pavimento"),
            ("Ruta Segura", "18%", "7%", "55%", "8%", "7%", "5%", "Minimiza exposición IPAT/ANSV y prioriza luz nocturna"),
            ("Protección Mecánica", "22%", "8%", "12%", "48%", "5%", "5%", "Evita vías con bajo ICP y obras severas"),
            ("Cero Infracciones", "20%", "8%", "16%", "6%", "45%", "5%", "Minimiza paso por Cámaras Salvavidas SDM"),
            ("Eco / Eléctrico", "18%", "15%", "10%", "7%", "5%", "45%", "Reduce consumo L/kWh, CO₂ y pendientes altas"),
            ("Solo Tiempo (Ref.)", "92%", "8%", "0%", "0%", "0%", "0%", "Línea base convencional unidimensional"),
        ],
        [1.25, 0.45, 0.45, 0.50, 0.50, 0.50, 0.50, 2.35],
    )
    add_figure(doc, fig2, "Figura 2. Comparación porcentual de los pesos multicriterio w_i en los seis perfiles del motor BSRE.")

    add_h2(doc, "2.4 Reglas Normativas de Pico y Placa (PicoYPlacaEvaluator)")
    add_bullet(doc, "Franja horaria regulada: ", "Lunes a viernes de 06:00 a 21:00. Sábados, domingos, festivos y horario nocturno (21:00–06:00) tienen circulación libre.")
    add_bullet(doc, "Días pares del calendario: ", "Restringidas las placas terminadas en 1, 2, 3, 4 y 5 (circulan 6, 7, 8, 9 y 0).")
    add_bullet(doc, "Días impares del calendario: ", "Restringidas las placas terminadas en 6, 7, 8, 9 y 0 (circulan 1, 2, 3, 4 y 5).")
    add_bullet(doc, "Exenciones aplicadas automáticamente: ", "Vehículos eléctricos, vehículos híbridos, motocicletas y usuarios con permiso de Pico y Placa Solidario activo.")
    add_bullet(doc, "Integración Multimodal (Park & Ride): ", "Cuando existe restricción activa o saturación severa (factor >= 1.40), el motor busca por distancia Haversine la estación troncal de TransMilenio más cercana al origen entre las 152 estaciones oficiales.")

    # ==================================================================
    # CAPÍTULO 3: INGENIERÍA DE DATOS ABIERTOS Y ETL
    # ==================================================================
    add_h1(doc, "3. Ingeniería de Datos Abiertos y Pipeline ETL Geoespacial")
    add_body(
        doc,
        "Siguiendo la Capa 1 de la arquitectura propuesta en la investigación, el script reproducible scripts/etl/etl_bogota_data.py "
        "ingiere las capas geoespaciales depuradas de la carpeta datos_limpios/ del trabajo de grado (19 bases oficiales verificadas "
        "y 45 variables técnicas catalogadas) y genera los catálogos fuertemente tipados en Kotlin Multiplatform "
        "(BogotaOpenDataCatalog.kt y BogotaRoadNetworkData.kt), permitiendo arranque instantáneo (< 5 ms) y operación 100% offline.",
    )

    add_styled_table(
        doc,
        ["Capa Geoespacial Integrada", "Entidad Fuente", "Registros Reales", "Uso Directo en BogoRuta"],
        [
            ("Histórico Siniestros IPAT", "SDM (SIGAT)", "199.143 (67.699 heridos / 3.237 fatales)", "Cálculo espacial de S_riesgo(e), 30 hotspots y top 20 localidades"),
            ("Cámaras Salvavidas", "SDM / SIMUR", "128 puntos georreferenciados", "Impedancia C_cam(e) por proximidad (380 m), capa de mapa y buscador"),
            ("Estaciones TransMilenio", "TransMilenio S.A.", "152 estaciones troncales", "Sugerencia Park & Ride por Haversine, capa de mapa y explorador"),
            ("Aforos Vehiculares CGT", "SDM / CGT", "20 estaciones sensorizadas", "Referencia de flujo arterial en capa de mapa y explorador"),
            ("Ciclovía Recreativa", "IDRD / IDU", "16 corredores (127 km)", "Polilíneas en mapa y desvío/penalización automática los domingos 7–14 h"),
            ("Frentes de Obra PMT", "Metro de Bogotá / IDU", "8 zonas críticas activas", "Reducción de capacidad BPR (0.50–0.72), penalización ICP y alertas"),
            ("Red Vial Arterial", "IDECA POT + OSM", "44 nodos / 158 arcos dirigidos", "Grafo topológico con longitud Haversine×1.12, carriles, pendientes e ICP"),
        ],
        [1.55, 1.15, 1.50, 2.30],
    )

    add_h2(doc, "3.1 Algoritmo de Vinculación Espacial del ETL")
    add_bullet(doc, "Longitud real de arcos: ", "Se calcula la distancia geodésica Haversine entre los vértices WGS84 (u, v) multiplicada por un factor de sinuosidad urbana de 1.12.")
    add_bullet(doc, "Asociación de Cámaras Salvavidas: ", "Cada cámara oficial es proyectada sobre el segmento vial (u, v) en plano local centrado en Bogotá (lat 4.65° N). Toda cámara a <= 380 m incrementa cameraCount y ajusta cameraSpeedLimitKmh.")
    add_bullet(doc, "Cálculo de riesgo IPAT S_riesgo(e): ", "Los 199.143 siniestros geocodificados se indexan en una grilla espacial de 0.01° y se pondera cada evento dentro de un buffer de 350 m del segmento (peso 5.0 para fatal, 2.0 para heridos, 1.0 para solo daños), normalizando por kilómetro al rango [0.08, 1.00].")

    add_figure(doc, fig3, "Figura 3. Distribución real de siniestralidad vial IPAT en las 10 localidades más críticas de Bogotá D.C.")

    # ==================================================================
    # CAPÍTULO 4: ARQUITECTURA DE SOFTWARE
    # ==================================================================
    add_h1(doc, "4. Arquitectura de Software (Clean Architecture + MVVM + UDF)")
    add_body(
        doc,
        "BogoRuta está estructurada bajo Clean Architecture + MVVM con Flujo Unidireccional de Datos (Unidirectional Data Flow — UDF). "
        "Se verificó sistemáticamente la existencia de cero fugas entre capas: ningún archivo de presentation/ importa paquetes de data/.",
    )
    add_figure(doc, fig1, "Figura 1. Diagrama de capas, flujo de eventos UDF e inversión de dependencias en BogoRuta.")

    add_h2(doc, "4.1 Reglas Arquitectónicas Aplicadas")
    add_bullet(doc, "Inversión de Dependencias (DIP): ", "La interfaz BogotaMobilityRepository pertenece a domain/repository/. Su implementación LocalBogotaMobilityRepository vive en data/repository/, permitiendo migrar en el futuro hacia un backend FastAPI/Valhalla sin alterar el dominio ni la interfaz.")
    add_bullet(doc, "Casos de Uso Únicos (SRP): ", "Cada operación de negocio está encapsulada en un caso de uso en domain/usecase/: CalculateSmartRouteUseCase, EvaluatePicoYPlacaUseCase, RunCorridorBenchmarkUseCase, GetMobilityCatalogUseCase y RunSecurityAuditUseCase.")
    add_bullet(doc, "Flujo Unidireccional (UDF): ", "Las pantallas son stateless: únicamente reciben datos inmutables desde BogoRutaUiState (StateFlow observado vía collectAsStateWithLifecycle) y emiten eventos tipados BogoRutaEvent hacia BogoRutaViewModel.onEvent().")
    add_bullet(doc, "Inyección de Dependencias Multiplataforma: ", "di/AppContainer.kt centraliza el ciclo de vida perezoso (by lazy) del repositorio, motor BSRE, casos de uso y fábrica de ViewModels sin dependencias pesadas incompatibles con iOS.")

    add_h2(doc, "4.2 Mapa de Carpetas del Proyecto")
    add_code_block(
        doc,
        "BogoRuta/\n"
        "├── androidApp/                                  # Entry point Android (MainActivity, Manifest, R8, XML Sec)\n"
        "├── iosApp/                                      # Entry point iOS (SwiftUI -> Shared Framework)\n"
        "├── documentacion/                               # Documentación oficial Word (.docx), PDF (.pdf) e imágenes\n"
        "├── docs/                                        # Guías Markdown técnicas (arquitectura_bsre.md, seguridad.md)\n"
        "├── scripts/\n"
        "│   ├── etl/etl_bogota_data.py                   # Pipeline ETL Geoespacial (19 bases limpias -> Kotlin)\n"
        "│   └── docs/generate_bogoruta_docs.py           # Generador automatizado de documentación Word y PDF\n"
        "└── shared/src/\n"
        "    ├── commonMain/kotlin/com/example/bogoruta/\n"
        "    │   ├── App.kt                               # Shell Material 3 conectado a BogoRutaViewModel\n"
        "    │   ├── core/                                # platform/, util/FormatUtils, security/ (Sanitizer/Privacy/Audit)\n"
        "    │   ├── di/AppContainer.kt                   # Contenedor DI multiplataforma\n"
        "    │   ├── data/                                # datasource/ (Catálogos) + repository/ (Implementación local)\n"
        "    │   ├── domain/                              # model/ (3 archivos), repository/ (Interfaz), engine/, usecase/\n"
        "    │   └── presentation/                        # state/, viewmodel/, theme/, components/, features/ (4 pantallas)\n"
        "    ├── androidMain/ & iosMain/                  # Adaptadores de plataforma (AndroidPlatform / IOSPlatform)\n"
        "    └── commonTest/                              # 5 suites de pruebas unitarias organizadas por capa",
    )

    # ==================================================================
    # CAPÍTULO 5: DICCIONARIO DE MÓDULOS Y MODELOS
    # ==================================================================
    add_h1(doc, "5. Diccionario Completo de Módulos, Paquetes y Modelos de Dominio")
    add_styled_table(
        doc,
        ["Archivo / Paquete", "Capa", "Responsabilidad Técnica Exacta"],
        [
            ("domain/model/GeoModels.kt", "Dominio", "GeoPoint (Haversine), SpeedCamera, TransitStation, TrafficSensor, CrashHotspot, LocalityCrashStat, CicloviaCorridor, RoadWorkPmt."),
            ("domain/model/RoadNetworkModels.kt", "Dominio", "RoadHierarchy (V-0 a V-5 POT), RoadNode (vértices del grafo) y RoadSegment (arcos dirigidos con BPR, ICP, riesgo IPAT y cámaras)."),
            ("domain/model/RoutingModels.kt", "Dominio", "VehicleType, VehicleProfile, TimeScenario, BsreWeights, RoutingProfile, PicoYPlacaStatus, RouteStep, RouteResult, CorridorBenchmarkItem."),
            ("domain/engine/BsreRoutingEngine.kt", "Dominio", "Evaluador de arcos multicriterio, curva BPR, modelo energético/CO₂, algoritmo de Dijkstra y benchmark de 4 corredores de tesis."),
            ("domain/engine/PicoYPlacaEvaluator.kt", "Dominio", "Motor normativo de Pico y Placa Bogotá (días pares/impares, franja 6:00–21:00, exenciones y recomendación Park & Ride)."),
            ("domain/repository/BogotaMobilityRepository.kt", "Dominio", "Contrato abstracto de datos de movilidad y topología vial (Dependency Inversion)."),
            ("domain/usecase/*.kt (5 archivos)", "Dominio", "CalculateSmartRoute, EvaluatePicoYPlaca, RunCorridorBenchmark, GetMobilityCatalog y RunSecurityAudit."),
            ("data/datasource/BogotaOpenDataCatalog.kt", "Datos", "Catálogo tipado generado por ETL con las capas SDM, SIMUR, TransMilenio, CGT, IDRD y PMT."),
            ("data/datasource/BogotaRoadNetworkData.kt", "Datos", "Red dirigida de 44 nodos y 158 arcos con métricas espaciales reales de siniestralidad y cámaras."),
            ("data/repository/LocalBogotaMobilityRepository.kt", "Datos", "Implementación local offline de BogotaMobilityRepository."),
            ("core/security/InputSanitizer.kt", "Core", "Sanitización de búsquedas, allowlist de IDs, geovalla WGS84 Bogotá y acotación contra NaN/Infinity."),
            ("core/security/PrivacyMasker.kt", "Core", "Enmascaramiento de placa visual/insignia y difuminado espacial (±1.1 km) para Modo Privacidad."),
            ("core/security/DataIntegrityVerifier.kt", "Core", "Auditoría runtime de 4 controles (SEC-GEO, SEC-GRAPH, SEC-METRICS, SEC-MASVS)."),
            ("di/AppContainer.kt", "DI", "Ensamblaje de repositorio, motor BSRE, 5 casos de uso y fábrica de BogoRutaViewModel."),
            ("presentation/viewmodel/BogoRutaViewModel.kt", "Presentación", "ViewModel multiplataforma con StateFlow<BogoRutaUiState>, validación defensiva de BogoRutaEvent y recálculo reactivo."),
            ("presentation/components/BogotaVectorMap.kt", "Presentación", "Canvas interactivo de Bogotá con Cerros Orientales, zoom/paneo, 6 capas activables, ruta BSRE y ruta comparativa punteada."),
            ("presentation/features/routes/RoutePlannerScreen.kt", "Presentación", "Pantalla principal de ruteo, buscador de nodos, presets, escenarios horarios, KPIs, alertas y giro a giro."),
            ("presentation/features/opendata/OpenDataExplorerScreen.kt", "Presentación", "Observatorio interactivo de datos abiertos con búsqueda contextual y ranking visual de localidades."),
            ("presentation/features/vehicle/VehiclePicoYPlacaScreen.kt", "Presentación", "Placa visual colombiana, selector 0–9, tipo de vehículo, Pico y Placa Solidario, Modo Privacidad y simulador horario."),
            ("presentation/features/enginelab/BsreEngineLabScreen.kt", "Presentación", "Formulación BSRE, calibrador de pesos w_i en vivo, benchmark experimental de corredores y panel de auditoría de seguridad."),
        ],
        [2.25, 0.85, 3.40],
    )

    # ==================================================================
    # CAPÍTULO 6: SEGURIDAD Y PRIVACIDAD
    # ==================================================================
    add_h1(doc, "6. Seguridad Móvil, Privacidad y Cumplimiento (OWASP MASVS + Ley 1581)")
    add_body(
        doc,
        "BogoRuta incorpora defensas en profundidad tanto a nivel de plataforma Android como en el núcleo multiplataforma Kotlin, "
        "alineadas con el estándar OWASP Mobile Application Security Verification Standard (MASVS) y la normativa colombiana de "
        "protección de datos personales (Ley 1581 de 2012 — Habeas Data).",
    )

    add_styled_table(
        doc,
        ["Dominio de Seguridad", "Control Implementado", "Evidencia en Código"],
        [
            ("MASVS-NETWORK", "Bloqueo total de tráfico HTTP en texto plano; confianza exclusiva en CAs del sistema.", "AndroidManifest.xml (usesCleartextTraffic=false) + res/xml/network_security_config.xml"),
            ("MASVS-STORAGE", "Deshabilitación de respaldos ADB/nube y exclusión de transferencia de archivos/preferencias.", "AndroidManifest.xml (allowBackup=false) + res/xml/data_extraction_rules.xml"),
            ("MASVS-RESILIENCE", "Ofuscación y reducción de código/recursos R8 en release; eliminación de Log.v/d/i.", "androidApp/build.gradle.kts (isMinifyEnabled=true) + proguard-rules.pro"),
            ("Validación Defensiva", "Sanitización de búsquedas, lista blanca de IDs de nodo y protección contra NaN/Infinity.", "core/security/InputSanitizer.kt + BogoRutaViewModel.kt"),
            ("Integridad Geoespacial", "Auditoría runtime de geovalla WGS84 Bogotá, arcos sin huérfanos e invariantes ICP/riesgo.", "core/security/DataIntegrityVerifier.kt (4/4 checks OK en Panel Motor)"),
            ("Privacidad Ley 1581", "Minimización (jamás solicita placa completa) + Modo Privacidad que oculta dígito y difumina GPS.", "core/security/PrivacyMasker.kt + Switch en VehiclePicoYPlacaScreen.kt"),
        ],
        [1.35, 2.75, 2.40],
    )

    # ==================================================================
    # CAPÍTULO 7: MANUAL DE INSTALACIÓN Y DESARROLLO
    # ==================================================================
    add_h1(doc, "7. Manual de Instalación, Compilación y Desarrollo")
    add_h2(doc, "7.1 Requisitos del Entorno")
    add_bullet(doc, "Sistema operativo: ", "Windows 10/11 o macOS (se requiere macOS con Xcode únicamente para compilar el binario iOS).")
    add_bullet(doc, "IDE recomendada: ", "Android Studio (versión compatible con AGP 9.5.3 y Kotlin 2.5.0) con plugin Kotlin Multiplatform.")
    add_bullet(doc, "Java & Android SDK: ", "JDK 11 o superior, Android SDK Platform 37 (compilación) y dispositivo/emulador Android API 29+ (Android 10 o superior).")
    add_bullet(doc, "Python (opcional, solo para regenerar ETL o documentación): ", "Python 3.10+ con paquetes python-docx, matplotlib y pywin32.")

    add_h2(doc, "7.2 Instalación Paso a Paso")
    add_code_block(
        doc,
        "# 1. Clonar el repositorio oficial\n"
        "git clone https://github.com/HCA-3/Bogotura.git BogoRuta\n"
        "cd BogoRuta\n\n"
        "# 2. Ejecutar toda la suite de pruebas unitarias (5 suites en shared)\n"
        "./gradlew :shared:testAndroidHostTest\n\n"
        "# 3. Compilar el APK de depuración para Android\n"
        "./gradlew :androidApp:assembleDebug\n\n"
        "# 4. Compilar APK de producción endurecido con R8\n"
        "./gradlew :androidApp:assembleRelease\n\n"
        "# 5. (Opcional) Regenerar catálogos Kotlin desde las bases limpias de Bogotá\n"
        "python scripts/etl/etl_bogota_data.py",
    )

    add_h2(doc, "7.3 Ejecución desde Android Studio")
    add_bullet(doc, "Paso 1: ", "Abrir Android Studio → File → Open → seleccionar la carpeta C:\\Users\\dsant\\Desktop\\BogoRuta.")
    add_bullet(doc, "Paso 2: ", "Esperar la sincronización automática de Gradle (Gradle Sync). Verificar que el archivo local.properties apunte a tu Android SDK.")
    add_bullet(doc, "Paso 3: ", "En la barra superior seleccionar la configuración de ejecución 'androidApp' y elegir un emulador (AVD API 29+) o teléfono físico conectado por USB con Depuración USB habilitada.")
    add_bullet(doc, "Paso 4: ", "Presionar el botón Run (▶). La aplicación abrirá directamente en la pantalla de Rutas con el recorrido predeterminado Universidad Católica de Colombia → Aeropuerto Internacional El Dorado.")

    add_h2(doc, "7.4 Solución Rápida de Problemas Comunes")
    add_styled_table(
        doc,
        ["Situación / Mensaje", "Causa Probable", "Solución Recomendada"],
        [
            ("iosSimulatorArm64Test disabled on Windows", "Las pruebas de simulador iOS requieren macOS.", "Normal en Windows; ejecutar :shared:testAndroidHostTest o agregar kotlin.native.ignoreDisabledTargets=true."),
            ("SDK location not found", "Falta ruta del Android SDK en local.properties.", "Crear local.properties con sdk.dir=C\\:\\\\Users\\\\<usuario>\\\\AppData\\\\Local\\\\Android\\\\Sdk."),
            ("No conectado a internet al probar la app", "El dispositivo/emulador está en modo avión.", "BogoRuta funciona 100% offline: todas las capas de Bogotá están embebidas y no requiere red."),
        ],
        [1.8, 2.0, 2.7],
    )

    doc.add_page_break()

    # ==================================================================
    # CAPÍTULO 8: MANUAL DE USUARIO FINAL
    # ==================================================================
    add_h1(doc, "8. Manual de Usuario Final — Guía Completa Paso a Paso")
    add_body(
        doc,
        "Este manual explica de forma clara y detallada cómo utilizar cada pantalla, control, indicador y capa visual de BogoRuta "
        "para planificar desplazamientos más seguros, legales, económicos y eficientes en Bogotá D.C.",
    )

    add_h2(doc, "8.1 Arranque Inicial (Autores y Términos), Barra Superior y Ajustes")
    add_bullet(doc, "Pantalla Inicial Obligatoria (Paso 1 — Autores y T&C): ", "Al abrir BogoRuta por primera vez se presentan los autores del proyecto (David Santiago Castelblanco Artunduaga y la asesora Ing. Francy Rocío Castellanos Oviedo, Universidad Católica de Colombia), los Términos y Condiciones, la Política de Privacidad (Ley 1581 de 2012) y las atribuciones OpenStreetMap ODbL. Puedes elegir idioma y tema desde la parte superior, leer el texto completo y marcar la casilla de consentimiento expreso para continuar al Paso 2 (configuración rápida del vehículo).")
    add_bullet(doc, "Identidad y Pico y Placa en Barra Superior: ", "Muestra el logotipo oficial de BogoRuta y la píldora interactiva verde/roja de Pico y Placa que enlaza a la pestaña Vehículo.")
    add_bullet(doc, "Panel de Ajustes (Temas, 5 Idiomas + Sistema, Privacidad y Legal): ", "Accesible desde el botón 'Ajustes' en la barra superior o desde la tarjeta de configuración en Vehículo. Permite cambiar al instante entre 4 temas (Sistema, Claro, Oscuro, Alto Contraste), elegir idioma automático del sistema o cualquiera de los 5 idiomas principales (Español, English, Português, Français, Deutsch) sincronizando también la voz TTS, y consultar en cualquier momento Términos y Autores.")
    add_bullet(doc, "Barra de Navegación Inferior (5 pestañas): ", "Rutas (mapa híbrido OSRM/Nominatim y conducción GPS), Flota (coordinador CVRPTW multi-vehículo), Datos (observatorio abierto), Vehículo (placa, energía, privacidad y ajustes) y Motor (laboratorio BSRE y auditoría).")

    add_h2(doc, "8.2 Pestaña 'Rutas' — Planificador Map-First, Voz es-CO y Reportes")
    add_h3(doc, "Paso 1: Elegir Origen, Destino, Favoritos o Mi Ubicación GPS")
    add_body(
        doc,
        "Toca ORIGEN o DESTINO para buscar cualquiera de los 44 nodos estratégicos de Bogotá. También puedes pulsar "
        "'⌖ Mi Ubicación GPS' para detectar automáticamente tu ubicación real en Bogotá y asignar el nodo más cercano como origen, "
        "o tocar los lugares favoritos (★ U. Católica, ★ Aeropuerto, ★ Parque 93, ★ Plaza Bolívar, ★ Salitre, ★ Unicentro) y los "
        "5 corredores rápidos de la tesis.",
    )

    add_h3(doc, "Paso 2: Mapa Híbrido (OSM Real | Vectorial Offline) y Auto-Zoom")
    add_body(
        doc,
        "En la parte superior central del mapa puedes alternar en un toque entre 'OSM Real' (calles reales de Bogotá sobre HTTPS "
        "con auto-zoom automático a tu ruta y punto azul GPS) y 'Vectorial' (100% offline con Cerros Orientales). En la barra "
        "inferior del mapa activas o desactivas las 6 capas: Cámaras (128), IPAT, Obras PMT, TransMilenio, Ciclovía y CGT.",
    )

    add_h3(doc, "Paso 3: Reportar Incidentes Ciudadanos y Modo Conducción Activa con Voz")
    add_bullet(doc, "Reportes en vivo (⚠ Reportar): ", "Publica Huecos, Choques, Inundaciones o Cierres Viales en cualquier nodo; el motor BSRE recalcula la ruta al instante y marca el incidente en rojo sobre el mapa.")
    add_bullet(doc, "Iniciar Navegación (▶ INICIAR NAVEGACIÓN): ", "Activa la pantalla completa de conducción de alto contraste con escudo de velocidad límite / Cámara Salvavidas, botones ergonómicos de 48 dp en zona del pulgar y lectura automática por voz offline en español Colombia (🔊 Voz / 🔇 Mudo).")
    add_bullet(doc, "Costos en COP y Comparativa BSRE: ", "La tarjeta de resultados muestra ETA (con demora BPR), Seguridad (/100), Pavimento ICP, Cámaras, consumo energético en COP y ahorro frente a la ruta convencional 'Solo Tiempo'.")

    add_h2(doc, "8.3 Pestaña 'Flota' — Coordinación Multi-Vehículo CVRPTW + 2-Opt")
    add_bullet(doc, "Mapa Multi-Color de Flota: ", "Muestra en tiempo real las rutas de todos los vehículos habilitados en colores distintos (con leyenda y auto-zoom) sobre OSM Real o Vectorial.")
    add_bullet(doc, "Capacidad 2D, Ventanas Horarias y 2-Opt: ", "Cada tarjeta presenta barras duales de ocupación de peso (kg) y volumen (m³), secuencia horaria estimada (HH:MM ✓ en ventana), bloqueo automático por Pico y Placa, ahorro en km de la optimización 2-Opt y desglose de costos operativos en COP.")
    add_bullet(doc, "Gestión y Exportación: ", "Usa '+ Vehículo' (peso, volumen, COP/h, placa y tipo), '+ Entrega' (kg, m³, ventana horaria y destino) y '📤 Compartir Manifiesto de Flota' para enviarlo por WhatsApp o correo.")

    add_h2(doc, "8.3 Pestaña 'Datos' — Observatorio de Datos Abiertos")
    add_body(
        doc,
        "Permite consultar directamente las bases oficiales de Bogotá integradas en la aplicación. En la cabecera se presentan los "
        "indicadores globales (199.143 siniestros IPAT, 128 Cámaras, 152 Estaciones TM y 45 Variables). Selecciona cualquiera de las "
        "6 categorías (Cámaras SDM, Siniestros IPAT, TransMilenio, Obras PMT, Ciclovía, Aforos CGT) y utiliza el cuadro de texto "
        "para filtrar por avenida, dirección o localidad. En Siniestros IPAT podrás visualizar además el gráfico de barras con el "
        "Top 10 de localidades y los 30 clústeres espaciales de mayor riesgo.",
    )

    add_h2(doc, "8.4 Pestaña 'Vehículo' — Configuración de Placa, Energía y Privacidad")
    add_bullet(doc, "Placa Visual y Selector de Dígito (0–9): ", "Toca el último dígito de tu placa. Los dígitos sombreados en rojo indican restricción vigente para el escenario horario activo.")
    add_bullet(doc, "Tipo de Vehículo y Matriz Energética: ", "Elige entre Gasolina, Diésel, Híbrido, Eléctrico, Motocicleta o Carga Urbana. Los vehículos exentos muestran la etiqueta verde 'Exento PyP'.")
    add_bullet(doc, "Permisos y Modo Privacidad: ", "Activa 'Pico y Placa Solidario' si cuentas con permiso distrital, 'Evitar Peajes' para penalizar corredores con peaje, o 'Modo Privacidad (Ley 1581)' para ocultar el dígito en pantalla y proteger tu privacidad visual.")
    add_bullet(doc, "Simulador de Horario y Día: ", "Permite probar inmediatamente cómo cambia la habilitación de tu vehículo en días pares, impares, horario nocturno o domingo de Ciclovía.")

    add_h2(doc, "8.5 Pestaña 'Motor' — Laboratorio BSRE, Benchmark y Auditoría")
    add_bullet(doc, "Calibrador de Pesos w_i en Vivo: ", "Mueve cualquiera de los 6 deslizadores (Tiempo, Seguridad, Pavimento, Cámaras, Energía, Distancia) para personalizar el peso relativo (%) de la función matemática. Al volver a la pestaña Rutas verás la ruta recalculada en tiempo real con tus pesos. Usa el botón 'Restablecer pesos' para volver al perfil predefinido.")
    add_bullet(doc, "Evaluación Experimental de Corredores Críticos: ", "Compara simultáneamente Solo Tiempo vs BSRE Equilibrada vs BSRE Segura en los 4 corredores de la tesis. Toca 'Ver en mapa →' en cualquier corredor para cargarlo inmediatamente en la pestaña Rutas.")
    add_bullet(doc, "Panel de Auditoría de Seguridad e Integridad: ", "Muestra en tiempo real el estado (4/4 OK) de la geovalla WGS84, la integridad del grafo vial, los invariantes numéricos BSRE y el cumplimiento OWASP MASVS / Ley 1581.")

    # ==================================================================
    # CAPÍTULO 9: PRUEBAS Y TRAZABILIDAD GIT
    # ==================================================================
    add_h1(doc, "9. Estrategia de Pruebas Unitarias, Verificación y Trazabilidad Git")
    add_body(
        doc,
        "Todas las capas críticas cuentan con verificación automatizada ejecutada con Gradle (:shared:testAndroidHostTest) "
        "y empaquetado verificado del APK Android (:androidApp:assembleDebug) con resultado BUILD SUCCESSFUL.",
    )

    add_styled_table(
        doc,
        ["Suite de Pruebas", "Capa Verificada", "Casos Clave Validados"],
        [
            ("BogotaMobilityRepositoryTest", "Datos / Repo", "Integridad de 128 cámaras, 152 TM, 20 CGT, 16 Ciclovía, 8 PMT, 30 hotspots, 199.143 IPAT, 44 nodos y 158 arcos."),
            ("PicoYPlacaEvaluatorTest", "Dominio", "Reglas días pares/impares, bloqueo 06:00–21:00, Park & Ride y exenciones Eléctrico/Híbrido/Moto/Solidario/Noche."),
            ("BsreRoutingEngineTest", "Dominio", "Rutas multicriterio válidas, mayor seguridad en Safe Routing, menor cámara en Sin Multas, menor CO₂ en EV y 4 benchmarks."),
            ("FleetAndIncidentsTest", "Dominio / UX", "CVRPTW 2D (kg + m³), ventanas horarias, Pico y Placa en flota, 2-Opt, costos COP, incidentes dinámicos, GPS, persistencia y exportación."),
            ("BogoRutaViewModelTest", "Presentación", "Inicialización de StateFlow, SwapEndpoints, autoactivación capa Ciclovía, cambio de perfil y navegación entre pestañas."),
            ("SecurityHardeningTest", "Seguridad", "Sanitización contra caracteres maliciosos, geovalla WGS84, pesos NaN/Infinity, PrivacyMasker y auditoría 4/4 OK."),
            ("BogoRutaV3FunctionalTest", "Funcional v3.0", "PersistenceCodec (flotas/pedidos/incidentes), onboarding, anclaje Nominatim, filtro de vehículo en flota y auto-avance GPS en vivo."),
            ("BogoRutaPreferencesAndLegalTest", "Legal / i18n v3.1", "Resolución de 4 temas Material 3, detección del sistema + 5 idiomas, aceptación versionada de T&C y persistencia."),
        ],
        [1.95, 1.05, 3.50],
    )

    commits = get_git_commits()
    if commits:
        add_h2(doc, "9.1 Trazabilidad de Commits en GitHub (https://github.com/HCA-3/Bogotura.git)")
        add_styled_table(doc, ["Hash", "Fecha", "Mensaje del Commit"], commits, [0.85, 0.95, 4.70])

    # ==================================================================
    # CAPÍTULO 10: FAQ, LIMITACIONES Y HOJA DE RUTA
    # ==================================================================
    add_h1(doc, "10. Preguntas Frecuentes (FAQ), Limitaciones y Hoja de Ruta")
    add_bullet(doc, "¿BogoRuta requiere conexión a internet o API Keys pagas? ", "No. Toda la cartografía vectorial, el motor BSRE y las capas oficiales de Bogotá se ejecutan localmente de forma gratuita y offline.")
    add_bullet(doc, "¿Por qué no incluye velocidad GPS segundo a segundo de todos los carros ni fases semafóricas en vivo? ", "Como se documentó en la Sección 6.2 de la tesis, el Floating Car Data masivo es propietario (Google/Waze) y la red de semáforos inteligentes SCADA de la SDM es cerrada por ciberseguridad. BogoRuta resuelve esto científicamente mediante la curva BPR calibrada por franja horaria y frentes PMT.")
    add_bullet(doc, "¿Coordina múltiples vehículos con capacidad de almacenamiento? ", "Sí. La pestaña 'Flota' resuelve CVRPTW + 2-Opt con capacidad 2D (peso kg y volumen m³), ventanas horarias, Pico y Placa, costos COP, mapa multi-color sobre calles reales (OSRM), filtro por vehículo y exportación de manifiesto.")

    add_h2(doc, "10.1 Hoja de Ruta de Evolución (Fase 2 — Producción a Gran Escala)")
    add_styled_table(
        doc,
        ["Módulo Futuro", "Descripción Técnica", "Valor Agregado"],
        [
            ("Publicación Google Play / App Store", "Cambio de applicationId, firma Release (.aab), política de privacidad en GitHub Pages y compilación iOS nativa en Xcode (MapKit/CoreLocation).", "Distribución pública masiva en tiendas oficiales Android e iOS."),
            ("Backend Colaborativo en la Nube", "Sincronización multiusuario de reportes ciudadanos en tiempo real con autenticación OAuth2/MFA y cifrado TLS 1.3 (RSEG-08).", "Alertas compartidas entre toda la comunidad de conductores de Bogotá."),
            ("Instancia Propia OSRM / Valhalla", "Despliegue de motor propio con Custom Costing BSRE sobre toda la malla vial OSM + IDECA sin límites de servidores comunitarios.", "Escalabilidad empresarial para miles de flotas simultáneas."),
        ],
        [1.65, 2.65, 2.20],
    )

    # ==================================================================
    # CAPÍTULO 11: GLOSARIO Y REFERENCIAS
    # ==================================================================
    add_h1(doc, "11. Glosario Técnico y Referencias Oficiales")
    add_styled_table(
        doc,
        ["Término / Sigla", "Definición"],
        [
            ("BSRE", "Bogotá Smart Routing Engine — Motor de ruteo multicriterio formulado en el trabajo de grado."),
            ("Curva BPR", "Bureau of Public Roads: función T = T_0 [1 + alpha (V/C)^beta] que modela demoras por congestión vehicular."),
            ("ICP / PCI", "Índice de Condición de Pavimento (0 a 100), indicador de estado superficial de la calzada."),
            ("IPAT / SIGAT", "Informe Policial de Accidentes de Tránsito / Sistema de Información Geográfica de Accidentes de Tránsito (SDM)."),
            ("PMT", "Plan de Manejo de Tránsito autorizado por la SDM para obras de infraestructura (Metro L1, IDU)."),
            ("KMP / UDF", "Kotlin Multiplatform / Unidirectional Data Flow (flujo de estado reactivo hacia la UI y eventos hacia el ViewModel)."),
            ("OWASP MASVS", "Estándar internacional de verificación de seguridad para aplicaciones móviles."),
            ("Ley 1581 de 2012", "Régimen General de Protección de Datos Personales (Habeas Data) vigente en Colombia."),
        ],
        [1.35, 5.15],
    )

    add_body(
        doc,
        "Fuentes oficiales consultadas y verificadas: IDECA (Catastro Bogotá — POT Decreto 555 de 2021), Secretaría Distrital de "
        "Movilidad (SDM — SIMUR, Cámaras Salvavidas, Histórico IPAT y Aforos CGT), TransMilenio S.A. (Geoportal SIG), "
        "Instituto de Desarrollo Urbano (IDU), IDRD (Ciclovía Recreativa), Agencia Nacional de Seguridad Vial (ANSV), "
        "OpenStreetMap Foundation y documentación oficial de Kotlin Multiplatform, Jetpack Compose y OWASP MASVS.",
        bold_prefix="Referencias: ",
    )

    doc.save(DOCX_PATH)
    print(f"Word generado exitosamente: {DOCX_PATH}")

    # Exportación a PDF con Microsoft Word COM
    import pythoncom
    import win32com.client
    pythoncom.CoInitialize()
    word = win32com.client.DispatchEx("Word.Application")
    word.Visible = False
    try:
        word_doc = word.Documents.Open(os.path.abspath(DOCX_PATH))
        word_doc.SaveAs(os.path.abspath(PDF_PATH), FileFormat=17)  # 17 = wdFormatPDF
        pages = word_doc.ComputeStatistics(2)  # 2 = wdStatisticPages
        word_doc.Close(False)
        print(f"PDF generado exitosamente: {PDF_PATH} ({pages} páginas)")
    finally:
        word.Quit()
        pythoncom.CoUninitialize()


if __name__ == "__main__":
    build_document()
