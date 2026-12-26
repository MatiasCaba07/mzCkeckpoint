#!/usr/bin/env python3
"""Satella como MALLA suave (Blockbench .bbmodel), dibujada a mano por codigo (sin usar imagenes de la hoja).
Medidas tomadas de la hoja de referencia del usuario: 35 unidades (1/16 bloque) de alto, capucha ahusada con abertura frontal, cabello lavanda con flequillo
y dos mechones largos, ojos violeta, hombros anchos, mangas largas con mano palida, tunica larga acampanada con vetas violeta, dos broches dorados.
Salida: Satella_malla.bbmodel (+ textura PNG). Una malla NO se puede cargar en el mod tal cual (el mod solo dibuja cubos)."""
import numpy as np, json, uuid, base64, io, math, sys
from PIL import Image

TW = TH = 512
rng = np.random.default_rng(5)
tex = np.zeros((TH, TW, 4), np.uint8); tex[...] = (30, 24, 44, 255)
ROBE = np.array([31, 25, 46.]); ROBE_L = np.array([42, 33, 64.]); ROBE_D = np.array([20, 15, 32.])
TR1 = np.array([112, 78, 178.]); TR2 = np.array([80, 54, 132.])
SKIN = np.array([246, 230, 232.]); SKIN_S = np.array([222, 200, 214.]); BLUSH = np.array([240, 184, 200.])
HAIR = [np.array(c, float) for c in ((246, 242, 255), (222, 214, 244), (190, 180, 224), (160, 148, 204))]
GOLD = np.array([230, 186, 92.]); GOLD_D = np.array([160, 114, 48.])
EYE = [np.array(c, float) for c in ((42, 26, 74), (96, 62, 176), (140, 100, 224), (186, 150, 246))]

NEXP = 2.6
_cache = {}
def _perim(a, b, n):
    k = (round(a, 3), round(b, 3), n)
    if k not in _cache:
        th = np.linspace(0, 2 * math.pi, 4097); x = np.sign(np.sin(th)) * np.abs(np.sin(th)) ** (2 / n) * a; z = -np.sign(np.cos(th)) * np.abs(np.cos(th)) ** (2 / n) * b
        d = np.concatenate([[0], np.cumsum(np.hypot(np.diff(x), np.diff(z)))]); _cache[k] = (x, z, d / d[-1])
    return _cache[k]
def pt_u(u, a, b):
    """punto de la seccion a la fraccion u del perimetro (u=0 frente, creciente hacia +x): texels uniformes en el ancho."""
    x, z, f = _perim(a, b, NEXP); u = u % 1.0
    return float(np.interp(u, f, x)), float(np.interp(u, f, z))
def ring_pt_u(u, y, a, b, cx, cz):
    x, z = pt_u(u, a, b); return (cx + x, y, cz + z)

meshes = []
def new_mesh(name): m = {"name": name, "v": {}, "f": []}; meshes.append(m); return m
def addv(m, p): k = "v%d" % len(m["v"]); m["v"][k] = [round(float(t), 4) for t in p]; return k
def tri(m, a, b, c, ua, ub, uc): m["f"].append(([a, b, c], [ua, ub, uc]))

