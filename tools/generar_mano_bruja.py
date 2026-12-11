#!/usr/bin/env python3
"""Genera textures/gui/witch_hand.png (256x256, RGBA): brazos de sombra que suben desde el borde inferior y
convergen hacia el pecho (centro bajo). Referencia: la mano negra de Satella que aprieta el corazon de Subaru
al revelar el Retorno por Muerte (canon). La forma es interpretacion: no hay dibujo oficial usado."""
import numpy as np
from PIL import Image, ImageFilter, ImageDraw
import math, random

S = 256
random.seed(7)
img = Image.new("L", (S, S), 0)
d = ImageDraw.Draw(img)

def arm(x0, ctrl, tip, w0, w1, steps=90):
    pts = []
    for i in range(steps + 1):
        t = i / steps
        x = (1-t)**2*x0[0] + 2*(1-t)*t*ctrl[0] + t*t*tip[0]
        y = (1-t)**2*x0[1] + 2*(1-t)*t*ctrl[1] + t*t*tip[1]
        x += math.sin(t*9 + x0[0])*5*t*(1-t)*2.0
        pts.append((x, y, w0 + (w1-w0)*t**0.8))
    for x, y, w in pts:
        d.ellipse([x-w, y-w, x+w, y+w], fill=255)
    return pts

# cinco brazos largos que convergen (centro del pecho ~ (128, 118))
tips = [(128, 120), (112, 126), (144, 126), (98, 140), (158, 140)]
bases = [(150, 262), (40, 262), (220, 262), (-10, 200), (266, 210)]
for b, tp in zip(bases, tips):
    ctrl = ((b[0]+tp[0])/2 + random.uniform(-60, 60), (b[1]+tp[1])/2 + random.uniform(-20, 30))
    pts = arm(b, ctrl, tp, random.uniform(7, 12), 1.8)
    # dedos: tres filamentos cortos al final del brazo
    x, y, _ = pts[-1]
    for k in range(3):
        ang = math.radians(-90 + (k-1)*34 + random.uniform(-8, 8))
        for j in range(20):
            tt = j/20
            fx = x + math.cos(ang)*tt*20
            fy = y + math.sin(ang)*tt*20
            w = 2.0*(1-tt)+0.5
            d.ellipse([fx-w, fy-w, fx+w, fy+w], fill=255)

a = np.asarray(img.filter(ImageFilter.GaussianBlur(2.2)), dtype=np.float32) / 255.0
# nubes de humo bajas en el borde inferior para que los brazos "salgan" de la oscuridad
yy = np.linspace(0, 1, S)[:, None]
a = np.clip(a * (0.55 + 0.45*np.clip((yy-0.2)/0.5, 0, 1)) , 0, 1)
a = np.clip(a * 1.25, 0, 1)
a[:, :] *= np.clip((1.0 - np.abs(np.linspace(-1, 1, S))[None, :]**6), 0, 1)
out = np.zeros((S, S, 4), np.uint8)
out[..., 3] = (a * 235).astype(np.uint8)
out[..., :3] = 6
Image.fromarray(out, "RGBA").save("src/main/resources/assets/mzcheckpoint/textures/gui/witch_hand.png")
print("ok")
