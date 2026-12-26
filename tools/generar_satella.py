#!/usr/bin/env python3
"""Modelo y texturas de Satella (M2), segun la hoja de referencia que paso el usuario (2026-12-26): bruja con capucha de tela oscura con ribetes violeta, cabello
plateado-lavanda en dos mechones largos al frente, ojos violeta, dos broches dorados en el cuello alto, tunica larga y acampanada con vetas violeta, mangas anchas
(campana) con manos palidas, capa trasera; ~2,2 bloques. Escribe SatellaLayout.java (cubos + UV, unidades x K) y textures/entity/satella.png y satella_glow.png.
La textura de brillo (glow) usa ALFA: solo los ribetes/ojos violeta son opacos (el render 'eyes' mezcla con alfa; un glow opaco tapaba toda la textura base: causa
de que en el juego no se vieran la mascara ni los rombos de las versiones anteriores). ADAPTACION de diseño: aspecto pedido por el usuario, no canon oficial."""
import numpy as np
from PIL import Image

K = 2
W = H = 256
rng = np.random.default_rng(11)
P = []
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

part("head", "", "head", (8, 8, 8), (-4, 0, -4), (0, 1.5, 0))
part("hood", "head", "hood", (10, 10, 10), (-5, 0, -5), (0, -1.5, 0))
part("hair_r", "", "hair", (2.5, 17, 1.5), (-1.25, 0, -0.75), (-4.7, 8.5, -3.6))
part("hair_l", "", "hair", (2.5, 17, 1.5), (-1.25, 0, -0.75), (4.7, 8.5, -3.6))
part("body", "", "robe", (8, 11, 5), (-4, 0, -2.5), (0, 9.5, 0))
part("collar", "", "collar", (8.5, 2, 5.5), (-4.25, -1.5, -2.75), (0, 10, 0))
part("skirt_1", "", "skirt", (9, 7, 6), (-4.5, 0, -3), (0, 20, 0))
part("skirt_2", "skirt_1", "skirt_hem", (11, 8, 8), (-5.5, 0, -4), (0, 7, 0))
part("cape", "", "cape", (9, 24, 2), (-4.5, 0, 0), (0, 10, 3.0))
part("arm_r", "", "arm", (3, 14, 3), (-1.5, 0, -1.5), (-5.6, 10.2, 0))
part("arm_l", "", "arm", (3, 14, 3), (-1.5, 0, -1.5), (5.6, 10.2, 0))
part("sleeve_r", "arm_r", "sleeve", (5, 4.5, 5), (-2.5, -0.5, -2.5), (0, 0, 0))
part("sleeve_l", "arm_l", "sleeve", (5, 4.5, 5), (-2.5, -0.5, -2.5), (0, 0, 0))
part("bell_r", "arm_r", "bell", (7, 7.5, 7), (-3.5, 4, -3.5), (0, 0, 0))
part("bell_l", "arm_l", "bell", (7, 7.5, 7), (-3.5, 4, -3.5), (0, 0, 0))
FEET = 35

def S(v): r = v * K; assert abs(r - round(r)) < 1e-6, (v, r); return int(round(r))
dims = [(S(w), S(h), S(d)) for (_, _, _, (w, h, d), _, _) in P]
cells = [(i, 2 * (d + w), d + h) for i, (w, h, d) in enumerate(dims)]
x = y = rowh = 0; pos = {}
for i, cw, ch in sorted(cells, key=lambda c: -c[2]):
    if x + cw > W: x = 0; y += rowh; rowh = 0
    pos[i] = (x, y, cw, ch); x += cw; rowh = max(rowh, ch)
assert y + rowh <= H, y + rowh

tex = np.zeros((H, W, 4), np.uint8); glow = np.zeros((H, W, 4), np.uint8)
def faces(i):
    x0, y0, _, _ = pos[i]; w, h, d = dims[i]
    return {"top": (x0 + d, y0, w, d), "bottom": (x0 + d + w, y0, w, d), "right": (x0, y0 + d, d, h), "front": (x0 + d, y0 + d, w, h),
            "left": (x0 + d + w, y0 + d, d, h), "back": (x0 + 2 * d + w, y0 + d, w, h)}