def loft(name, rings, segs, reg, ppu, skip=None, cap_top=False, cap_bottom=False, flip=False):
    """rings: (y,a,b,cx,cz) de abajo a arriba. reg=(x0,y0,w): u=0..1 alrededor -> x0..x0+w; v: y alto -> filas (ppu px/unidad desde el anillo superior)."""
    m = new_mesh(name); x0, y0, w = reg; ytop = rings[-1][0]
    vid = [[addv(m, ring_pt_u(i / segs, *r)) for i in range(segs)] for r in rings]
    for j in range(len(rings) - 1):
        for i in range(segs):
            i2 = (i + 1) % segs
            if skip and skip(j, i, segs, rings, pt_u((i + .5) / segs, (rings[j][1] + rings[j + 1][1]) / 2, (rings[j][2] + rings[j + 1][2]) / 2), (rings[j][1] + rings[j + 1][1]) / 2): continue
            va, vb = y0 + (ytop - rings[j][0]) * ppu, y0 + (ytop - rings[j + 1][0]) * ppu
            ua, ub = x0 + w * i / segs, x0 + w * (i + 1) / segs
            p00, p10, p01, p11 = vid[j][i], vid[j][i2], vid[j + 1][i], vid[j + 1][i2]
            if flip: tri(m, p00, p01, p10, (ua, va), (ua, vb), (ub, va)); tri(m, p10, p01, p11, (ub, va), (ua, vb), (ub, vb))
            else: tri(m, p00, p10, p01, (ua, va), (ub, va), (ua, vb)); tri(m, p10, p11, p01, (ub, va), (ub, vb), (ua, vb))
    for cap, jj in ((cap_top, len(rings) - 1), (cap_bottom, 0)):
        if cap:
            r = rings[jj]; c = addv(m, (r[3], r[0], r[4])); uc = (x0 + w / 2, y0 + (ytop - r[0]) * ppu)
            for i in range(segs):
                i2 = (i + 1) % segs
                tri(m, vid[jj][i], vid[jj][i2], c, (x0 + w * i / segs, uc[1]), (x0 + w * (i + 1) / segs, uc[1]), uc) if jj else tri(m, vid[jj][i2], vid[jj][i], c, (x0 + w * (i + 1) / segs, uc[1]), (x0 + w * i / segs, uc[1]), uc)
    return m

def paint_region(reg, nrows, ppu, rings_fn, color_fn, cell=4):
    """pinta pixeles de la region con color_fn(theta, y, a, ...) en celdas de cell px (aspecto pixel-art)."""
    x0, y0, w = reg
    for cy in range(0, nrows, cell):
        for cx in range(0, w, cell):
            th = 2 * math.pi * (cx + cell / 2) / w; yy = (cy + cell / 2) / ppu
            col = color_fn(th, yy)
            tex[y0 + cy:y0 + cy + cell, x0 + cx:x0 + cx + cell, :3] = np.clip(col, 0, 255).astype(np.uint8)

def noise(): return rng.standard_normal() * 2.2

# ---------------- TUNICA (cuerpo + faldon + hombrera) ----------------
ROBE_RINGS = [(0.0, 6.3, 4.7, 0, 0.3), (3.5, 5.9, 4.3, 0, 0.2), (9.0, 5.3, 3.7, 0, 0.1), (13.0, 4.7, 3.2, 0, 0), (16.0, 4.0, 2.8, 0, 0), (19.0, 3.4, 2.5, 0, 0),
              (22.5, 3.5, 2.6, 0, 0), (24.6, 3.9, 2.8, 0, 0), (25.3, 5.6, 3.4, 0, 0), (26.6, 5.6, 3.4, 0, 0), (27.1, 3.6, 2.9, 0, 0), (27.8, 2.5, 2.3, 0, 0), (28.4, 2.3, 2.2, 0, 0)]
SEG = 32
R_ROBE = (0, 0, 256); PPU = 8
robe_ytop = ROBE_RINGS[-1][0]
def xz(th, y, rings):                         # posicion del contorno a esa altura (interpolada); th/2pi = fraccion del perimetro
    ys = [r[0] for r in rings]; a = np.interp(y, ys, [r[1] for r in rings]); b = np.interp(y, ys, [r[2] for r in rings])
    x, z = pt_u(th / (2 * math.pi), a, b); return x, z, a
