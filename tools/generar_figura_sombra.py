#!/usr/bin/env python3
"""Texturas de la silueta de sombra (M2): shadow_figure.png (casi negro, con un degradado muy leve para que no sea plano)
y shadow_figure_glow.png (gris muy tenue que se dibuja emisivo para que se distinga en la oscuridad)."""
from PIL import Image
import numpy as np
D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
rng = np.random.default_rng(5)
base = np.zeros((32, 64, 4), np.uint8)
v = 5 + (np.linspace(0, 1, 32)[:, None] * 5) + rng.integers(0, 3, (32, 64))
base[..., 0] = v; base[..., 1] = v; base[..., 2] = v + 3; base[..., 3] = 255
Image.fromarray(base, "RGBA").save(D + "shadow_figure.png")
glow = np.zeros((32, 64, 4), np.uint8)
g = 20 + (np.linspace(1, 0, 32)[:, None] * 10) + rng.integers(0, 4, (32, 64))
glow[..., 0] = g; glow[..., 1] = g; glow[..., 2] = g + 8; glow[..., 3] = 255
Image.fromarray(glow, "RGBA").save(D + "shadow_figure_glow.png")
print("ok")
