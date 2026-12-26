#!/usr/bin/env python3
"""Modelo y texturas de la aparicion de Satella, la Bruja de la Envidia (M2). Una sola fuente de verdad: este script escribe
 - src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java  (cubos + UV; unidades x K, el render las reduce a 1/K)
 - textures/entity/satella.png y satella_glow.png (256x256, 2 texels por unidad: rostro de 16x16)
CANON (otakumode / MyAnimeList, arco del te con Echidna): semielfa delgada, cabello plateado muy largo, ojos azul-violeta, vestido de sombras negras que
late con su corazon, y una sombra negra le cubre el rostro. DECISION DEL USUARIO (2026-12-16): rostro "medio velado": la sombra tapa frente y contorno de los ojos,
los ojos violeta brillan dentro de la sombra y boca/menton quedan palidos; se parece a Emilia (rasgo canonico) por el pelo plateado y las orejas puntiagudas.
ADAPTACION: flotar, mechones y jirones animados, brillo violeta del vestido."""
import math, numpy as np
from PIL import Image

K = 2                     # texels por unidad de modelo (la textura es 2x mas densa que un modelo vanilla)
W = H = 256
rng = np.random.default_rng(77)

P = []   # name, parent, mat, (w,h,d), box origin, pivot (en unidades base; se multiplican por K)
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

part("head", "", "head", (8, 8, 8), (-4, -8, -4), (0, 2, 0))
part("hair_cap", "head", "cap", (9, 3.5, 9), (-4.5, -8.5, -4.5), (0, 0, 0))
part("ear_r", "head", "hair", (1.5, 1.5, 1.5), (-1.5, -0.75, -0.75), (-3.8, -3.2, 0.2))
part("ear_l", "head", "hair", (1.5, 1.5, 1.5), (0, -0.75, -0.75), (3.8, -3.2, 0.2))
part("hair_b1", "head", "hair", (9, 8, 2), (-4.5, 0, 0), (0, -6.5, 4.0))
part("hair_b2", "hair_b1", "hair", (8.5, 8, 1.5), (-4.25, 0, 0), (0, 8, 0.1))
part("hair_b3", "hair_b2", "hair", (7.5, 8, 1.5), (-3.75, 0, 0), (0, 8, 0.1))
part("hair_b4", "hair_b3", "hair_tip", (5.5, 7, 1.5), (-2.75, 0, 0), (0, 8, 0.1))
part("hair_lock_r", "head", "lock", (2, 15, 1.5), (-1, 0, -0.75), (-4.6, -3.5, -2.6))
part("hair_lock_l", "head", "lock", (2, 15, 1.5), (-1, 0, -0.75), (4.6, -3.5, -2.6))
part("body", "", "body", (6, 11, 4), (-3, 0, -2), (0, 2, 0))
part("shawl", "", "shawl", (9, 2.5, 5), (-4.5, -0.5, -2.5), (0, 2, 0))
part("skirt_1", "", "skirt", (7, 5, 5), (-3.5, 0, -2.5), (0, 12.5, 0))
part("skirt_2", "skirt_1", "skirt", (9.5, 5, 7.5), (-4.75, 0, -3.75), (0, 5, 0))
part("skirt_3", "skirt_2", "hem", (12, 3, 10), (-6, 0, -5), (0, 5, 0))
for i in range(8):
    a = i * math.pi / 4
    part(f"wisp_{i}", "skirt_3", "wisp", (2, 9, 0.5), (-1, 0, -0.25), (math.cos(a) * 5.6, 2.6, math.sin(a) * 4.6))
part("arm_r", "", "sleeve", (2, 13, 2), (-1, -1, -1), (-4.2, 3, 0))
part("arm_l", "", "sleeve", (2, 13, 2), (-1, -1, -1), (4.2, 3, 0))
part("sleeve_r", "arm_r", "sleeve", (3.5, 5.5, 3.5), (-1.75, -1.5, -1.75), (0, 0, 0))
part("sleeve_l", "arm_l", "sleeve", (3.5, 5.5, 3.5), (-1.75, -1.5, -1.75), (0, 0, 0))
part("cuff_r", "arm_r", "cuff", (3.5, 4.5, 3.5), (-1.75, 5.5, -1.75), (0, 0, 0))
part("gem_r", "", "gem", (3, 3, 1), (-1.5, -1.5, -0.5), (-4.6, 7.5, -3.4))
part("gem_l", "", "gem", (3, 3, 1), (-1.5, -1.5, -0.5), (4.6, 7.5, -3.4))
part("cuff_l", "arm_l", "cuff", (3.5, 4.5, 3.5), (-1.75, 5.5, -1.75), (0, 0, 0))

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

def put(rect, rgb, alpha=None, g=None):
    x0, y0, w, h = rect
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    tex[y0:y0 + h, x0:x0 + w, 3] = 255 if alpha is None else np.clip(alpha, 0, 255).astype(np.uint8)
    glow[y0:y0 + h, x0:x0 + w, :3] = np.clip(np.zeros((h, w, 3)) if g is None else g, 0, 255).astype(np.uint8)

