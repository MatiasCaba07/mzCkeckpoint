#!/usr/bin/env python3
"""Modelo y texturas de la aparicion de Satella, la Bruja de la Envidia (M2). Una sola fuente de verdad: este script escribe
 - src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java  (cubos + UV; unidades x K, el render las reduce a 1/K)
 - textures/entity/satella.png y satella_glow.png (256x256, 2 texels por unidad: rostro de 16x16)
DISEÑO (v4, por pedido del usuario con 3 referencias: dos ilustraciones de fans y una captura de un mod): capucha negra con interior azul oscuro, rostro visible
estilo Emilia (cabello lavanda-plateado con flequillo, ojos violeta), hombros descubiertos con collar negro, vestido negro con adornos y rosas doradas en las caderas,
mangas campana muy anchas con borde festoneado gris-violeta, falda corta con volante, forro rojo oscuro, medias negras largas y tacones rojos.
Canon (arco del te con Echidna): semielfa delgada, cabello plateado muy largo, ojos azul-violeta, vestido de sombras que late con su corazon. ADAPTACION (no canon):
rosas doradas, capucha, forro rojo, tacones, flotar sobre el suelo y mechones/jirones animados."""
import math, numpy as np
from PIL import Image

K = 2
W = H = 256
rng = np.random.default_rng(77)

P = []
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

part("head", "", "head", (8, 8, 8), (-4, -8, -4), (0, 2, 0))
part("hood", "head", "hood", (10, 9, 10), (-5, -9, -5), (0, 0, 0))
part("hair_b1", "head", "hair", (9, 8, 2), (-4.5, 0, 0), (0, -3.0, 5.2))
part("hair_b2", "hair_b1", "hair", (8.5, 7, 1.5), (-4.25, 0, 0), (0, 8, 0.1))
part("hair_b3", "hair_b2", "hair", (7.5, 6, 1.5), (-3.75, 0, 0), (0, 7, 0.1))
part("hair_b4", "hair_b3", "hair_tip", (5.5, 5, 1.5), (-2.75, 0, 0), (0, 6, 0.1))
part("hair_lock_r", "head", "lock", (2, 15, 1.5), (-1, 0, -0.75), (-4.3, -3.5, -2.6))
part("hair_lock_l", "head", "lock", (2, 15, 1.5), (-1, 0, -0.75), (4.3, -3.5, -2.6))
part("body", "", "body", (6, 11, 4), (-3, 0, -2), (0, 2, 0))
part("shawl", "", "trim", (6.5, 1, 4.5), (-3.25, 3.2, -2.25), (0, 2, 0))
part("skirt_1", "", "skirt", (7, 3, 5), (-3.5, 0, -2.5), (0, 12.5, 0))
part("skirt_2", "skirt_1", "skirt", (9.5, 3, 7.5), (-4.75, 0, -3.75), (0, 3, 0))
part("skirt_3", "skirt_2", "ruffle", (12, 2.5, 10), (-6, 0, -5), (0, 3, 0))
for i in range(8):
    a = i * math.pi / 4
    part(f"wisp_{i}", "skirt_3", "wisp", (2, 4.5, 0.5), (-1, 0, -0.25), (math.cos(a) * 5.6, 2.0, math.sin(a) * 4.6))
part("leg_r", "", "leg", (2.5, 10.5, 2.5), (-1.25, 0, -1.25), (-1.7, 13.5, 0))
part("leg_l", "", "leg", (2.5, 10.5, 2.5), (-1.25, 0, -1.25), (1.7, 13.5, 0))
part("arm_r", "", "arm", (2, 13, 2), (-1, -1, -1), (-4.2, 3, 0))
part("arm_l", "", "arm", (2, 13, 2), (-1, -1, -1), (4.2, 3, 0))
part("sleeve_r", "arm_r", "sleeve", (3.5, 3, 3.5), (-1.75, 2.5, -1.75), (0, 0, 0))
part("sleeve_l", "arm_l", "sleeve", (3.5, 3, 3.5), (-1.75, 2.5, -1.75), (0, 0, 0))
part("cuff_r", "arm_r", "bell", (6.5, 10, 6.5), (-3.25, 5.5, -3.25), (0, 0, 0))
part("cuff_l", "arm_l", "bell", (6.5, 10, 6.5), (-3.25, 5.5, -3.25), (0, 0, 0))
part("gem_r", "", "rose", (4, 4, 2), (-2, -2, -1), (-4.6, 13, -2.9))
part("gem_l", "", "rose", (4, 4, 2), (-2, -2, -1), (4.6, 13, -2.9))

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
SIDES = ("front", "back", "left", "right")

