#!/usr/bin/env python3
"""Modelo y texturas de la aparicion de Satella, la Bruja de la Envidia (M2). Una sola fuente de verdad: este script escribe
 - src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java  (cubos + UV)
 - textures/entity/satella.png y satella_glow.png (128x128)
CANON usado (otakumode / MyAnimeList, ambos sobre el arco del te con Echidna): semielfa delgada, cabello plateado muy largo, ojos azul-violeta,
vestido hecho de sombras negras que late con su corazon, y una sombra negra le cubre el rostro por encima del cuello. Por eso NO tiene cara visible
(canon) y no copia el rostro de Emilia. ADAPTACION: proporciones, flotar sobre el suelo, mechones y jirones animados, el brillo violeta del vestido."""
import math, numpy as np
from PIL import Image, ImageFilter

W = H = 128
rng = np.random.default_rng(77)

# name, parent, material, (w,h,d), box origin (x,y,z) relative to pivot, pivot offset (px,py,pz) relative to parent pivot
P = []
def part(name, parent, mat, size, box, piv): P.append((name, parent, mat, size, box, piv))

# ---- cabeza (cubierta por la sombra) y cabello
part("head", "", "veil", (7, 8, 7), (-3.5, -8, -3.5), (0, 2, 0))
part("hair_cap", "head", "hair", (8, 3, 8), (-4, -8.5, -4), (0, 0, 0))
part("hair_b1", "head", "hair", (8, 8, 2), (-4, 0, 0), (0, -6.5, 3.5))
part("hair_b2", "hair_b1", "hair", (7.4, 9, 1.8), (-3.7, 0, 0), (0, 8, 0.1))
part("hair_b3", "hair_b2", "hair", (6.4, 9, 1.6), (-3.2, 0, 0), (0, 9, 0.1))
part("hair_b4", "hair_b3", "hair", (4.6, 8, 1.4), (-2.3, 0, 0), (0, 9, 0.1))
part("hair_lock_r", "head", "hair", (2, 15, 1.6), (-1, 0, -0.8), (-4.4, -3.5, -2.2))
part("hair_lock_l", "head", "hair", (2, 15, 1.6), (-1, 0, -0.8), (4.4, -3.5, -2.2))
# ---- torso, vestido de sombras
part("body", "", "dress", (6, 11, 3.6), (-3, 0, -1.8), (0, 2, 0))
part("skirt_1", "", "dress", (7, 5, 5), (-3.5, 0, -2.5), (0, 12.5, 0))
part("skirt_2", "skirt_1", "dress", (9.4, 5, 7.4), (-4.7, 0, -3.7), (0, 5, 0))
part("skirt_3", "skirt_2", "dress", (11.6, 3, 9.6), (-5.8, 0, -4.8), (0, 5, 0))
for i in range(8):
    a = i * math.pi / 4
    part(f"wisp_{i}", "skirt_3", "dress", (1.8, 9, 0.5), (-0.9, 0, -0.25), (math.cos(a) * 5.4, 2.6, math.sin(a) * 4.5))
# ---- brazos palidos con mangas de sombra
part("arm_r", "", "skin", (2.2, 13, 2.2), (-1.1, -1, -1.1), (-4.2, 3, 0))
part("arm_l", "", "skin", (2.2, 13, 2.2), (-1.1, -1, -1.1), (4.2, 3, 0))
part("sleeve_r", "arm_r", "dress", (3.6, 6, 3.6), (-1.8, -1.2, -1.8), (0, 0, 0))
part("sleeve_l", "arm_l", "dress", (3.6, 6, 3.6), (-1.8, -1.2, -1.8), (0, 0, 0))

# ---- empaquetado en el atlas (cada caja ocupa 2(d+w) x (d+h))
cells = []
for i, (n, par, mat, (w, h, d), box, piv) in enumerate(P):
    cells.append((i, math.ceil(2 * (d + w)), math.ceil(d + h)))
order = sorted(cells, key=lambda c: -c[2])
x = y = rowh = 0; pos = {}
for i, cw, ch in order:
    if x + cw > W: x = 0; y += rowh; rowh = 0
    pos[i] = (x, y, cw, ch); x += cw; rowh = max(rowh, ch)