def robe_color(th, yy):
    y = robe_ytop - yy; x, z, a = xz(th, y, ROBE_RINGS)
    base = ROBE + (ROBE_L - ROBE) * (0.5 + 0.5 * math.sin(x * 1.3 + y * 0.12)) * 0.35 + noise()
    front = z < -0.3; t = float(np.clip((robe_ytop - y - 6.5) / 22.0, 0, 1))   # 0 bajo los hombros -> 1 en el borde
    c = base
    if y < 24.2 and front:
        for k, (b0, sl, wd) in enumerate(((1.4, 1.0, 0.3), (2.7, 1.7, 0.3), (3.9, 2.0, 0.3))):
            if k == 2 and y > 16: continue
            if abs(abs(x) - (b0 + sl * t)) < wd: c = TR1 if ((int(y * 2) * 7 + int(abs(x) * 2) * 3 + k) % 5) else TR2
    if y < 24.2 and abs(abs(x) / a - 1) < 0.06 and abs(z) < 1.2 and y < 16: c = TR2                  # costuras laterales
    if y < 1.6 and (int(abs(x) * 1.6) % 3 != 2): c = TR1 if (int(y * 2) % 2 == 0) else TR2   # ribete del borde
    if y > 25.3 and y < 26.0 and abs(x) / a > 0.5: c = TR2                          # ribete de la hombrera
    if y > 26.6: c = ROBE_D + noise()                                                   # cuello alto oscuro
    return c
NEXP = 7.0
loft("tunica", ROBE_RINGS, SEG, R_ROBE, PPU, cap_bottom=False)
paint_region(R_ROBE, int(robe_ytop * PPU), PPU, None, robe_color)

# ---------------- MANGAS ----------------
SLV = [(15.7, 1.55, 2.4, 0, 0), (17.5, 1.5, 2.35, 0, 0), (20.0, 1.45, 2.3, 0, 0), (22.8, 1.45, 2.25, 0, 0), (25.3, 1.55, 2.2, 0, 0)]
R_SLV = (256, 0, 256); sl_top = SLV[-1][0]
def sleeve_color(th, yy):
    y = sl_top - yy; x, z, a = xz(th, y, SLV)
    c = ROBE + (ROBE_L - ROBE) * (0.5 + 0.5 * math.sin(x * 2 + y * .2)) * 0.3 + noise()
    s_ = abs(x) / a; co = -z
    if y < 17.0: c = TR1 if int(x * 3 + 20) % 4 else TR2                                  # puño
    elif s_ > 0.35 and co > -0.7 and abs(y - (23.0 - (s_ - 0.35) * 10.8)) < 0.6: c = TR1   # escalera diagonal por el borde exterior
    return c
NEXP = 6.0
for side in (-1, 1):
    rr = [(y, a, b, side * (4.95 + 0.04 * (25.3 - y) / 2), cz) for (y, a, b, _, cz) in SLV]
    loft("manga_" + ("izq" if side > 0 else "der"), rr, 20, R_SLV, PPU, cap_bottom=True, cap_top=False)
paint_region(R_SLV, int((sl_top - SLV[0][0]) * PPU), PPU, None, sleeve_color)

# ---------------- CAPUCHA ----------------
HOOD = [(26.9, 5.2, 5.0, 0, -0.6), (29.0, 5.0, 4.9, 0, -0.8), (31.0, 4.5, 4.8, 0, -0.8), (33.0, 4.0, 4.4, 0, -0.6), (34.6, 3.6, 4.0, 0, -0.4), (35.0, 3.4, 3.7, 0, -0.4)]
R_HOOD = (256, 96, 256); h_top = 35.0
def hood_skip(j, i, segs, rings, pt, a):
    y = (rings[j][0] + rings[j + 1][0]) / 2
    return pt[1] < 0 and abs(pt[0]) < 0.8 * a and 27.7 < y < 33.8
def hood_color(th, yy):
    y = h_top - yy; x, z, a = xz(th, y, HOOD); side = abs(x) / a
    c = ROBE + (ROBE_L - ROBE) * (0.5 + 0.5 * math.sin(x * 1.5 + y * .3)) * 0.4 + noise()
    if 27.6 < y < 34.2 and z < 0 and 0.8 < side < 0.87: c = TR1 if int(y * 2) % 2 else TR2     # ribete de la abertura
    if y < 28.0 and side > 0.9 and (int(y * 2) + int(abs(x) * 2)) % 3 == 0: c = TR2
    if y < 28.5 and z > -0.5 and side > 0.9 and int(y * 3) % 2: c = TR1
    return c
