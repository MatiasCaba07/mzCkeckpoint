#!/usr/bin/env python3
"""Modelo y texturas de la aparicion de Satella (M2), replica del modelo de referencia que paso el usuario (captura de un mod): una losa alta y negra con una
capucha/cabeza ancha, rostro blanco redondeado con ojos oscuros y boca ambar, dos rombos ambar sobre el pecho, cuerpo que se angosta con el borde roto y hebras
colgando. Una sola fuente de verdad: escribe SatellaLayout.java (cubos + UV, unidades x K) y textures/entity/satella.png y satella_glow.png (256x256).
ADAPTACION de diseño (no canon oficial): el aspecto es el del modelo de referencia pedido por el usuario."""
import numpy as np
from PIL import Image

K = 2
W = H = 256
rng = np.random.default_rng(5)
P = []
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

# alto total 31 unidades base (x1.25 en el render = ~2,4 bloques)
part("head", "", "head", (13, 15, 7), (-6.5, 0, -3.5), (0, 0, 0))
part("body", "", "mid", (12, 8, 6), (-6, 0, -3), (0, 15, 0))
part("low", "", "low", (9, 5, 5), (-4.5, 0, -2.5), (0, 23, 0))
for i, x in enumerate((-3.5, -2.0, -0.5, 1.0, 2.5, 3.5)):
    part(f"strand_{i}", "low", "strand", (1.5, 4 + (i % 3), 0.5), (-0.75, 0, -0.25), (x * 0.9, 5, (-1.0, 0.8, -0.4, 0.6, -0.8, 0.5)[i]))
part("gem_r", "", "gem", (4, 4, 1), (-2, -2, -0.5), (-4.6, 19, -3.6))
part("gem_l", "", "gem", (4, 4, 1), (-2, -2, -0.5), (4.6, 19, -3.6))

def S(v): r = v * K; assert abs(r - round(r)) < 1e-6, v; return int(round(r))
dims = [(S(w), S(h), S(d)) for (_, _, _, (w, h, d), _, _) in P]
cells = [(i, 2 * (d + w), d + h) for i, (w, h, d) in enumerate(dims)]
x = y = rowh = 0; pos = {}
for i, cw, ch in sorted(cells, key=lambda c: -c[2]):
    if x + cw > W: x = 0; y += rowh; rowh = 0
    pos[i] = (x, y, cw, ch); x += cw; rowh = max(rowh, ch)
assert y + rowh <= H

tex = np.zeros((H, W, 4), np.uint8); glow = np.zeros((H, W, 4), np.uint8); glow[..., 3] = 255
def faces(i):
    x0, y0, _, _ = pos[i]; w, h, d = dims[i]
    return {"top": (x0 + d, y0, w, d), "bottom": (x0 + d + w, y0, w, d), "right": (x0, y0 + d, d, h), "front": (x0 + d, y0 + d, w, h),
            "left": (x0 + d + w, y0 + d, d, h), "back": (x0 + 2 * d + w, y0 + d, w, h)}
SIDES = ("front", "back", "left", "right")
def put(rect, rgb, alpha=None, g=None):
    x0, y0, w, h = rect
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    tex[y0:y0 + h, x0:x0 + w, 3] = 255 if alpha is None else np.clip(alpha, 0, 255).astype(np.uint8)
    glow[y0:y0 + h, x0:x0 + w, :3] = np.clip(np.zeros((h, w, 3)) if g is None else g, 0, 255).astype(np.uint8)
def black(rect, edge_blue=False):
    _, _, w, h = rect
    n = rng.standard_normal((h, w))
    c = np.zeros((h, w, 3)) + np.array([11, 11, 19.]) + n[..., None] * np.array([1.5, 1.5, 2.5])
    return c

for i, (name, parent, mat, _, _, _) in enumerate(P):
    for f, r in faces(i).items():
        _, _, w, h = r; yy, xx = np.mgrid[0:h, 0:w]
        a = None; g = None
        if mat in ("head", "mid", "low", "strand"):
            c = black(r)
            if mat == "head" and f in ("left", "right"):          # un borde azul-gris suave, como el de la referencia
                edge = (xx < 2) if f == "left" else (xx >= w - 2)
                c = np.where(edge[..., None], np.array([44, 54, 84.]), c)
            if mat == "head" and f == "front":
                # rostro blanco redondeado
                x0, x1, y0, y1 = 4, 21, 10, 23
                win = (xx >= x0) & (xx <= x1) & (yy >= y0) & (yy <= y1)
                corner = ((xx <= x0 + 1) | (xx >= x1 - 1)) & ((yy <= y0 + 1) | (yy >= y1 - 1)) & ~(((xx == x0 + 1) | (xx == x1 - 1)) & ((yy == y0 + 1) | (yy == y1 - 1)))
                win &= ~corner
                shade = (np.abs(xx - 12.5) / 9.0)[..., None]
                c = np.where(win[..., None], np.array([244, 242, 246.]) - 18 * shade, c)
                outline = (np.abs(xx - x0 + 1) < 0) & False
                # ojos: cejas oscuras inclinadas, ojos negros con brillo
                for ex, sgn in ((7, 1), (15, -1)):
                    c[13, ex:ex + 4] = (22, 20, 30); c[12, ex + (0 if sgn == 1 else 1):ex + (3 if sgn == 1 else 4)] = (22, 20, 30)
                    c[14:17, ex:ex + 4] = (14, 12, 22)
                    c[14, ex + (1 if sgn == 1 else 2)] = (250, 250, 255)
                # marcas bajo los ojos y boca ambar
                for row, dx in ((18, 0), (19, 1), (20, 2)):
                    c[row, 6 + dx] = (60, 56, 70); c[row, 19 - dx] = (60, 56, 70)
                c[19:21, 11:15] = (255, 150, 28); g = np.zeros((h, w, 3)); g[19:21, 11:15] = (230, 120, 20)
                c[18, 12:14] = (255, 190, 70)
            if mat == "low":
                if f in SIDES:
                    cut = rng.integers(0, 4, w)
                    a = np.full((h, w), 255.)
                    for cc in range(w): a[h - cut[cc]:, cc] = 0
            if mat == "mid" and f in SIDES:
                a = np.full((h, w), 255.)
            if mat == "strand":
                t = (yy / max(1, h - 1))
                a = np.clip(255 * (1 - t ** 1.3), 40, 255)
        elif mat == "gem":
            edge = np.minimum.reduce([yy, h - 1 - yy, xx, w - 1 - xx]) < 2
            core = np.array([255, 170, 40.]); rim = np.array([205, 105, 16.])
            c = np.where(edge[..., None], rim, core) + np.zeros((h, w, 3))
            g = np.where(edge[..., None], np.array([160, 80, 10.]), np.array([255, 150, 30.])) + np.zeros((h, w, 3))
        put(r, c, a, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")
def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", f"    static final float FEET_Y = {31 * K:.1f}F;", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx*K)}, {f(by*K)}, {f(bz*K)}, {f(w*K)}, {f(h*K)}, {f(d*K)}, {f(px*K)}, {f(py*K)}, {f(pz*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "atlas hasta y =", y + rowh)
