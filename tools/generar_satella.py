#!/usr/bin/env python3
"""Modelo y texturas de la aparicion de Satella (M2): replica medida de la captura que paso el usuario (modelo de un mod).
Medidas tomadas de la imagen (relacion 200 px de alto : 86 px de cuerpo : 56 px de cabeza : 52 px de mascara; la mascara es de 15x13 texels, 1 texel = 1 unidad
= 1/16 de bloque, asi que la figura mide ~57 unidades = 3,6 bloques):
 - cabeza: caja negra azulada de 16 de ancho x 24 de alto; la mascara (15x13 texels, muestreada de la captura en tools/satella_mask.json) en su parte baja.
 - cuerpo: 25 de ancho x 44 de alto, empieza 13 unidades bajo la coronilla; bordes laterales escalonados/rotos (11 rebanadas de ancho variable).
 - dos rombos naranja (cuadrados de 5 girados 45 grados) a +-6 unidades del centro y a 31 unidades de la coronilla.
Escribe SatellaLayout.java (cubos + UV) y textures/entity/satella.png y satella_glow.png. ADAPTACION de diseño: replica pedida por el usuario; no es canon oficial."""
import json, numpy as np
from PIL import Image

K = 1
W = H = 256
rng = np.random.default_rng(5)
P = []
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

part("head", "", "head", (11, 24, 9), (-5.5, 0, -4.9), (0, 0, 0))
widths = [16, 17, 17, 16, 17, 16, 15, 16, 14, 15, 13]
for i, wd in enumerate(widths):
    part(f"body_{i}", "", "body", (wd, 4, 9), (-wd / 2, 0, -4.5), (0, 13 + 4 * i, 0))
part("gem_r", "", "gem", (5, 5, 1), (-2.5, -2.5, -0.5), (-4.8, 31, -4.7))
part("gem_l", "", "gem", (5, 5, 1), (-2.5, -2.5, -0.5), (4.8, 31, -4.7))
# tentaculos / manos de sombra: dos laterales y dos traseros, cada uno 3 segmentos + mano (se mueven en SatellaModel)
for sd, sx in (("r", -1), ("l", 1)):
    part(f"tent_{sd}0", "", "tent", (3, 9, 3), (-1.5, 0, -1.5), (sx * 9.0, 20, -0.5))
    part(f"tent_{sd}1", f"tent_{sd}0", "tent", (3, 9, 3), (-1.5, 0, -1.5), (0, 9, 0))
    part(f"tent_{sd}2", f"tent_{sd}1", "tent", (2, 8, 2), (-1, 0, -1), (0, 9, 0))
    part(f"hand_{sd}", f"tent_{sd}2", "hand", (4, 5, 2), (-2, 0, -1), (0, 8, 0))
for sd, sx in (("br", -1), ("bl", 1)):
    part(f"tent_{sd}0", "", "tent", (3, 10, 3), (-1.5, 0, -1.5), (sx * 4.6, 36, 4.7))
    part(f"tent_{sd}1", f"tent_{sd}0", "tent", (3, 10, 3), (-1.5, 0, -1.5), (0, 10, 0))
    part(f"tent_{sd}2", f"tent_{sd}1", "tent", (2, 9, 2), (-1, 0, -1), (0, 10, 0))
    part(f"hand_{sd}", f"tent_{sd}2", "hand", (4, 5, 2), (-2, 0, -1), (0, 9, 0))
FEET = 13 + 4 * len(widths)

def S(v): r = v * K; assert abs(r - round(r)) < 1e-6, v; return int(round(r))
dims = [(S(w), S(h), S(d)) for (_, _, _, (w, h, d), _, _) in P]
cells = [(i, 2 * (d + w), d + h) for i, (w, h, d) in enumerate(dims)]
x = y = rowh = 0; pos = {}
for i, cw, ch in sorted(cells, key=lambda c: -c[2]):
    if x + cw > W: x = 0; y += rowh; rowh = 0
    pos[i] = (x, y, cw, ch); x += cw; rowh = max(rowh, ch)
assert y + rowh <= H, y + rowh

tex = np.zeros((H, W, 4), np.uint8); glow = np.zeros((H, W, 4), np.uint8); glow[..., 3] = 255
def faces(i):
    x0, y0, _, _ = pos[i]; w, h, d = dims[i]
    return {"top": (x0 + d, y0, w, d), "bottom": (x0 + d + w, y0, w, d), "right": (x0, y0 + d, d, h), "front": (x0 + d, y0 + d, w, h),
            "left": (x0 + d + w, y0 + d, d, h), "back": (x0 + 2 * d + w, y0 + d, w, h)}