NEXP = 6.0
loft("capucha", HOOD, 32, R_HOOD, PPU, skip=hood_skip, cap_top=True)
paint_region(R_HOOD, int((h_top - HOOD[0][0]) * PPU), PPU, None, hood_color)

# ---------------- CABEZA (rostro + cabello) ----------------
HEAD = [(27.9, 2.2, 2.2, 0, -0.3), (29.0, 3.0, 3.1, 0, -0.3), (31.0, 3.4, 3.5, 0, -0.3), (32.6, 3.2, 3.3, 0, -0.3), (33.6, 2.4, 2.5, 0, -0.3), (34.1, 1.1, 1.3, 0, -0.3)]
R_HEAD = (0, 232, 256); hd_top = 34.1
def head_color(th, yy):
    y = hd_top - yy; x, z, a = xz(th, y, HEAD); t = x
    hair = HAIR[1] + noise() * 1.5 + (HAIR[0] - HAIR[1]) * (0.5 + 0.5 * math.sin(x * 4)) * 0.5
    face = z < 0 and abs(x) < 2.6 and y < 32.6
    if not face: return hair
    # frente de la cara: bangs arriba, ojos, boca
    bang = y > 32.0 - 0.5 * abs(math.sin(x * 1.3)) * 1.6 or abs(x) > 2.3
    if bang: return HAIR[1] if int(x * 3) % 2 else HAIR[2] * 0.0 + HAIR[0] * 0.92
    c = SKIN
    for ex in (-1.3, 1.3):
        dx, dy = (x - ex) / 0.95, (y - 30.35) / 0.9
        if dx * dx + dy * dy < 1.0:
            c = EYE[min(3, max(0, int((1 - dy) / 2 * 3.99)))]                       # iris: oscuro arriba, claro abajo
            if abs(dx) > 0.88: c = EYE[0]
            if dy > 0.55: c = EYE[0]                                                # parpado/pestaña superior
            if abs(dx + 0.4 * np.sign(ex)) < 0.17 and 0.1 < dy < 0.5: c = np.array([255, 255, 255.])   # brillo
        if abs(dx) < 1.2 and 0.95 < dy < 1.15: c = EYE[0]
    if abs(x) < 0.55 and 28.9 < y < 29.15: c = np.array([196, 142, 158.])                      # boca
    for bx in (-2.35, 2.35):
        if ((x - bx) / 0.7) ** 2 + ((y - 29.55) / 0.35) ** 2 < 1: c = BLUSH
    if y < 29.0: c = SKIN_S                                                                  # barbilla en sombra
    return c
NEXP = 4.0
loft("cabeza", HEAD, 32, R_HEAD, PPU, cap_top=True)
paint_region(R_HEAD, int((hd_top - HEAD[0][0]) * PPU) + 4, PPU, None, head_color, cell=2)

# ---------------- MECHONES (cintas) ----------------
R_HAIR = (256, 232, 120)
def ribbon(name, x_top, x_bot, y_top, y_bot, z_top, z_bot, w_top, w_bot, ux, steps=6):
    m = new_mesh(name); pv = []
    for k in range(steps + 1):
        f = k / steps; y = y_top + (y_bot - y_top) * f; x = x_top + (x_bot - x_top) * f; z = z_top + (z_bot - z_top) * f; w = (w_top + (w_bot - w_top) * f) / 2
        pv.append((addv(m, (x - w, y, z)), addv(m, (x + w, y, z)), 256 + ux * 1, 232 + int(f * 118)))
    for k in range(steps):
        a, b = pv[k], pv[k + 1]
        tri(m, a[0], a[1], b[0], (ux, a[3]), (ux + 36, a[3]), (ux, b[3])); tri(m, a[1], b[1], b[0], (ux + 36, a[3]), (ux + 36, b[3]), (ux, b[3]))
    return m