def put(rect, rgb, alpha=None, g=None):
    x0, y0, w, h = rect
    tex[y0:y0 + h, x0:x0 + w, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    tex[y0:y0 + h, x0:x0 + w, 3] = 255 if alpha is None else np.clip(alpha, 0, 255).astype(np.uint8)
    glow[y0:y0 + h, x0:x0 + w, :3] = np.clip(np.zeros((h, w, 3)) if g is None else g, 0, 255).astype(np.uint8)

def grid(rect): return np.mgrid[0:rect[3], 0:rect[2]]
def blank(rect, rgb): return np.zeros((rect[3], rect[2], 3)) + np.array(rgb, float)

HAIR_L, HAIR_M, HAIR_D = np.array([240, 238, 252.]), np.array([204, 200, 230.]), np.array([150, 144, 188.])
def hair_rgb(rect, flow=0.0, tip=0.0):
    yy, xx = grid(rect); _, _, w, h = rect
    col = np.convolve(rng.standard_normal(w + 2), [0.3, 0.4, 0.3], "same")[1:w + 1]
    t = np.clip(0.5 + 0.35 * col[None, :] + 0.12 * np.sin(yy * 0.35 + xx * 0.9 + flow), 0, 1)
    c = HAIR_D * (1 - t[..., None]) + HAIR_M * t[..., None]
    hi = (np.sin(xx * 1.7 + col[None, :] * 3) > 0.82)
    c = np.where(hi[..., None], HAIR_L, c)
    return c * (1 - 0.12 * tip * yy[..., None] / max(1, h))
def hair_glow(rect): return blank(rect, (14, 14, 26))

SKIN = np.array([242, 228, 234.]); SKIN_D = np.array([216, 198, 212.])
def skin_rgb(rect, shade=0.0):
    yy, xx = grid(rect); n = rng.standard_normal(yy.shape) * 1.5
    return SKIN * (1 - shade) + SKIN_D * shade + n[..., None]

DRESS = np.array([14, 11, 24.]); GOLD_L = np.array([232, 184, 84.]); GOLD_D = np.array([156, 108, 40.]); GRAY = np.array([150, 140, 176.]); RED = np.array([128, 28, 46.])
def dress_rgb(rect):
    yy, xx = grid(rect); n = rng.standard_normal(yy.shape)
    return DRESS + n[..., None] * np.array([2.0, 1.5, 3.0]), blank(rect, (8, 3, 15))

def scallop(rect, period, depth, rows_from_bottom=None):
    """alpha 0 en el borde inferior con festones; devuelve alpha."""
    _, _, w, h = rect
    a = np.full((h, w), 255.)
    for c in range(w):
        cut = int(round(depth * (0.5 + 0.5 * math.cos(2 * math.pi * (c + 0.5) / period))))
        if cut: a[h - cut:, c] = 0
    return a

for i, (name, parent, mat, _, _, _) in enumerate(P):
    F = faces(i)
    for f, r in F.items():
        _, _, w, h = r; yy, xx = grid(r)
        a = None; g = None
        if mat == "head":
            if f == "front":
                c = hair_rgb(r); g = hair_glow(r)
                win = (yy >= 4) & (xx >= 3) & (xx <= 12)
                c = np.where(win[..., None], skin_rgb(r, 0.06), c); g = np.where(win[..., None], 0, g)
                # flequillo recto sobre la frente, con una pequeña abertura al centro
                for col in range(3, 13):
                    n = 4 + (1 if col in (7, 8) else 0) + (1 if col % 3 == 0 else 0)
                    c[4:n, col] = hair_rgb((0, 0, 1, n - 4))[:, 0]; g[4:n, col] = (14, 14, 26)
                # ojos grandes violeta: pestaña oscura arriba, iris con degradado, brillo blanco
                for ex in (4, 9):
                    c[7, ex:ex + 3] = (52, 34, 84)
                    c[8, ex:ex + 3] = (150, 110, 230); c[9, ex:ex + 3] = (96, 66, 190)
                    c[8, ex] = (252, 246, 255)
                    g[8, ex:ex + 3] = (120, 80, 200); g[9, ex:ex + 3] = (90, 56, 160); g[8, ex] = 0
                c[10, 3:5] = (246, 188, 200); c[10, 11:13] = (246, 188, 200)
                c[10, 7:9] = (226, 202, 214); c[12, 7:9] = (214, 136, 152)
            elif f in ("left", "right"):
                c = hair_rgb(r); g = hair_glow(r)
                sk = ((xx >= w - 5) if f == "right" else (xx < 5)) & (yy >= 6)
                c = np.where(sk[..., None], skin_rgb(r, 0.2), c); g = np.where(sk[..., None], 0, g)
            elif f == "bottom":
                c = skin_rgb(r, 0.4); g = None
            else:
                c = hair_rgb(r); g = hair_glow(r)
        elif mat == "hood":
            c, g = dress_rgb(r)
            inner = np.array([14, 22, 62.])                       # interior azul oscuro
            if f == "front":
                a = np.full((h, w), 255.); a[5:, 4:16] = 0       # ventana del rostro
            elif f == "bottom":
                a = np.zeros((h, w)); c = blank(r, inner)
            elif f in ("left", "right"):
                a = np.full((h, w), 255.); a[h - 3:, :] = 0
                c = np.where((xx < 2)[..., None], blank(r, inner), c) if f == "left" else np.where((xx >= w - 2)[..., None], blank(r, inner), c)
            elif f == "back":
                a = np.full((h, w), 255.); a[h - 3:, :] = 0
        elif mat in ("hair", "hair_tip", "lock"):
            c = hair_rgb(r, flow=i, tip=1.0); g = hair_glow(r)
            if f in SIDES:
                if mat == "hair_tip":
                    cut = np.array([int(h * 0.55 * abs(math.sin(math.pi * cc / w * 3 + 0.5))) for cc in range(w)])
                    a = np.full((h, w), 255.)
                    for cc in range(w): a[h - cut[cc]:, cc] = 0
                elif mat == "lock":
                    cut = np.array([int(5 * abs(math.sin(math.pi * cc / w * 2 + 0.5))) for cc in range(w)])
                    a = np.full((h, w), 255.)
                    for cc in range(w): a[h - cut[cc]:, cc] = 0
        elif mat == "body":
            c, g = dress_rgb(r); a = np.full((h, w), 255.)
            if f in ("front", "back"):
                mid = (w - 1) / 2
                scoop = (yy < 4) | ((yy < 7) & (np.abs(xx - mid) < 5 - (yy - 4) * 1.3))
                if f == "back": scoop = (yy < 4) | ((yy < 6) & (np.abs(xx - mid) < 4))
                c = np.where(scoop[..., None], skin_rgb(r, 0.12), c); g = np.where(scoop[..., None], 0, g)
                edge = scoop & ~np.roll(np.roll(scoop, -1, 0), 0, 1) & (yy < h - 2)      # borde inferior del escote: rosas pequeñas doradas
                if f == "front":
                    c = np.where(edge[..., None], np.where(((xx // 2) % 2 == 0)[..., None], GOLD_L, GOLD_D), c); g = np.where(edge[..., None], 0, g)
                waist = (yy >= 14) & (yy <= 14) & (np.abs(xx - (w - 1) / 2) < 6)
                c = np.where(waist[..., None], np.array([34, 24, 54.]), c)
        elif mat == "trim":
            c = np.where(((xx // 2 + yy) % 2 == 0)[..., None], blank(r, GOLD_L), blank(r, GOLD_D)); a = np.full((h, w), 255.)
        elif mat in ("skirt", "ruffle"):
            c, g = dress_rgb(r); a = np.full((h, w), 255.)
            if mat == "ruffle":
                c = blank(r, GRAY) + rng.standard_normal((h, w))[..., None] * 3; g = blank(r, (12, 8, 22))
                if f in SIDES: a = scallop(r, 4, 2)
                if f in SIDES: c = np.where((yy < 2)[..., None], blank(r, GOLD_D), c)
            elif f in SIDES:
                c = np.where((yy >= h - 1)[..., None], blank(r, (40, 30, 66)), c)
        elif mat == "wisp":
            t = (yy / max(1, h - 1))[..., None]
            c = blank(r, RED) * (0.8 + 0.2 * (1 - t)); g = blank(r, (40, 6, 14)) * (0.3 + t)
            a = np.clip(255 * (1 - t[..., 0] ** 1.6), 50, 255)
        elif mat == "leg":
            c, g = dress_rgb(r); c = c * 0.8; a = np.full((h, w), 255.); g = None
            if f in SIDES:
                c = np.where(((yy >= 2) & (yy <= 4))[..., None], blank(r, GOLD_D), c)
                c = np.where((yy >= h - 4)[..., None], blank(r, RED), c)
            elif f == "bottom": c = blank(r, RED)
        elif mat == "arm":
            c = skin_rgb(r, 0.15)
        elif mat == "sleeve":
            c, g = dress_rgb(r); a = np.full((h, w), 255.)
            if f in SIDES:
                gold = (yy == 0) | ((yy == 1) & (xx % 3 == 0))
                c = np.where(gold[..., None], blank(r, GOLD_L), c)
        elif mat == "bell":
            c, g = dress_rgb(r); a = np.full((h, w), 255.)
            if f in SIDES:
                c = np.where((yy >= h - 3)[..., None], blank(r, GRAY), c) + 0
                a = scallop(r, 6, 2)
            if f == "top": a = np.zeros((h, w))
            if f == "bottom": a = np.zeros((h, w))
        elif mat == "rose":
            cx, cy = (w - 1) / 2, (h - 1) / 2
            rad = np.hypot(xx - cx, yy - cy); ang = np.arctan2(yy - cy, xx - cx)
            ring = np.sin(rad * 2.1 + ang * 1.0)
            c = np.where((ring > 0)[..., None], blank(r, GOLD_L), blank(r, GOLD_D)); g = None
            if f == "front": g = blank(r, (40, 26, 8)) * (ring > 0)[..., None]
            if f in ("top", "bottom", "left", "right", "back"): c = blank(r, GOLD_D) + 0
            a = np.full((h, w), 255.)
        put(r, c, a, g)

D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")

def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). Unidades x%d (el render escala 1/%d). */" % (K, K),
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", f"    static final int K = {K};", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx*K)}, {f(by*K)}, {f(bz*K)}, {f(w*K)}, {f(h*K)}, {f(d*K)}, {f(px*K)}, {f(py*K)}, {f(pz*K)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "atlas usado hasta y =", y + rowh)
