#!/usr/bin/env python3
"""Genera los recursos del Gran Arbol de Flugel (Ballena Blanca, etapa 2): texturas 32x32, modelos, blockstates, items y lang.
Uso (desde la raiz del proyecto):  python3 -I tools/art/gen_flugel_resources.py
Determinista (semillas fijas), sin red. Requiere Pillow y numpy. Todo es original: corteza plateada de tonos frios, copa verde-azulada
con motas de luz, hojas claras de color crema-menta y una placa de bronce con runa de luz (el punto de resonancia).
Bloques: flugel_bark (columna), flugel_leaves, flugel_leaves_pale, flugel_resonance_plate.
"""
import json, os, sys
import numpy as np
from PIL import Image

N = 32
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "mzcheckpoint")
NS = "mzcheckpoint"

BARK = [(52, 57, 70), (78, 84, 96), (108, 113, 122), (140, 144, 148), (170, 172, 168), (199, 199, 189), (222, 220, 206)]
MOSS = [(36, 70, 52), (58, 104, 70), (92, 138, 88)]
LEAF = [(14, 46, 48), (22, 74, 66), (34, 102, 82), (54, 132, 96), (88, 164, 112), (132, 192, 132)]
PALE = [(104, 146, 140), (146, 186, 172), (184, 214, 192), (214, 232, 208), (240, 244, 226), (252, 250, 238)]
BRONZE = [(58, 40, 24), (96, 66, 34), (140, 100, 50), (186, 142, 72), (224, 186, 108)]
SLATE = [(20, 26, 36), (30, 40, 54), (42, 56, 72)]
GLOW = [(70, 170, 190), (130, 224, 226), (214, 250, 246)]


def noise(rng, cx, cy):
    """Ruido de valor tileable NxN en [0,1] con cx x cy celdas."""
    g = rng.random((cy, cx))
    ys = np.linspace(0, cy, N, endpoint=False); xs = np.linspace(0, cx, N, endpoint=False)
    y0 = ys.astype(int); x0 = xs.astype(int); fy = ys - y0; fx = xs - x0
    fy = fy * fy * (3 - 2 * fy); fx = fx * fx * (3 - 2 * fx)
    y1 = (y0 + 1) % cy; x1 = (x0 + 1) % cx
    a = g[y0][:, x0]; b = g[y0][:, x1]; c = g[y1][:, x0]; d = g[y1][:, x1]
    top = a * (1 - fx)[None, :] + b * fx[None, :]
    bot = c * (1 - fx)[None, :] + d * fx[None, :]
    return top * (1 - fy)[:, None] + bot * fy[:, None]


def ramp(colors, v):
    idx = np.clip((np.asarray(v) * len(colors)).astype(int), 0, len(colors) - 1)
    return np.array(colors, dtype=np.uint8)[idx]


