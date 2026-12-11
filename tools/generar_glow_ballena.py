#!/usr/bin/env python3
"""Genera los overlays emisivos de la Ballena Blanca (Rayo del Cuerno) a partir de la textura ORIGINAL (que no se modifica):
  leviathan_glow.png          ojos (head_5 y head_10) + aro (Halo_0..2) + cuerno (horn_2..4, mas fuerte hacia la punta)
  leviathan_glow_one_eye.png  igual pero sin el ojo -x (head_5): el que pierde la Ballena (la textura 'moribunda' lo borra)
Fondo transparente: el render 'eyes' solo dibuja los pixeles con alfa. Uso: python3 tools/generar_glow_ballena.py"""
import os
from PIL import Image

D = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'mzcheckpoint', 'textures', 'entity')
src = Image.open(os.path.join(D, 'leviathan.png')).convert('RGBA'); px = src.load()
CUBES_EYE = {'head_5': (280, 440, 2, 53, 25), 'head_10': (440, 981, 2, 53, 25)}
CUBES_HALO = [(952, 1049, 100, 2, 100), (10, 4, 8, 12, 8), (0, 24, 4, 8, 4)]
CUBES_HORN = [((826, 487, 14, 14, 14), 0.50), ((890, 1034, 10, 18, 10), 0.75), ((1044, 183, 6, 14, 6), 1.00)]

def rect(u, v, w, h, d): return u, v, u + 2 * d + 2 * w, v + d + h

def build(skip_eye):
    out = Image.new('RGBA', src.size, (0, 0, 0, 0)); po = out.load()
    for name, c in CUBES_EYE.items():
        if name == skip_eye: continue
        x0, y0, x1, y1 = rect(*c)
        for y in range(y0, y1):
            for x in range(x0, x1):
                r, g, b, a = px[x, y]
                if a < 10: continue
                sat = max(r, g, b) - min(r, g, b); luma = (r + g + b) / 765
                if r + g + b < 210: po[x, y] = (255, 235, 255, 255)                                   # pupila / parpado oscuro -> nucleo casi blanco
                elif sat > 45: po[x, y] = (int(150 + 100 * luma), int(60 + 90 * luma), 255, 255)    # iris dorado -> violeta intenso
    for c in CUBES_HALO:                                                                          # el aro ya es violeta: se realza
        x0, y0, x1, y1 = rect(*c)
        for y in range(y0, y1):
            for x in range(x0, x1):
                r, g, b, a = px[x, y]
                if a >= 10: po[x, y] = (min(255, r + 40), min(255, g + 50), 255, 255)
    for c, k in CUBES_HORN:                                                                       # hueso blanco -> violeta, mas vivo hacia la punta
        x0, y0, x1, y1 = rect(*c)
        for y in range(y0, y1):
            for x in range(x0, x1):
                r, g, b, a = px[x, y]
                if a < 10: continue
                l = (r + g + b) / 765
                po[x, y] = (int(k * (120 + 135 * l)), int(k * (50 + 120 * l)), int(k * 255), 255)
    return out

build(None).save(os.path.join(D, 'leviathan_glow.png'), optimize=True)
build('head_5').save(os.path.join(D, 'leviathan_glow_one_eye.png'), optimize=True)
print('ok')
