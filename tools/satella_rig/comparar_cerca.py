#!/usr/bin/env python3
"""Compara el primer plano del modelo con las referencias 3 (noche) y 4 (primer plano). Uso: python3 tools/satella_rig/comparar_cerca.py <dir> (necesita Satella_frente.png ya generado por vista_rig.py)"""
import sys
from PIL import Image
d = sys.argv[1]; f = Image.open(f"{d}/Satella_frente.png").convert("RGB")
crop = f.crop((230, 60, 632, 640)).resize((804, 1160), Image.NEAREST)
a = Image.open("tools/satella_ref3/ref_noche.png").convert("RGB"); b = Image.open("tools/satella_ref3/ref_primer_plano.png").convert("RGB")
H = 860; W = a.width + b.width + crop.width + 40
s = Image.new("RGB", (W, 1160), (255, 255, 255)); s.paste(a, (0, 0)); s.paste(b, (a.width + 20, 0)); s.paste(crop, (a.width + b.width + 40, 0)); s.save(f"{d}/Comparacion_cerca.png")
