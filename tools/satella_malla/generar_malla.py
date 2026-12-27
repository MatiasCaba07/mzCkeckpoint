#!/usr/bin/env python3
"""Satella: malla para Blockbench reproducida a partir de la hoja de referencia (tools/satella_referencia.png).
Documentacion de rasgos y proceso: ver ../../SATELLA_FIDELIDAD.md. Geometria: mallas suaves con secciones casi rectangulares (medidas de frente/perfil de la hoja).
Textura: cada texel de la textura se obtiene proyectando la posicion 3D de ese texel sobre la vista correspondiente de la hoja (frente / espalda / perfil / primer plano
del rostro), promediada en celdas del tamaño de un pixel de la hoja (aspecto pixel-art). Salida: Satella_malla.bbmodel, Satella_malla_textura.png y /tmp/malla_prev.json."""
import numpy as np, json, uuid, base64, io, math
from PIL import Image, ImageFilter

REFIMG = Image.open("tools/satella_referencia.png").convert("RGB")
REF = np.asarray(REFIMG.filter(ImageFilter.BoxBlur(2))).astype(float)
U, Y0 = 13.28, 148.3                       # px de la hoja por unidad y y del tope de la capucha (35 unidades de alto)
CF, CB, CS = 465.0, 795.0, 637.0           # centros x (frente, espalda, perfil)
CLX, CLY, CLSX, CLSY = 1014.0, 31.7, 23.2, 26.9   # primer plano: centro x, y del tope, px/unidad en x e y
TW = TH = 512
tex = np.zeros((TH, TW, 4), np.uint8); tex[...] = (30, 24, 44, 255)

def samp(ix, iy):
    ix = int(np.clip(ix, 0, REF.shape[1] - 1)); iy = int(np.clip(iy, 0, REF.shape[0] - 1)); return REF[iy, ix]
def ref_color(x, y, z, nx, nz, close=False):
    """color de la hoja para el punto 3D (x east+, y arriba, z norte=frente -z). Vista elegida por la normal de la superficie."""
    if nz < -0.45:
        if close: return samp(CLX - x * CLSX, CLY + (35 - y) * CLSY)
        return samp(CF - x * U, Y0 + (35 - y) * U)
    if nz > 0.45: return samp(CB + x * U, Y0 + (35 - y) * U)
    c = samp(CS + z * U, Y0 + (35 - y) * U)
    if c[0] > 120 and c[1] > 90 and c[2] < 110 and c[0] > c[2] + 50: c = np.array([30., 24., 44.])      # el broche visto de canto en el perfil no va en el costado
    return c

# ---- geometria ----
NEXP = 6.0
_cache = {}
def _perim(a, b, n):
    k = (round(a, 3), round(b, 3), n)
    if k not in _cache:
        th = np.linspace(0, 2 * math.pi, 4097); x = np.sign(np.sin(th)) * np.abs(np.sin(th)) ** (2 / n) * a; z = -np.sign(np.cos(th)) * np.abs(np.cos(th)) ** (2 / n) * b
        d = np.concatenate([[0], np.cumsum(np.hypot(np.diff(x), np.diff(z)))]); _cache[k] = (x, z, d / d[-1])
    return _cache[k]
def pt_u(u, a, b):
    x, z, f = _perim(a, b, NEXP); u %= 1.0; return float(np.interp(u, f, x)), float(np.interp(u, f, z))
meshes = []; groups = {}
def new_mesh(name, grp): m = {"name": name, "v": {}, "f": [], "grp": grp}; meshes.append(m); return m
def addv(m, p): k = "v%d" % len(m["v"]); m["v"][k] = [round(float(t), 4) for t in p]; return k
def tri(m, a, b, c, ua, ub, uc): m["f"].append(([a, b, c], [ua, ub, uc]))

def interp(rings, y):
    ys = [r[0] for r in rings]; return [float(np.interp(y, ys, [r[k] for r in rings])) for k in (1, 2, 3, 4)]   # a, b, cx, cz