def grid(rect):
    _, _, w, h = rect
    return np.mgrid[0:h, 0:w]          # yy, xx

HAIR_L, HAIR_M, HAIR_D = np.array([52, 50, 66.]), np.array([22, 21, 31.]), np.array([9, 8, 14.])
def hair_rgb(rect, tip=0.0, flow=0.0):
    yy, xx = grid(rect); _, _, w, h = rect
    col = rng.standard_normal(w); col = np.convolve(col, [0.3, 0.4, 0.3], "same")
    t = np.clip(0.5 + 0.35 * col[None, :] + 0.12 * np.sin(yy * 0.35 + xx * 0.9 + flow), 0, 1)
    c = HAIR_D[None, None, :] * (1 - t[..., None]) + HAIR_M[None, None, :] * t[..., None]
    hi = (np.sin(xx * 1.7 + col[None, :] * 3) > 0.82) * (np.sin(yy * 0.3 + xx) > -0.2)
    c = np.where(hi[..., None], HAIR_L, c)
    c = c * (1 - 0.15 * tip * yy[..., None] / max(1, h))
    return c
def hair_glow(rect): return np.full((rect[3], rect[2], 3), (9, 3, 16.))

SKIN = np.array([240, 226, 232.]); SKIN_D = np.array([214, 196, 210.])
def skin_rgb(rect, shade=0.0):
    yy, xx = grid(rect); n = rng.standard_normal(yy.shape) * 2
    return SKIN[None, None, :] * (1 - shade) + SKIN_D[None, None, :] * shade + n[..., None]

DRESS = np.array([12, 9, 22.])
def dress_rgb(rect, lines=True, vio=0.0):
    yy, xx = grid(rect); n = rng.standard_normal(yy.shape)
    c = DRESS[None, None, :] + n[..., None] * np.array([2.0, 1.5, 3.0])
    g = np.zeros(yy.shape + (3,)) + np.array([9, 3, 16.])
    if False:
        fil = (np.sin(xx * 0.9 + np.sin(yy * 0.25) * 2.2) > 0.9)
        c = np.where(fil[..., None], np.array([34, 16, 62.]), c)
        g = np.where(fil[..., None], np.array([64, 28, 118.]), g)
    return c, g

def ragged(rect, depth, point=False):
    """alpha 0 en el borde inferior de la cara, irregular."""
    _, _, w, h = rect
    cut = rng.integers(0, depth + 1, w)
    if point:
        cut = np.array([int(depth * abs(math.sin(math.pi * c / w * 3 + 0.5))) for c in range(w)])
    a = np.full((h, w), 255.)
    for c in range(w): a[h - cut[c]:, c] = 0
    return a