ribbon("mechon_der", -3.45, -3.7, 31.0, 17.3, -2.9, -3.75, 2.1, 0.6, 256)
ribbon("mechon_izq", 3.45, 3.7, 31.0, 17.8, -2.9, -3.75, 2.1, 0.6, 332)
for ux in (256, 332):                                                                     # textura: lavanda con vetas y punta escalonada
    for yy in range(0, 118, 4):
        for xx in range(0, 36, 4):
            f = yy / 118; col = HAIR[0] if ((xx // 4 + yy // 12) % 3) else HAIR[1]
            if xx > 20 and f > 0.4: col = HAIR[2]
            pass
            tex[232 + yy:236 + yy, ux + xx:ux + xx + 4, :3] = np.clip(col + noise(), 0, 255).astype(np.uint8)
# (los bordes de la cinta quedan en vertical; la punta oscura marca el escalon y se ve como el borde del cabello)

# ---------------- MANOS Y BROCHES (cubos como mallas) ----------------
def box(name, x0, x1, y0, y1, z0, z1, uvbase, col):
    m = new_mesh(name); P = {}
    for ix, X in enumerate((x0, x1)):
        for iy, Y in enumerate((y0, y1)):
            for iz, Z in enumerate((z0, z1)): P[(ix, iy, iz)] = addv(m, (X, Y, Z))
    ux, uy = uvbase; tex[uy:uy + 8, ux:ux + 8, :3] = np.array(col, np.uint8)
    for quad in (((0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)), ((1, 0, 1), (0, 0, 1), (0, 1, 1), (1, 1, 1)), ((0, 0, 1), (0, 0, 0), (0, 1, 0), (0, 1, 1)),
                 ((1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)), ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0))):
        a, b, c, d = [P[q] for q in quad]; uv = [(ux + 1, uy + 1), (ux + 7, uy + 1), (ux + 7, uy + 7), (ux + 1, uy + 7)]
        tri(m, a, b, c, uv[0], uv[1], uv[2]); tri(m, a, c, d, uv[0], uv[2], uv[3])
box("mano_der", -6.2, -3.9, 14.4, 15.75, -1.2, 1.4, (440, 0), SKIN); box("mano_izq", 3.9, 6.2, 14.4, 15.75, -1.2, 1.4, (440, 12), SKIN)
for sx in (-1, 1):
    box("broche_h", sx * 1.45 - 0.8, sx * 1.45 + 0.8, 25.35, 25.95, -3.85, -3.3, (440, 24), GOLD)
    box("broche_v", sx * 1.45 - 0.3, sx * 1.45 + 0.3, 25.0, 26.3, -3.85, -3.3, (440, 36), GOLD_D)

# ---------------- SALIDA ----------------
im = Image.fromarray(tex, "RGBA"); im.save("Satella_malla_textura.png")
elements = []
for m in meshes:
    fa = {}
    for k, (vs, uvs) in enumerate(m["f"]):
        fa["f%d" % k] = {"vertices": vs, "uv": {v: [round(u[0], 2), round(u[1], 2)] for v, u in zip(vs, uvs)}, "texture": 0}
    elements.append({"name": m["name"], "type": "mesh", "uuid": str(uuid.uuid4()), "color": 0, "export": True, "visibility": True, "locked": False,
                     "origin": [0, 0, 0], "rotation": [0, 0, 0], "vertices": m["v"], "faces": fa})
buf = io.BytesIO(); im.save(buf, "PNG")
out = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "Satella", "model_identifier": "satella", "visible_box": [1, 1, 0],
       "variable_placeholders": "", "resolution": {"width": TW, "height": TH}, "elements": elements, "outliner": [e["uuid"] for e in elements],
       "textures": [{"path": "", "name": "satella.png", "folder": "", "namespace": "", "id": "0", "width": TW, "height": TH, "uv_width": TW, "uv_height": TH, "particle": False,
                     "render_mode": "default", "render_sides": "double", "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False,
                     "visible": True, "internal": True, "saved": True, "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
json.dump(out, open("Satella_malla.bbmodel", "w"))
json.dump({"meshes": [{"name": m["name"], "v": m["v"], "f": m["f"]} for m in meshes]}, open("/tmp/malla_prev.json", "w"))
print(len(meshes), "mallas", sum(len(m["f"]) for m in meshes), "triangulos")