def loft(name, grp, rings, segs, reg, ppu, skip=None, cap_top=False, cap_bottom=False):
    m = new_mesh(name, grp); x0, y0, w = reg; ytop = rings[-1][0]
    vid = [[None] * segs for _ in rings]
    for j, (y, a, b, cx, cz) in enumerate(rings):
        for i in range(segs):
            px, pz = pt_u(i / segs, a, b); vid[j][i] = addv(m, (cx + px, y, cz + pz))
    for j in range(len(rings) - 1):
        for i in range(segs):
            i2 = (i + 1) % segs; ym = (rings[j][0] + rings[j + 1][0]) / 2
            if skip:
                a, b, cx, cz = interp(rings, ym); px, pz = pt_u((i + .5) / segs, a, b)
                if skip(px, pz, a, ym): continue
            va, vb = y0 + (ytop - rings[j][0]) * ppu, y0 + (ytop - rings[j + 1][0]) * ppu; ua, ub = x0 + w * i / segs, x0 + w * (i + 1) / segs
            p00, p10, p01, p11 = vid[j][i], vid[j][i2], vid[j + 1][i], vid[j + 1][i2]
            tri(m, p00, p10, p01, (ua, va), (ub, va), (ua, vb)); tri(m, p10, p11, p01, (ub, va), (ub, vb), (ua, vb))
    for cap, jj in ((cap_top, len(rings) - 1), (cap_bottom, 0)):
        if cap:
            y, a, b, cx, cz = rings[jj]; c = addv(m, (cx, y, cz)); uc = (x0 + w / 2, y0 + (ytop - y) * ppu)
            for i in range(segs):
                i2 = (i + 1) % segs; ua, ub = x0 + w * i / segs, x0 + w * (i + 1) / segs
                if jj: tri(m, vid[jj][i], vid[jj][i2], c, (ua, uc[1]), (ub, uc[1]), uc)
                else: tri(m, vid[jj][i2], vid[jj][i], c, (ub, uc[1]), (ua, uc[1]), uc)
    return m

def paint(reg, rings, nrows, ppu, cell, close=False, stripe_fn=None):
    x0, y0, w = reg; ytop = rings[-1][0]
    for cy in range(0, nrows, cell):
        yy = ytop - (cy + cell / 2) / ppu
        a, b, cx, cz = interp(rings, yy)
        for cxp in range(0, w, cell):
            px, pz = pt_u((cxp + cell / 2) / w, a, b); X, Z = cx + px, cz + pz
            nx, nz = px / a, pz / b
            col = ref_color(X, yy, Z, nx, nz, close)
            tex[y0 + cy:y0 + cy + cell, x0 + cxp:x0 + cxp + cell, :3] = np.clip(col, 0, 255).astype(np.uint8)

PPU = 8
# TUNICA
ROBE = [(0.0, 6.0, 4.0, 0, -0.5), (4.0, 5.8, 3.9, 0, -0.4), (9.0, 5.5, 3.5, 0, -0.2), (14.5, 5.0, 3.0, 0, 0), (17.0, 4.4, 2.8, 0, 0), (20.0, 3.8, 2.6, 0, 0),
        (24.5, 3.6, 2.6, 0, 0), (25.3, 5.6, 3.4, 0, 0), (26.6, 5.6, 3.4, 0, 0), (27.1, 3.6, 2.9, 0, 0), (27.8, 2.6, 2.4, 0, 0), (28.4, 2.4, 2.3, 0, 0)]
R_ROBE = (0, 0, 256)
loft("tunica", "Cuerpo", ROBE, 32, R_ROBE, PPU); paint(R_ROBE, ROBE, int(ROBE[-1][0] * PPU), PPU, 4)
# MANGAS (una malla por brazo)
SLV = [(15.7, 1.65, 2.4, 0, 0), (17.5, 1.55, 2.35, 0, 0), (20.0, 1.5, 2.3, 0, 0), (22.8, 1.5, 2.25, 0, 0), (25.3, 1.6, 2.2, 0, 0)]
R_SLV = (256, 0, 256); sl = []
for side in (1, -1):
    rr = [(y, a, b, side * 5.0, cz) for (y, a, b, _, cz) in SLV]; sl.append(rr)
    loft("manga_" + ("izq" if side > 0 else "der"), "Brazos", rr, 24, R_SLV, PPU, cap_bottom=True)
