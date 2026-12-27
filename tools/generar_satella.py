#!/usr/bin/env python3
"""Satella (M2): modelo y textura a partir de la hoja de referencia del usuario (tools/satella_referencia.png).
Cada cara de cada caja se MUESTREA de las vistas de la hoja (frente, espalda, perfil y primer plano del rostro) por proyeccion,
asi la textura reproduce el diseño pixel a pixel (en la resolucion de la textura). La caja de la hoja (panel "Textura") es una ilustracion
no utilizable como UV real, por eso se proyecta desde las vistas. Escribe SatellaLayout.java, satella.png y satella_glow.png (brillo con ALFA).
ADAPTACION de diseño pedida por el usuario; no es canon oficial."""
import numpy as np
from PIL import Image

K = 4; W = H = 512
REF = Image.open("tools/satella_referencia.png").convert("RGB")
U = 13.28           # px de la hoja por unidad del modelo (1/16 de bloque); alto total 35 unidades = 464.7 px
Y0 = 148.3          # y de la hoja de la parte alta de la capucha
CF, CB, CS = 465.0, 795.0, 637.0   # centro x en frente, espalda y perfil (z=0 del modelo)
FRONT_ROT = None

# nombre: (padre, (x0,x1,y0,y1,z0,z1) absolutos en unidades, pivote absoluto)
SPEC = [
    ("head",     "",     (-5.0, 5.0, 4.0, 8.5, -5.5, 3.5), (0, 8.5, 0)),
    ("hood_2",   "head", (-3.75, 3.75, 2.0, 4.0, -5.5, 3.0), (0, 8.5, 0)),
    ("hood_1",   "head", (-3.0, 3.0, 0.0, 2.0, -4.5, 1.5), (0, 8.5, 0)),
    ("strand_r", "",     (-3.5, -2.0, 7.0, 15.5, -4.1, -2.6), (-2.75, 7.0, -3.35)),
    ("strand_l", "",     (1.5, 3.0, 7.0, 15.5, -4.1, -2.6),  (2.25, 7.0, -3.35)),
    ("shelf",    "",     (-5.5, 5.5, 8.5, 10.5, -3.5, 3.5),  (0, 9.5, 0)),
    ("body",     "",     (-3.5, 3.5, 10.5, 20.5, -2.5, 2.5), (0, 10.5, 0)),
    ("skirt_1",  "",     (-5.0, 5.0, 20.5, 26.0, -3.0, 3.0), (0, 20.5, 0)),
    ("skirt_2",  "",     (-5.5, 5.5, 26.0, 31.0, -3.75, 3.25), (0, 26.0, 0)),
    ("skirt_3",  "",     (-6.0, 6.0, 31.0, 35.0, -4.5, 3.5), (0, 31.0, 0)),
]
# mangas: tramos de 1 unidad que se abren en escalera (borde exterior) y mano palida; una pieza por tramo, todas con el pivote del hombro
SLEEVE = [(10.5, 13.0, 5.5), (13.0, 14.0, 4.0), (14.0, 15.0, 4.5), (15.0, 16.0, 5.0), (16.0, 17.0, 5.5), (17.0, 18.0, 6.0), (18.0, 19.25, 6.5)]
for i, (ya, yb, out) in enumerate(SLEEVE):
    SPEC.append((f"arm_r_{i}", "", (-out, -3.5, ya, yb, -2.5, 2.5), (-5.0, 10.5, 0)))
    SPEC.append((f"arm_l_{i}", "", (3.5, out, ya, yb, -2.5, 2.5), (5.0, 10.5, 0)))
SPEC.append(("hand_r", "", (-5.5, -3.5, 19.25, 20.5, -1.75, 1.25), (-5.0, 10.5, 0)))
SPEC.append(("hand_l", "", (3.5, 5.5, 19.25, 20.5, -1.75, 1.25), (5.0, 10.5, 0)))
HEAD_SPLIT = 35 + 835 * 3.5 / 8.5     # linea (en el primer plano) entre capucha alta y baja
CLOSE_TOP = (935, 31.7, 1101.7, HEAD_SPLIT / 3 + 20 - 0)     # x0,y0,x1,y1 (px hoja)
CLOSE_TOP = (935.0, 35 / 3 + 20, 1101.7, HEAD_SPLIT / 3 + 20)
CLOSE_BOT = (898.3, HEAD_SPLIT / 3 + 20, 1130.0, 870 / 3 + 20)

def S(v): r = v * K; assert abs(r - round(r)) < 1e-6, (v, r); return int(round(r))
names = [s[0] for s in SPEC]
absb = {s[0]: s[2] for s in SPEC}; piv = {s[0]: s[3] for s in SPEC}; par = {s[0]: s[1] for s in SPEC}
size = {n: (absb[n][1] - absb[n][0], absb[n][3] - absb[n][2], absb[n][5] - absb[n][4]) for n in names}
dims = {n: tuple(S(v) for v in size[n]) for n in names}