SIDES = ("front", "back", "left", "right")
def put(rect, rgb, alpha=None, g=None):
    x0, y0, w, h = rect
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    tex[y0:y0 + h, x0:x0 + w, 3] = 255 if alpha is None else np.clip(alpha, 0, 255).astype(np.uint8)
    if g is not None:
        gg = np.clip(g, 0, 255).astype(np.uint8)
        glow[y0:y0 + h, x0:x0 + w, :3] = gg
        glow[y0:y0 + h, x0:x0 + w, 3] = np.where(gg.sum(-1) > 24, 255, 0)      # alfa: solo donde hay brillo

ROBE = np.array([30, 24, 48.]); ROBE_L = np.array([44, 34, 70.]); TRIM = np.array([96, 60, 158.]); TRIM_D = np.array([62, 38, 108.]); GOLD = np.array([224, 178, 84.]); GOLD_D = np.array([150, 108, 44.])
SKIN = np.array([242, 228, 234.]); SKIN_D = np.array([214, 196, 212.])
HAIR_L, HAIR_M, HAIR_D = np.array([240, 236, 252.]), np.array([214, 208, 236.]), np.array([170, 160, 204.])
GLOWV = np.array([120, 70, 210.])

def robe_rgb(rect, stripes=(), edges=(False, False, False), fold=True):
    """tela oscura con pliegues verticales; vetas violeta (columnas) y ribetes (izq, der, abajo). Devuelve (rgb, glow)."""
    _, _, w, h = rect; yy, xx = np.mgrid[0:h, 0:w]
    col = np.convolve(rng.standard_normal(w + 2), [0.3, 0.4, 0.3], "same")[1:w + 1]
    t = np.clip(0.5 + 0.6 * col[None, :] * fold, 0, 1)
    c = ROBE * (1 - t[..., None]) + ROBE_L * t[..., None] + rng.standard_normal((h, w))[..., None] * 1.2
    g = np.zeros((h, w, 3))
    m = np.zeros((h, w), bool)
    for sc in stripes:
        for dx in (0, 1): m |= (xx == sc + dx) & (yy >= 0)
    l, r, b = edges
    if l: m |= xx < 1
    if r: m |= xx >= w - 1
    if b: m |= yy >= h - 2
    c = np.where(m[..., None], np.where(((xx + yy) % 5 < 2)[..., None], TRIM, TRIM_D), c)
    g = np.where(m[..., None], GLOWV * 0.7, g)
    return c, g

def hair_rgb(rect, tip=False):
    _, _, w, h = rect; yy, xx = np.mgrid[0:h, 0:w]
    col = np.convolve(rng.standard_normal(w + 2), [0.3, 0.4, 0.3], "same")[1:w + 1]
    t = np.clip(0.5 + 0.5 * col[None, :] + 0.1 * np.sin(yy * 0.3 + xx), 0, 1)
    c = HAIR_D * (1 - t[..., None]) + HAIR_L * t[..., None]
    return c