# la textura de la manga se pinta con el brazo del lado -x (la misma textura sirve al otro por simetria)
def paint_sleeve(reg, rings, ppu, cell):
    x0, y0, w = reg; ytop = rings[-1][0]
    for cy in range(0, int((ytop - rings[0][0]) * ppu), cell):
        yy = ytop - (cy + cell / 2) / ppu; a, b, cx, cz = interp(rings, yy)
        for cxp in range(0, w, cell):
            px, pz = pt_u((cxp + cell / 2) / w, a, b); nz = pz / b
            X = cx + px
            if cx > 0: X = -(cx + px)              # mismo aspecto para ambos lados: se toma del lado de la imagen donde cae la manga (+x = izquierda de la imagen)
            col = ref_color(cx + px, yy, cz + pz, px / a, nz)
            tex[y0 + cy:y0 + cy + cell, x0 + cxp:x0 + cxp + cell, :3] = np.clip(col, 0, 255).astype(np.uint8)
paint_sleeve(R_SLV, sl[0], PPU, 4)
# CAPUCHA (con abertura frontal) y CABEZA
HOOD = [(26.9, 5.2, 4.5, 0, -1.0), (29.5, 5.0, 4.5, 0, -1.1), (31.5, 4.2, 4.5, 0, -1.1), (33.0, 3.5, 4.2, 0, -1.0), (34.6, 3.2, 3.9, 0, -0.8), (35.0, 3.1, 3.8, 0, -0.8)]
R_HOOD = (256, 96, 256)
loft("capucha", "Cabeza", HOOD, 32, R_HOOD, PPU, skip=lambda px, pz, a, y: pz < 0 and abs(px) < 0.78 * a and 27.7 < y < 33.8, cap_top=True)
paint(R_HOOD, HOOD, int((35 - 26.9) * PPU), PPU, 4, close=True)
HEAD = [(27.9, 2.3, 2.5, 0, -1.7), (29.0, 3.0, 3.3, 0, -1.7), (31.0, 3.3, 3.5, 0, -1.7), (32.6, 3.2, 3.4, 0, -1.7), (33.6, 2.5, 2.7, 0, -1.7), (34.1, 1.3, 1.5, 0, -1.7)]
R_HEAD = (0, 232, 256)
loft("cabeza", "Cabeza", HEAD, 32, R_HEAD, PPU, cap_top=True)
paint(R_HEAD, HEAD, int((34.1 - 27.9) * PPU) + 4, PPU, 2, close=True)
# MECHONES (cintas)
def ribbon(name, side, ux):
    m = new_mesh(name, "Cabello"); steps = 6; rows = []
    y_top, y_bot = 31.0, 17.4 if side < 0 else 17.9
    for k in range(steps + 1):
        f = k / steps; y = y_top + (y_bot - y_top) * f; xc = side * (3.45 + 0.25 * f); z = -4.4 + 0.5 * f; w = (2.1 + (0.7 - 2.1) * f) / 2
        rows.append((addv(m, (xc - w, y, z)), addv(m, (xc + w, y, z)), y, xc, w, z))
        v = 232 + int(f * 118)
        for xx in range(36):                            # textura de la cinta: color de la hoja en (x,y)
            X = xc - w + (xx + .5) / 36 * 2 * w
            tex[v:v + 20, ux + xx, :3] = np.clip(samp(CF - X * U, Y0 + (35 - y) * U), 0, 255).astype(np.uint8)
    for k in range(steps):
        a, b = rows[k], rows[k + 1]; va, vb = 232 + int(k / steps * 118), 232 + int((k + 1) / steps * 118)
        tri(m, a[0], a[1], b[0], (ux, va), (ux + 36, va), (ux, vb)); tri(m, a[1], b[1], b[0], (ux + 36, va), (ux + 36, vb), (ux, vb))