assert y + rowh <= H, (y + rowh)

def noise2(w, h, scale):
    n = rng.standard_normal((h // scale + 2, w // scale + 2))
    return np.asarray(Image.fromarray(n.astype(np.float32)).resize((w, h), Image.BICUBIC))

tex = np.zeros((H, W, 4), np.uint8); glow = np.zeros((H, W, 4), np.uint8)
tex[..., 3] = 255; glow[..., 3] = 255
for i, (n, par, mat, size, box, piv) in enumerate(P):
    x0, y0, cw, ch = pos[i]
    yy = np.linspace(0, 1, ch)[:, None] * np.ones((1, cw)); xx = np.arange(cw)[None, :] * np.ones((ch, 1))
    nz = noise2(cw, ch, 2) if cw > 3 and ch > 3 else np.zeros((ch, cw))
    if mat == "hair":      # plata muy larga: vetas verticales, puntas algo mas frias
        streak = 0.88 + 0.12 * np.sin(xx * 1.9 + nz * 1.5) + 0.04 * nz
        base = np.stack([208 - 40 * yy, 212 - 36 * yy, 232 - 22 * yy], -1) * streak[..., None]
        g = np.stack([26 + 0 * yy, 28 + 0 * yy, 40 + 0 * yy], -1)           # brillo muy tenue para distinguirlo de noche
    elif mat == "skin":
        base = np.stack([234 - 8 * yy, 216 - 8 * yy, 224 - 6 * yy], -1) * (1 + 0.02 * nz)[..., None]
        g = np.zeros((ch, cw, 3))
    elif mat == "veil":    # la sombra que le cubre el rostro: negra, con bruma
        base = np.stack([5 + 2 * nz, 3 + 2 * nz, 9 + 3 * nz], -1).clip(0, 255)
        g = np.stack([22 + 8 * nz, 8 + 4 * nz, 38 + 12 * nz], -1).clip(0, 255)
    else:                  # vestido de sombras: negro, con filamentos violeta que laten
        streak = 0.5 + 0.5 * np.sin(xx * 1.3 + nz * 2.0)
        base = np.stack([9 + 3 * nz, 7 + 2 * nz, 16 + 4 * nz], -1).clip(0, 255)
        g = np.stack([(96 * streak + 14) * (0.35 + 0.65 * yy), (44 * streak + 6) * (0.35 + 0.65 * yy), (150 * streak + 24) * (0.35 + 0.65 * yy)], -1).clip(0, 255)
    tex[y0:y0 + ch, x0:x0 + cw, :3] = np.clip(base, 0, 255).astype(np.uint8)
    glow[y0:y0 + ch, x0:x0 + cw, :3] = np.clip(g, 0, 255).astype(np.uint8)
D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
Image.fromarray(tex, "RGBA").save(D + "satella.png")
Image.fromarray(glow, "RGBA").save(D + "satella_glow.png")

def f(v): return ("%.2fF" % v)
lines = ["package com.mzcheckpoint.client.witch;", "",
         "/** GENERADO por tools/generar_satella.py (no editar a mano): cubos y UV de la aparicion de Satella (M2). */",
         "final class SatellaLayout {", "    private SatellaLayout() {}",
         "    record Part(String name, String parent, int u, int v, float x, float y, float z, float w, float h, float d, float px, float py, float pz) {}",
         f"    static final int TEX = {W};", "    static final Part[] PARTS = {"]
for i, (n, par, mat, (w, h, d), (bx, by, bz), (px, py, pz)) in enumerate(P):
    u, v, _, _ = pos[i]
    lines.append(f'        new Part("{n}", "{par}", {u}, {v}, {f(bx)}, {f(by)}, {f(bz)}, {f(w)}, {f(h)}, {f(d)}, {f(px)}, {f(py)}, {f(pz)}),')
lines += ["    };", "}", ""]
open("src/main/java/com/mzcheckpoint/client/witch/SatellaLayout.java", "w").write("\n".join(lines))
print("partes:", len(P), "atlas usado hasta y =", y + rowh)
