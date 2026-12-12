#!/usr/bin/env python3
"""Genera textures/entity/<especie>_eyes.png: solo los pixeles de los ojos rojos (canon: Wolgarm y Rata Alada Negra
tienen ojos rojos) sacados de la textura base, para dibujarlos emisivos. La textura base no se modifica."""
from PIL import Image
import numpy as np
D = "src/main/resources/assets/mzcheckpoint/textures/entity/"
for n, (rmin, gmax) in {"wolgarm": (170, 90), "black_winged_rat": (120, 70)}.items():
    im = np.asarray(Image.open(D + n + ".png").convert("RGBA")).astype(int)
    m = (im[..., 0] > rmin) & (im[..., 1] < gmax) & (im[..., 2] < gmax) & (im[..., 3] > 0)
    out = np.zeros(im.shape, np.uint8)
    out[m] = (255, 36, 24, 255)
    Image.fromarray(out, "RGBA").save(D + n + "_eyes.png")
    print(n, int(m.sum()), "px")