ribbon("mechon_der", -1, 256); ribbon("mechon_izq", 1, 332)
# MANOS Y BROCHES
def box(name, grp, x0, x1, y0, y1, z0, z1, uvb, col):
    m = new_mesh(name, grp); P = {}
    for ix, X in enumerate((x0, x1)):
        for iy, Y in enumerate((y0, y1)):
            for iz, Z in enumerate((z0, z1)): P[(ix, iy, iz)] = addv(m, (X, Y, Z))
    ux, uy = uvb; tex[uy:uy + 8, ux:ux + 8, :3] = np.clip(col, 0, 255).astype(np.uint8)
    for q in (((0,0,0),(1,0,0),(1,1,0),(0,1,0)), ((1,0,1),(0,0,1),(0,1,1),(1,1,1)), ((0,0,1),(0,0,0),(0,1,0),(0,1,1)), ((1,0,0),(1,0,1),(1,1,1),(1,1,0)), ((0,1,0),(1,1,0),(1,1,1),(0,1,1)), ((0,0,1),(1,0,1),(1,0,0),(0,0,0))):
        a, b, c, d = [P[t] for t in q]; uv = [(ux + 1, uy + 1), (ux + 7, uy + 1), (ux + 7, uy + 7), (ux + 1, uy + 7)]
        tri(m, a, b, c, uv[0], uv[1], uv[2]); tri(m, a, c, d, uv[0], uv[2], uv[3])
hand = samp(CF + 5.0 * U, Y0 + (35 - 15.0) * U)
box("mano_der", "Brazos", -6.2, -3.9, 14.4, 15.75, -1.2, 1.4, (440, 0), hand); box("mano_izq", "Brazos", 3.9, 6.2, 14.4, 15.75, -1.2, 1.4, (440, 12), hand)
gold, gold_d = np.array([226, 182, 90.]), np.array([158, 112, 48.])
for sx in (-1, 1):
    box("broche_h", "Accesorios", sx * 1.45 - 0.65, sx * 1.45 + 0.65, 25.35, 25.9, -3.85, -3.3, (440, 24), gold)
    box("broche_v", "Accesorios", sx * 1.45 - 0.25, sx * 1.45 + 0.25, 25.0, 26.25, -3.85, -3.3, (440, 36), gold_d)

# ---- salida ----
im = Image.fromarray(tex, "RGBA"); im.save("Satella_malla_textura.png")
elements = []; grp_ids = {}
for m in meshes:
    fa = {"f%d" % k: {"vertices": vs, "uv": {v: [round(u[0], 2), round(u[1], 2)] for v, u in zip(vs, uvs)}, "texture": 0} for k, (vs, uvs) in enumerate(m["f"])}
    uid = str(uuid.uuid4()); grp_ids.setdefault(m["grp"], []).append(uid)
    elements.append({"name": m["name"], "type": "mesh", "uuid": uid, "color": 0, "export": True, "visibility": True, "locked": False, "origin": [0, 0, 0], "rotation": [0, 0, 0], "vertices": m["v"], "faces": fa})
outliner = [{"name": g, "origin": [0, 0, 0], "color": 0, "uuid": str(uuid.uuid4()), "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": ids} for g, ids in grp_ids.items()]
buf = io.BytesIO(); im.save(buf, "PNG")
out = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "Satella", "model_identifier": "satella", "visible_box": [1, 1, 0], "variable_placeholders": "",
       "resolution": {"width": TW, "height": TH}, "elements": elements, "outliner": outliner,
       "textures": [{"path": "", "name": "satella.png", "folder": "", "namespace": "", "id": "0", "width": TW, "height": TH, "uv_width": TW, "uv_height": TH, "particle": False, "render_mode": "default",
                     "render_sides": "double", "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True, "saved": True,
                     "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
json.dump(out, open("Satella_malla.bbmodel", "w"))
json.dump({"meshes": [{"name": m["name"], "v": m["v"], "f": m["f"]} for m in meshes]}, open("/tmp/malla_prev.json", "w"))
print(len(meshes), "mallas", sum(len(m["f"]) for m in meshes), "triangulos")