def save(arr, name):
    path = os.path.join(ASSETS, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(arr.astype(np.uint8), "RGB").save(path)


def bark_side():
    rng = np.random.default_rng(20261203)
    v = 0.55 * noise(rng, 8, 2) + 0.30 * noise(rng, 16, 4) + 0.15 * noise(rng, 4, 8)
    cols = rng.random(N)
    fur = np.zeros((N, N))
    for x in range(N):                                    # vertical furrows with breaks (dark) and plates (light)
        if cols[x] < 0.34:
            y = 0
            while y < N:
                ln = int(rng.integers(5, 15)); gap = int(rng.integers(1, 5))
                for k in range(ln):
                    fur[(y + k) % N, x] = 1.0
                y += ln + gap
    v = v - 0.30 * fur
    v = v + 0.10 * np.roll(fur, 1, axis=1) * -1 + 0.08 * np.roll(fur, -1, axis=1)   # light on the right lip of each furrow
    v = np.clip((v - 0.15) / 0.75, 0, 0.999)
    img = ramp(BARK, v)
    # thin moss only inside the darkest furrows near the bottom, never across the surface
    for y in range(N):
        for x in range(N):
            if fur[y, x] > 0 and v[y, x] < 0.28 and rng.random() < 0.28 + 0.25 * (y / N):
                img[y, x] = MOSS[int(rng.integers(0, 3))]
    return img


def bark_top():
    rng = np.random.default_rng(20261204)
    yy, xx = np.mgrid[0:N, 0:N]
    r = np.hypot(xx - 15.5, yy - 15.5)
    rings = (np.sin(r * 1.35 + 0.8 * noise(rng, 4, 4)) + 1) / 2
    v = np.clip(0.28 + 0.5 * rings + 0.14 * noise(rng, 6, 6) - (r > 14.5) * 0.18, 0, 0.999)
    img = ramp(BARK, v * 0.85)
    img[r < 2.2] = BARK[1]
    return img


def leaves(colors, seed, specks, speck_col, cluster=7):
    rng = np.random.default_rng(seed)
    v = 0.5 * noise(rng, cluster, cluster) + 0.3 * noise(rng, cluster * 2, cluster * 2) + 0.2 * noise(rng, 4, 4)
    img = ramp(colors, np.clip((v - 0.2) / 0.6, 0, 0.999))
    # leaf outlines: darken pixels whose neighbour to the lower-left is brighter by a step (gives clusters depth)
    lum = img.sum(axis=2).astype(int)
    edge = (np.roll(np.roll(lum, 1, 0), 1, 1) - lum) > 40
    img[edge] = (img[edge] * 0.72).astype(np.uint8)
    for _ in range(specks):
        x, y = int(rng.integers(0, N)), int(rng.integers(0, N))
        img[y, x] = speck_col[int(rng.integers(0, len(speck_col)))]
    return img


def plate():
    rng = np.random.default_rng(20261205)
    img = ramp(SLATE, np.clip(0.3 + 0.5 * noise(rng, 5, 5), 0, 0.999))
    for y in range(N):                                    # bronze frame, 3 px, bevelled
        for x in range(N):
            d = min(x, y, N - 1 - x, N - 1 - y)
            if d < 3:
                light = (x + y) < N                       # light from the upper left
                img[y, x] = BRONZE[(3 if light else 1) if d == 0 else (2 if d == 1 else (1 if light else 3))]
    for p in ((4, 4), (27, 4), (4, 27), (27, 27)):         # rivets
        img[p[1], p[0]] = BRONZE[4]; img[p[1] + 1, p[0] + 1] = BRONZE[0]
    cx = cy = 15.5
    for y in range(N):
        for x in range(N):
            d = abs(x - cx) + abs(y - cy)                  # diamond ring + inner ring + vertical line + cross notches
            on = (abs(d - 11) < 0.9) or (abs(d - 5) < 0.9) or (abs(x - cx) < 0.6 and 5 < abs(y - cy) < 11.5)
            on = on or (abs(y - cy) < 0.6 and 5 < abs(x - cx) < 11.5 and abs(x - cx) % 2 < 1.1)
            if on: img[y, x] = GLOW[0] if rng.random() < 0.85 else GLOW[1]
    for dy in range(-1, 2):                                # bright core
        for dx in range(-1, 2):
            img[16 + dy, 16 + dx] = GLOW[2] if abs(dx) + abs(dy) < 2 else GLOW[1]
    return img


MODELS = {
    "flugel_bark": {"parent": "minecraft:block/cube_column", "textures": {"end": f"{NS}:block/flugel_bark_top", "side": f"{NS}:block/flugel_bark"}},
    "flugel_bark_horizontal": {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": f"{NS}:block/flugel_bark_top", "side": f"{NS}:block/flugel_bark"}},
    "flugel_leaves": {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/flugel_leaves"}},
    "flugel_leaves_pale": {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/flugel_leaves_pale"}},
    "flugel_resonance_plate": {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/flugel_resonance_plate"}},
}

LANG = {
    "block.mzcheckpoint.flugel_bark": ("Flugel Bark", "Corteza de Flugel"),
    "block.mzcheckpoint.flugel_leaves": ("Flugel Canopy", "Copa de Flugel"),
    "block.mzcheckpoint.flugel_leaves_pale": ("Pale Flugel Canopy", "Copa clara de Flugel"),
    "block.mzcheckpoint.flugel_resonance_plate": ("Flugel Resonance Plate", "Placa de resonancia de Flugel"),
}


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write("\n")


def merge_lang(fname, idx):
    path = os.path.join(ASSETS, "lang", fname)
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    for k, v in LANG.items():
        data[k] = v[idx]
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False); f.write("\n")


def main():
    textures = {
        "flugel_bark": bark_side(), "flugel_bark_top": bark_top(),
        "flugel_leaves": leaves(LEAF, 20261206, 26, [(172, 226, 196), (210, 244, 226), (132, 192, 132)]),
        "flugel_leaves_pale": leaves(PALE, 20261207, 18, [(255, 232, 238), (255, 255, 250), (200, 226, 210)], cluster=6),
        "flugel_resonance_plate": plate(),
    }
    for name, arr in textures.items():
        save(arr, name)
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, "models", "block", name + ".json"), m)
    write_json(os.path.join(ASSETS, "blockstates", "flugel_bark.json"), {"variants": {
        "axis=y": {"model": f"{NS}:block/flugel_bark"},
        "axis=z": {"model": f"{NS}:block/flugel_bark_horizontal", "x": 90},
        "axis=x": {"model": f"{NS}:block/flugel_bark_horizontal", "x": 90, "y": 90}}})
    for b in ("flugel_leaves", "flugel_leaves_pale", "flugel_resonance_plate"):
        write_json(os.path.join(ASSETS, "blockstates", b + ".json"), {"variants": {"": {"model": f"{NS}:block/{b}"}}})
    for b in ("flugel_bark", "flugel_leaves", "flugel_leaves_pale", "flugel_resonance_plate"):
        write_json(os.path.join(ASSETS, "items", b + ".json"), {"model": {"type": "minecraft:model", "model": f"{NS}:block/{b}"}})
    merge_lang("en_us.json", 0); merge_lang("es_es.json", 1)
    # mean colours for the preview renderer
    means = {n: [int(c) for c in a.reshape(-1, 3).mean(axis=0)] for n, a in textures.items()}
    write_json(os.path.join(ROOT, "tools", "art", "flugel_mean_colors.json"), means)
    print("OK:", ", ".join(textures))


if __name__ == "__main__":
    main()