cells = [(n, 2 * (dims[n][2] + dims[n][0]), dims[n][2] + dims[n][1]) for n in names]
x = y = rowh = 0; pos = {}
for n, cw, ch in sorted(cells, key=lambda c: -c[2]):
    if x + cw > W: x = 0; y += rowh; rowh = 0
    pos[n] = (x, y); x += cw; rowh = max(rowh, ch)
assert y + rowh <= H, y + rowh

def sample(box, w, h):
    x0, y0, x1, y1 = box
    return np.asarray(REF.resize((w, h), Image.BOX, box=(x0, y0, x1, y1)), dtype=float)

def view_box(view, n, flipx=False):
    a = absb[n]
    if view == "front":
        return (CF + a[0] * U, Y0 + a[2] * U, CF + a[1] * U, Y0 + a[3] * U)
    if view == "back":
        return (CB - a[1] * U, Y0 + a[2] * U, CB - a[0] * U, Y0 + a[3] * U)
    return (CS + a[4] * U, Y0 + a[2] * U, CS + a[5] * U, Y0 + a[3] * U)   # perfil: frente a la izquierda

tex = np.zeros((H, W, 4), np.uint8); glow = np.zeros((H, W, 4), np.uint8)
def put(x0, y0, rgb, alpha, g):
    h, w = rgb.shape[:2]
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8); tex[y0:y0 + h, x0:x0 + w, 3] = np.clip(alpha, 0, 255).astype(np.uint8)
    glow[y0:y0 + h, x0:x0 + w, :3] = np.clip(g, 0, 255).astype(np.uint8); glow[y0:y0 + h, x0:x0 + w, 3] = np.where(g.sum(-1) > 24, 255, 0)

def hair_alpha(rgb):
    lum = rgb.mean(-1); sat = rgb.max(-1) - rgb.min(-1)
    return np.clip((lum - 135) / 35, 0, 1) * 255

def glow_of(rgb):
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    m = (b > 105) & (b > g + 38) & (r > 60) & (b < 235) & (r < b)      # ribetes y ojos violeta (no el cabello claro)
    return np.where(m[..., None], rgb * 0.55, 0.0)

for n in names:
    w, h, d = dims[n]; x0, y0 = pos[n]
    f = {"top": (x0 + d, y0, w, d), "bottom": (x0 + d + w, y0, w, d), "right": (x0, y0 + d, d, h), "front": (x0 + d, y0 + d, w, h),
         "left": (x0 + d + w, y0 + d, d, h), "back": (x0 + 2 * d + w, y0 + d, w, h)}
    strand = n.startswith("strand")
    imgs = {}
    if n in ("head", "hood_1", "hood_2"):                                          # primer plano de la hoja: 23,2 px/u en x, 26,9 px/u en y
        a = absb[n]; imgs["front"] = sample((1014 + a[0] * 23.2, 31.7 + a[2] * 26.9, 1014 + a[1] * 23.2, 31.7 + a[3] * 26.9), w, h)
    else: imgs["front"] = sample(view_box("front", n), w, h)
    imgs["back"] = sample(view_box("back", n), w, h) if not strand else imgs["front"][:, ::-1]
    imgs["left"] = sample(view_box("side", n), d, h)
    imgs["right"] = imgs["left"][:, ::-1]
    mean = imgs["front"].reshape(-1, 3).mean(0)
    for face, (fx, fy, fw, fh) in f.items():
        if face in imgs: rgb = imgs[face]
        else: rgb = np.zeros((fh, fw, 3)) + (mean * (0.85 if face == "top" else 0.6))
        a = hair_alpha(rgb) if strand else np.full(rgb.shape[:2], 255.)
        g = glow_of(rgb) if face in imgs and not strand else np.zeros_like(rgb)
        put(fx, fy, rgb, a, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png"); Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")
def fl(v): return "%.2fF" % v
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", f"    static final float FEET_Y = {35 * K:.1f}F;", "    static final Part[] PARTS = {"]
for n in names:
    a = absb[n]; p = piv[n]; pp = piv[par[n]] if par[n] else (0, 0, 0)
    rel = (p[0] - pp[0], p[1] - pp[1], p[2] - pp[2]); off = (a[0] - p[0], a[2] - p[1], a[4] - p[2])
    lines.append(f'        new Part("{n}", "{par[n]}", {pos[n][0]}, {pos[n][1]}, {fl(off[0]*K)}, {fl(off[1]*K)}, {fl(off[2]*K)}, {fl(size[n][0]*K)}, {fl(size[n][1]*K)}, {fl(size[n][2]*K)}, {fl(rel[0]*K)}, {fl(rel[1]*K)}, {fl(rel[2]*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("atlas hasta y =", y + rowh)
