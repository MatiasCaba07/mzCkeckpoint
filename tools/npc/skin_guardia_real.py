#!/usr/bin/env python3
"""Skin 64x64 (brazos finos) de la Guardia Real: casco y coraza de acero, sobretodo azul con ribete dorado. Dibujada desde cero.
Genera src/main/resources/assets/mzcheckpoint/textures/entity/npc_royal_guard.png. Ejecutar desde la raiz del proyecto."""
import random
from PIL import Image
OUT = "src/main/resources/assets/mzcheckpoint/textures/entity/npc_royal_guard.png"
rng = random.Random(11)
STEEL, STEEL_D, STEEL_L = (150, 158, 170), (104, 112, 126), (196, 204, 214)
BLUE, BLUE_D = (46, 78, 140), (30, 54, 104)
GOLD = (214, 176, 70); SKIN, SKIN_D = (226, 182, 146), (196, 150, 118); HAIR = (74, 52, 38); BOOT = (60, 48, 40)
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

def px(x, y, c, k=1.0, n=10):
    j = 1 + rng.uniform(-n, n) / 100.0
    img.putpixel((x, y), tuple(max(0, min(255, int(v * k * j))) for v in c) + (255,))

def faces(u, v, w, h, d, arm=False):
    """Rectangulos (x, y, ancho, alto) de las 6 caras de una caja con UV estandar de Minecraft."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

def fill(rect, fn):
    x, y, w, h = rect
    for j in range(h):
        for i in range(w): fn(i, j, w, h, x + i, y + j)

def solid(c, k=1.0): return lambda i, j, w, h, X, Y: px(X, Y, c, k)

# ---- cabeza base: piel, pelo corto
for f, r in faces(0, 0, 8, 8, 8).items():
    if f in ("top", "back"): fill(r, solid(HAIR))
    elif f == "bottom": fill(r, solid(SKIN_D))
    else: fill(r, lambda i, j, w, h, X, Y: px(X, Y, HAIR if j < 2 else SKIN, 0.92 if f != "front" else 1.0))
fx, fy, fw, fh = faces(0, 0, 8, 8, 8)["front"]
for ex in (1, 5):
    px(fx + ex, fy + 4, (255, 255, 255)); px(fx + ex + 1, fy + 4, (40, 70, 110))
px(fx + 3, fy + 6, SKIN_D); px(fx + 4, fy + 6, SKIN_D)
# ---- casco (capa exterior de la cabeza, en 32,0): cubre la mitad superior, con guarda nasal
for f, r in faces(32, 0, 8, 8, 8).items():
    if f in ("top",): fill(r, lambda i, j, w, h, X, Y: px(X, Y, STEEL_L if (i + j) % 5 == 0 else STEEL))
    elif f == "bottom": continue
    else:
        fill((r[0], r[1], r[2], 5), lambda i, j, w, h, X, Y: px(X, Y, STEEL_D if j == 4 else STEEL, 1.0, 6))
        if f in ("right", "left", "back"): fill((r[0], r[1] + 5, r[2], 1), solid(STEEL_D))
    if f == "front":
        for j in range(0, 7): px(r[0] + 3, r[1] + j, STEEL_L); px(r[0] + 4, r[1] + j, STEEL_L)
        for i in range(0, 8): px(r[0] + i, r[1], GOLD)
# plumero azul sobre el casco
tx, ty, tw, th = faces(32, 0, 8, 8, 8)["top"]
for i in range(3, 5):
    for j in range(0, 8): px(tx + i, ty + j, BLUE)
# ---- torso base: sobretodo azul con cinturon
for f, r in faces(16, 16, 8, 12, 4).items():
    fill(r, lambda i, j, w, h, X, Y: px(X, Y, BLUE_D if j >= h - 3 and f in ("front", "back", "left", "right") else BLUE, 1.0, 6))
# coraza (capa exterior del torso, 16,32): pechera de acero con franja azul central y ribete dorado
for f, r in faces(16, 32, 8, 12, 4).items():
    if f in ("top", "bottom"): continue
    if f in ("front", "back"):
        fill((r[0], r[1], r[2], 8), lambda i, j, w, h, X, Y: px(X, Y, STEEL_D if j == 7 else (STEEL_L if (i == 1 and j < 6) else STEEL), 1.0, 6))
        for j in range(0, 12): px(r[0] + 3, r[1] + j, BLUE); px(r[0] + 4, r[1] + j, BLUE)
        for j in range(8, 12): px(r[0] + 2, r[1] + j, BLUE); px(r[0] + 5, r[1] + j, BLUE)
        for i in range(0, 8): px(r[0] + i, r[1] + 11, GOLD)
        if f == "front": px(r[0] + 3, r[1] + 3, GOLD); px(r[0] + 4, r[1] + 3, GOLD); px(r[0] + 3, r[1] + 4, GOLD); px(r[0] + 4, r[1] + 4, GOLD)   # emblema
    else:
        fill((r[0], r[1], r[2], 8), solid(STEEL))
        fill((r[0], r[1] + 8, r[2], 4), solid(BLUE))
# ---- brazos (finos, 3 px): manga azul, hombrera y guantelete de acero (base + capa)
for (u, v, uo, vo) in ((40, 16, 40, 32), (32, 48, 48, 48)):
    for f, r in faces(u, v, 3, 12, 4).items():
        fill(r, lambda i, j, w, h, X, Y: px(X, Y, STEEL_D if j >= h - 3 else BLUE, 1.0, 6) if f not in ("top", "bottom") else px(X, Y, STEEL))
    for f, r in faces(uo, vo, 3, 12, 4).items():
        if f in ("top", "bottom"): continue
        fill((r[0], r[1], r[2], 4), solid(STEEL, 1.0)); fill((r[0], r[1] + 4, r[2], 1), solid(GOLD))
        fill((r[0], r[1] + 9, r[2], 3), solid(STEEL_L, 0.9))
# ---- piernas: pantalon azul oscuro y botas
for (u, v, uo, vo) in ((0, 16, 0, 32), (16, 48, 0, 48)):
    for f, r in faces(u, v, 4, 12, 4).items():
        fill(r, lambda i, j, w, h, X, Y: px(X, Y, BOOT if j >= h - 3 else BLUE_D, 1.0, 6))
    for f, r in faces(uo, vo, 4, 12, 4).items():
        if f in ("top", "bottom"): continue
        fill((r[0], r[1] + 3, r[2], 3), solid(STEEL, 1.0)); fill((r[0], r[1] + 9, r[2], 3), solid(STEEL_D, 1.0))
img.save(OUT)
print("escrito", OUT)