for i, (name, parent, mat, _, _, _) in enumerate(P):
    F = faces(i)
    if mat == "head":
        for f, r in F.items():
            if f == "front":
                _, _, w, h = r; yy, xx = grid(r)
                c = hair_rgb(r); g = hair_glow(r)
                # ventana de rostro blanco (ovalo) dentro de la oscuridad; ojos oscuros con un punto violeta; boca ambar
                win = (yy >= 3) & (yy <= 14) & (xx >= 3) & (xx <= 12) & ~(((yy <= 3) | (yy >= 14)) & ((xx <= 4) | (xx >= 11)))
                face = np.array([240, 238, 242.]) - 14 * (np.abs(xx - 7.5) / 5)[..., None] * np.array([1, 1, 0.8])
                c = np.where(win[..., None], face, c); g = np.where(win[..., None], 0, g)
                for ex in (4, 9):
                    c[7:10, ex:ex + 3] = (16, 12, 24); g[7:10, ex:ex + 3] = 0
                    c[8, ex + 1] = (150, 120, 255); g[8, ex + 1] = (170, 130, 255)
                c[12, 7:9] = (255, 168, 40); g[12, 7:9] = (255, 140, 20)
                put(r, c, None, g)
            elif f in ("right", "left"):
                _, _, w, h = r; yy, xx = grid(r)
                c = hair_rgb(r); g = hair_glow(r)
                skin_cols = (xx >= w - 6) if f == "right" else (xx < 6)
                sk = skin_cols & (yy < 0)
                c = np.where(sk[..., None], skin_rgb(r, 0.2), c); g = np.where(sk[..., None], 0, g)
                put(r, c, None, g)
            elif f == "bottom":
                put(r, skin_rgb(r, 0.5), None, None)
            else:
                put(r, hair_rgb(r), None, hair_glow(r))
    elif mat == "cap":
        for f, r in F.items():
            _, _, w, h = r
            c = hair_rgb(r); g = hair_glow(r); a = np.full((h, w), 255.)
            if f == "front":                       # capucha: hueco para el rostro
                a[3:, 4:14] = 0
            elif False:                            # flequillo separado al centro, borde inferior en puntas
                for col in range(w):
                    side = abs(col - (w - 1) / 2) / (w / 2)
                    depth = int(h - 1 - 2 * (1 - side) + rng.integers(0, 3)) if side > 0.12 else int(h - 5)
                    a[depth:, col] = 0
            elif f in ("left", "right", "back"):
                for col in range(w): a[h - 1 - int(rng.integers(0, 2)):, col] = 0 if f != "back" else a[h - 1, col]
            put(r, c, a, g)
    elif mat == "gem":
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            edge = np.minimum.reduce([yy, h - 1 - yy, xx, w - 1 - xx]) < 1
            c = np.where(edge[..., None], np.array([200, 110, 20.]), np.array([255, 178, 44.])) + np.zeros((h, w, 3))
            g = np.where(edge[..., None], np.array([200, 100, 10.]), np.array([255, 170, 40.])) + np.zeros((h, w, 3))
            put(r, c, None, g)
    elif mat == "ear":
        for f, r in F.items(): put(r, skin_rgb(r, 0.15))
    elif mat in ("hair", "hair_tip", "lock"):
        for f, r in F.items():
            _, _, w, h = r
            c = hair_rgb(r, tip=1.0, flow=i); g = hair_glow(r); a = np.full((h, w), 255.)
            if mat == "hair_tip":
                a = ragged(r, h // 2 + 1, point=True) if f in ("front", "back", "left", "right") else a
            elif mat == "lock":
                if f in ("front", "back", "left", "right"):
                    a = ragged(r, 5, point=True)
            put(r, c, a, g)
    elif mat == "body":
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            c, g = dress_rgb(r, lines=True)
            a = np.full((h, w), 255.)
            if f == "front":
                mid = (w - 1) / 2
                v = (yy < 0)
                c = np.where(v[..., None], skin_rgb(r, 0.2), c); g = np.where(v[..., None], 0, g)
                band = (yy < 0)
                c = np.where(band[..., None], np.array([72, 28, 120.]), c); g = np.where(band[..., None], np.array([84, 42, 140.]), g)
                # corazon: nucleo que late
                for dy, dx, val in () and ((9, 4, 1), (9, 7, 1), (10, 3, 1), (10, 4, 1), (10, 5, 1), (10, 6, 1), (10, 7, 1), (10, 8, 1), (11, 4, 1), (11, 5, 1), (11, 6, 1), (11, 7, 1), (12, 5, 1), (12, 6, 1)):
                    c[dy, dx] = (90, 36, 150); g[dy, dx] = (140, 84, 205)
            elif f == "back":
                band = (yy < 0)
                c = np.where(band[..., None], np.array([72, 28, 120.]), c); g = np.where(band[..., None], np.array([72, 36, 124.]), g)
            put(r, c, a, g)
    elif mat == "shawl":
        for f, r in F.items():
            _, _, w, h = r
            c, g = dress_rgb(r, lines=True); a = np.full((h, w), 255.)
            if f in ("front", "back", "left", "right"): a = ragged(r, 3)
            put(r, c, a, g)
    elif mat in ("skirt", "hem"):
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            c, g = dress_rgb(r, lines=True); a = np.full((h, w), 255.)
            if f in ("front", "back", "left", "right"):
                trim = yy < 0
                c = np.where(trim[..., None], np.array([76, 30, 128.]), c); g = np.where(trim[..., None], np.array([92, 48, 150.]), g)
                if mat == "hem": a = ragged(r, 3)
            put(r, c, a, g)
    elif mat == "wisp":
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            c = np.broadcast_to(np.array([8, 6, 16.]), (h, w, 3)).copy()
            t = (yy / max(1, h - 1))[..., None]
            g = np.array([110, 52, 180.]) * np.clip(t * 1.2 - 0.4, 0, 1) * 0.6
            a = np.clip(255 * (1 - t[..., 0] ** 1.5), 40, 255)
            put(r, c, a, g)
    elif mat == "arm":
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            c = skin_rgb(r, 0.15)
            put(r, c, None, None)
    elif mat in ("sleeve", "cuff"):
        for f, r in F.items():
            _, _, w, h = r; yy, xx = grid(r)
            c, g = dress_rgb(r, lines=True); a = np.full((h, w), 255.)
            if f in ("front", "back", "left", "right") and mat == "cuff":
                trim = yy < 0
                c = np.where(trim[..., None], np.array([76, 30, 128.]), c); g = np.where(trim[..., None], np.array([92, 48, 150.]), g)
                a = ragged(r, 2)
            if f == "bottom" and mat == "cuff": a = np.zeros((h, w))
            if f == "top" and mat == "cuff": a = np.zeros((h, w))
            put(r, c, a, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")

def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", "    static final float FEET_Y = 48.0F;", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx*K)}, {f(by*K)}, {f(bz*K)}, {f(w*K)}, {f(h*K)}, {f(d*K)}, {f(px*K)}, {f(py*K)}, {f(pz*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "atlas usado hasta y =", y + rowh)