for i, (name, parent, mat, _, _, _) in enumerate(P):
    for f, r in faces(i).items():
        _, _, w, h = r; yy, xx = np.mgrid[0:h, 0:w]
        a = None; g = None
        if mat == "head":
            if f == "front":
                c = hair_rgb(r); skin = (yy >= 4) & (xx >= 2) & (xx <= 13) & ~((yy >= 13) & ((xx <= 3) | (xx >= 12)))
                c = np.where(skin[..., None], SKIN + rng.standard_normal((h, w))[..., None] * 1.2, c)
                for col in range(2, 14):                               # flequillo recto con raya al centro
                    n = 4 + (2 if col in (2, 3, 12, 13) else (1 if col in (4, 11) else 0))
                    n = 4 if col in (7, 8) else n
                    c[4:n, col] = HAIR_M
                g = np.zeros((h, w, 3))
                for ex in (3, 9):                                       # ojos grandes violeta
                    c[7, ex:ex + 4] = (58, 38, 98); c[7, ex] = c[7, ex + 3] = (40, 28, 70)
                    for row, col_ in ((8, (170, 128, 244)), (9, (136, 96, 224)), (10, (96, 64, 196))):
                        c[row, ex + 1:ex + 3] = col_; g[row, ex + 1:ex + 3] = GLOWV * 0.5
                    c[8:11, ex] = (226, 212, 240); c[8:11, ex + 3] = (226, 212, 240)
                    c[8, ex + 1] = (255, 255, 255); g[8, ex + 1] = 0
                    c[11, ex:ex + 4] = (214, 190, 214)
                c[12, 2:4] = (246, 190, 204); c[12, 12:14] = (246, 190, 204)
                c[12, 7:9] = (226, 202, 214); c[13, 7:9] = (214, 134, 152)
            elif f in ("left", "right"):
                c = hair_rgb(r); sk = ((xx >= w - 3) if f == "right" else (xx < 3)) & (yy >= 7)
                c = np.where(sk[..., None], SKIN, c)
            elif f == "bottom": c = np.zeros((h, w, 3)) + SKIN_D
            else: c = hair_rgb(r)
        elif mat == "hood":
            c, g = robe_rgb(r); a = np.full((h, w), 255.)
            inner = np.array([34, 22, 62.])
            if f == "front":
                a[3:, 3:17] = 0                                         # ventana del rostro
                win = (xx == 2) | (xx == 17) | (yy == 2)
                win &= (xx >= 2) & (xx <= 17) & (yy >= 2)
                c = np.where(win[..., None], np.where(((xx + yy) % 4 < 2)[..., None], TRIM, TRIM_D), c); g = np.where(win[..., None], GLOWV * 0.6, g)
            elif f == "bottom": a = np.zeros((h, w))
            else:
                c = np.where((yy >= h - 2)[..., None], np.where(((xx + yy) % 4 < 2)[..., None], TRIM, TRIM_D), c); g = np.where((yy >= h - 2)[..., None], GLOWV * 0.5, g)
        elif mat == "hair":
            c = hair_rgb(r); a = np.full((h, w), 255.)
            if f in SIDES:
                cut = np.array([int(5 * abs(np.sin(np.pi * cc / max(1, w) * 1.5 + 0.4))) for cc in range(w)])
                for cc in range(w): a[h - cut[cc]:, cc] = 0
        elif mat == "robe":
            st = (4, w - 6) if f in ("front", "back") else ()
            c, g = robe_rgb(r, stripes=st, edges=(f in ("left", "right"), f in ("left", "right"), False))
            if f == "front":                                            # cuello alto: broches dorados
                pass
        elif mat == "collar":
            c, g = robe_rgb(r); a = np.full((h, w), 255.)
            if f == "front":
                for cx in (4, 11):
                    c[1:3, cx:cx + 2] = GOLD; c[2, cx:cx + 2] = GOLD_D; c[0, cx] = GOLD
        elif mat in ("skirt", "skirt_hem"):
            st = (4, w - 6) if f in ("front", "back") else ()
            c, g = robe_rgb(r, stripes=st, edges=(False, False, mat == "skirt_hem" and f in SIDES))
            a = np.full((h, w), 255.)
            if mat == "skirt_hem" and f in SIDES:
                cut = np.array([int(2 * abs(np.sin(np.pi * cc / 3.0))) for cc in range(w)])
                for cc in range(w): a[h - cut[cc]:, cc] = 0
        elif mat == "cape":
            c, g = robe_rgb(r, stripes=(w // 2 - 1,) if f == "back" else (), edges=(f in ("back", "front"), f in ("back", "front"), f in SIDES)); a = np.full((h, w), 255.)
        elif mat == "arm":
            c = np.zeros((h, w, 3)) + SKIN + rng.standard_normal((h, w))[..., None] * 1.2
            c = np.where((yy < h - 5)[..., None], ROBE, c) if f in SIDES else c    # solo las manos (ultimos 5 texels) son piel; el resto queda tapado por la manga
        elif mat == "sleeve":
            c, g = robe_rgb(r, stripes=(w // 2 - 1,) if f in ("front", "back") else (), edges=(False, False, False)); a = np.full((h, w), 255.)
        elif mat == "bell":
            c, g = robe_rgb(r, edges=(f in SIDES, f in SIDES, f in SIDES)); a = np.full((h, w), 255.)
            if f == "top": a = np.zeros((h, w))
            if f == "bottom": a = np.zeros((h, w))
        put(r, c, a, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")
def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", f"    static final float FEET_Y = {FEET * K:.1f}F;", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx*K)}, {f(by*K)}, {f(bz*K)}, {f(w*K)}, {f(h*K)}, {f(d*K)}, {f(px*K)}, {f(py*K)}, {f(pz*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "alto", FEET, "unidades; atlas hasta y =", y + rowh)