def put(rect, rgb, g=None):
    x0, y0, w, h = rect
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8); tex[y0:y0 + h, x0:x0 + w, 3] = 255
    glow[y0:y0 + h, x0:x0 + w, :3] = np.clip(np.zeros((h, w, 3)) if g is None else g, 0, 255).astype(np.uint8)
def dark(rect, base):
    _, _, w, h = rect
    return np.zeros((h, w, 3)) + np.array(base, float) + rng.standard_normal((h, w))[..., None] * 1.6

mask = json.load(open("tools/satella_mask.json"))      # 13 filas x 15 columnas, RGB medidos de la captura
M = np.array(mask, float)
lum = M.mean(-1)
M = M[:, np.round(np.linspace(0, 14, 11)).astype(int)] if False else M
M = np.where((lum > 75)[..., None], np.clip(M * np.array([1.12, 0.95, 1.3]), 0, 255), np.array([28, 24, 38.]) + (M - M.min()) * 0.0)   # claros: se aclaran (la captura esta en sombra); oscuros: negro violaceo

for i, (name, parent, mat, _, _, _) in enumerate(P):
    for f, r in faces(i).items():
        _, _, w, h = r
        g = None
        if mat == "head":
            c = dark(r, (30, 28, 56)); g = np.zeros((h, w, 3)) + np.array([22, 8, 44.])
            if f == "front":                                        # mascara en la parte baja de la cabeza (filas 10..22), centrada
                c[10:23, 0:11] = M[:, np.round(np.linspace(0, 14, 11)).astype(int)]
                g[10:23, 0:11] = np.array([24, 10, 50.])
        elif mat == "body":
            c = dark(r, (27, 24, 46)); g = np.zeros((h, w, 3)) + np.array([22, 8, 44.])
            if name == "body_4" and f == "front":                     # corazon que late: textura tenue + brillo violeta (el pulso lo anima el render)
                heart = ["..XX.XX..", ".XXXXXXX.", ".XXXXXXX.", "..XXXXX.."]
                for ry, hrow in enumerate(heart):
                    for rx, ch in enumerate(hrow):
                        if ch == "X": c[ry, 4 + rx] = (84, 30, 150); g[ry, 4 + rx] = (190, 80, 255)
            if name == "body_5" and f == "front":
                for rx, ch in enumerate("...XXX..."):
                    if ch == "X": c[0, 4 + rx] = (84, 30, 150); g[0, 4 + rx] = (190, 80, 255)
        elif mat in ("tent", "hand"):
            yy, xx = np.mgrid[0:h, 0:w]
            t = (yy / max(1, h - 1))[..., None]
            c = dark(r, (18, 14, 32)); g = np.array([90, 30, 170.]) * (0.15 + 0.85 * t ** 2) if mat == "tent" else np.zeros((h, w, 3)) + np.array([120, 45, 210.])
            if mat == "hand": c = dark(r, (30, 20, 56))
            g = np.zeros((h, w, 3)) + g
        elif mat == "gem":
            yy, xx = np.mgrid[0:h, 0:w]
            edge = np.minimum.reduce([yy, h - 1 - yy, xx, w - 1 - xx]) < 1
            c = np.where(edge[..., None], np.array([150, 92, 40.]), np.array([236, 170, 70.])) + np.zeros((h, w, 3))
            g = np.where(edge[..., None], np.array([80, 40, 10.]), np.array([150, 90, 25.])) + np.zeros((h, w, 3))
        put(r, c, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")
aura = np.zeros((H, W, 4), np.uint8); aura[..., 3] = 255          # aura: violeta con variacion suave en todas las partes (se pinta aditiva, mas grande que el cuerpo)
yy, xx = np.mgrid[0:H, 0:W]
vv = 0.75 + 0.25 * np.sin(yy * 0.35 + np.sin(xx * 0.3) * 2.0)
aura[..., 0] = (150 * vv).astype(np.uint8); aura[..., 1] = (60 * vv).astype(np.uint8); aura[..., 2] = (255 * vv).astype(np.uint8)
Image.fromarray(aura, "RGBA").save(D + "satella_aura.png")
def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", f"    static final float FEET_Y = {FEET * K:.1f}F;", f"    static final int BODY_SLICES = {len(widths)};", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx*K)}, {f(by*K)}, {f(bz*K)}, {f(w*K)}, {f(h*K)}, {f(d*K)}, {f(px*K)}, {f(py*K)}, {f(pz*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "alto", FEET, "unidades; atlas hasta y =", y + rowh)
