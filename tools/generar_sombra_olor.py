#!/usr/bin/env python3
"""Genera textures/gui/witch_shadow.png (512x288, RGBA): la sombra de la Bruja en los bordes de la vista (M1).
Recurso original y procedural: NEGRO PURO con alfa (la sombra de la Bruja es negra en la obra; sin tintes violetas
de "fantasia oscura"), transparente en el centro y con borde definido, como sombra liquida que avanza desde los
bordes, no como niebla. Adaptacion: el canon no muestra el olor; ver OLOR_DE_LA_BRUJA.md seccion 4.
Determinista (semilla fija). Uso: python3 tools/generar_sombra_olor.py
"""
import os
import numpy as np
from PIL import Image

W, H = 512, 288
rng = np.random.default_rng(1729)
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "src/main/resources/assets/mzcheckpoint/textures/gui/witch_shadow.png")

def value_noise(w, h, cells, rng):
    g = rng.random((cells[1] + 2, cells[0] + 2))
    ys = np.linspace(0, cells[1], h, endpoint=False)
    xs = np.linspace(0, cells[0], w, endpoint=False)
    x0 = xs.astype(int); y0 = ys.astype(int)
    fx = xs - x0; fy = ys - y0
    fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
    a = g[np.ix_(y0, x0)]; b = g[np.ix_(y0, x0 + 1)]
    c = g[np.ix_(y0 + 1, x0)]; d = g[np.ix_(y0 + 1, x0 + 1)]
    top = a + (b - a) * fx[None, :]; bot = c + (d - c) * fx[None, :]
    return top + (bot - top) * fy[:, None]

def fbm(w, h, base, octaves, rng):
    out = np.zeros((h, w)); amp = 1.0; tot = 0.0
    for o in range(octaves):
        cells = (base[0] * 2 ** o, base[1] * 2 ** o)
        out += amp * value_noise(w, h, cells, rng); tot += amp; amp *= 0.5
    return out / tot

ys, xs = np.mgrid[0:H, 0:W]
nx = (xs + 0.5) / W * 2 - 1
ny = (ys + 0.5) / H * 2 - 1
# elliptical distance to the edge: 0 at the center, 1 at the corners' inscribed ellipse
r = np.sqrt((nx * 1.0) ** 2 + (ny * 1.0) ** 2) / np.sqrt(2)
ang = np.arctan2(ny, nx)

# tendrils: noise sampled in polar coordinates, stretched along the radius (they reach inward)
pol = fbm(W, H, (28, 6), 5, rng)
# remap polar: sample the polar noise image by (angle, radius)
ai = ((ang + np.pi) / (2 * np.pi) * (W - 1)).astype(int)
ri = np.clip((r * 1.1 * (H - 1)).astype(int), 0, H - 1)
tendril = pol[ri, ai]
detail = fbm(W, H, (10, 6), 4, rng)

edge = np.clip((r - 0.50) / 0.50, 0, 1)            # 0 inside the clear oval, 1 at the corners
reach = edge * 1.25 + (tendril - 0.5) * 1.1 * edge ** 0.5 + (detail - 0.5) * 0.25
t = np.clip((reach - 0.42) / 0.22, 0, 1)             # narrow band: a defined front, not fog
alpha = t * t * (3 - 2 * t)                          # smoothstep: soft but defined tendril edges

rgb = np.zeros((H, W, 3))
tint = np.clip(edge ** 2, 0, 1)
# pure black: the colour comes only from the alpha
img = np.dstack([rgb, alpha * 255]).astype(np.uint8)
os.makedirs(os.path.dirname(OUT), exist_ok=True)
Image.fromarray(img, "RGBA").save(OUT, optimize=True)
print("escrito", OUT, os.path.getsize(OUT), "bytes; alfa centro", int(alpha[H//2, W//2]*255), "esquina", int(alpha[0, 0]*255))
