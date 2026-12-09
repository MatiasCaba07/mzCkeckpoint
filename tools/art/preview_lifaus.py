#!/usr/bin/env python3
"""Vistas previas del Gran Arbol de Flugel (Ballena Blanca, etapa 2). NO es el render de Minecraft: es un rasterizador propio de voxeles
que usa el color medio de cada textura real y el MISMO modelo Java (GreatTreeModel) volcado por LifausSim.
Uso (desde la raiz):
  javac -sourcepath src/main/java -d /tmp/lif tools/com/mzcheckpoint/lifaus/LifausSim.java
  java -cp /tmp/lif com.mzcheckpoint.lifaus.LifausSim /tmp/lif/tree.bin
  python3 -I tools/art/preview_lifaus.py /tmp/lif/tree.bin previews/lifaus_stage02
"""
import json, os, sys
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
MEAN = json.load(open(os.path.join(HERE, "flugel_mean_colors.json")))
BASE = {1: MEAN["flugel_bark"], 2: MEAN["flugel_bark"], 3: MEAN["flugel_bark"], 4: MEAN["flugel_leaves"], 5: MEAN["flugel_leaves_pale"], 6: MEAN["flugel_resonance_plate"]}
PLATE_GLOW = (120, 225, 230)
SKY_TOP, SKY_BOT = (118, 160, 205), (206, 222, 232)
GRASS = (92, 140, 62)


def load(path):
    raw = open(path, "rb").read()
    n = int(np.frombuffer(raw[:4], ">i4")[0])
    dt = np.dtype([("x", ">i2"), ("y", ">i2"), ("z", ">i2"), ("m", "u1")])
    a = np.frombuffer(raw[4:4 + n * 7], dt)
    return np.stack([a["x"].astype(int), a["y"].astype(int), a["z"].astype(int)], 1), a["m"].astype(int)


def shade(pos, mat):
    """Per-voxel colour: exposed tops lighter, hash variation, plate stays bright."""
    occ = set(map(tuple, pos))
    cols = np.zeros((len(pos), 3))
    for i, ((x, y, z), m) in enumerate(zip(pos, mat)):
        c = np.array(BASE[int(m)], float)
        top = (x, y + 1, z) not in occ
        side = sum((x + dx, y, z + dz) not in occ for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        h = ((x * 73856093) ^ (y * 19349663) ^ (z * 83492791)) & 255
        f = 0.62 + 0.22 * top + 0.04 * side + 0.16 * (h / 255.0)
        if m == 6:
            f = 1.0
            c = np.array(PLATE_GLOW, float) * 0.8 + c * 0.2
        cols[i] = np.clip(c * f, 0, 255)
    return cols.astype(np.uint8)


def sky(w, h):
    img = np.zeros((h, w, 3), np.uint8)
    for y in range(h):
        t = y / (h - 1)
        img[y, :, :] = (np.array(SKY_TOP) * (1 - t) + np.array(SKY_BOT) * t).astype(np.uint8)
    return img


def ortho(pos, cols, axis_h, flip_depth, w=1000, h=1150, scale=6, name="v"):
    """axis_h: 0 -> x horizontal (looking along z), 2 -> z horizontal (looking along x)."""
    img = sky(w, h)
    gy = h - 70
    img[gy:, :, :] = np.array(GRASS, np.uint8)
    d = pos[:, 2 if axis_h == 0 else 0] * (1 if flip_depth else -1)
    order = np.argsort(d)
    cx = w // 2
    for i in order:
        x = pos[i, axis_h]; y = pos[i, 1]
        sx = int(cx + x * scale); sy = int(gy - (y + 1) * scale)
        img[max(0, sy):max(0, sy + scale), max(0, sx):max(0, sx + scale)] = cols[i]
    # player for scale (1.8 high, 0.6 wide), standing 16 blocks left of the axis
    px = int(cx - 22 * scale)
    img[gy - int(1.8 * scale):gy, px:px + max(2, int(0.6 * scale))] = (200, 40, 40)
    return Image.fromarray(img)


def top_view(pos, cols, w=700, scale=7):
    img = np.zeros((w, w, 3), np.uint8); img[:] = GRASS
    order = np.argsort(pos[:, 1])
    c = w // 2
    for i in order:
        sx = int(c + pos[i, 0] * scale); sy = int(c + pos[i, 2] * scale)
        shade_y = 0.72 + 0.28 * (pos[i, 1] / 150.0)
        img[sy:sy + scale, sx:sx + scale] = np.clip(cols[i].astype(float) * shade_y * 1.15, 0, 255)
    im = Image.fromarray(img)
    ImageDraw.Draw(im).ellipse([c - 110 * scale, c - 110 * scale, c + 110 * scale, c + 110 * scale], outline=(240, 240, 120))
    return im


def persp(pos, cols, cam, target, fov_scale, w=1100, h=800, plate=None):
    cam = np.array(cam, float); tgt = np.array(target, float)
    fwd = tgt - cam; fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    rel = pos.astype(float) + 0.5 - cam
    zc = rel @ fwd; xc = rel @ right; yc = rel @ up
    ok = zc > 1.0
    img = sky(w, h)
    # ground plane (flat) with horizon
    hz = None
    gy_screen = None
    order = np.argsort(-zc[ok])
    idx = np.nonzero(ok)[0][order]
    f = fov_scale
    # ground: paint rows below the projected y=0 plane
    for yy in range(h):
        ray_up = (h / 2 - yy) / f
        # direction in camera space (right=0, up=ray_up, fwd=1); ground hit if world y decreases
        dy_world = ray_up * up[1] + fwd[1]
        if dy_world < -1e-4:
            tt = -cam[1] / dy_world
            if tt > 0:
                dist = tt
                shade_g = max(0.55, min(1.0, 1.25 - dist / 700.0))
                img[yy, :, :] = (np.array(GRASS) * shade_g + np.array(SKY_BOT) * (1 - shade_g) * 0.35).astype(np.uint8)
    for i in idx:
        s = f / zc[i]
        sx = w / 2 + xc[i] * s; sy = h / 2 - yc[i] * s
        sz = max(1, int(np.ceil(s * 1.0)))
        x0 = int(sx - sz / 2); y0 = int(sy - sz / 2)
        if x0 + sz < 0 or y0 + sz < 0 or x0 > w or y0 > h: continue
        fog = min(0.55, zc[i] / 1400.0)
        col = cols[i] * (1 - fog) + np.array(SKY_BOT) * fog
        img[max(0, y0):max(0, y0 + sz), max(0, x0):max(0, x0 + sz)] = col
    return Image.fromarray(img)


def main():
    src = sys.argv[1]; out = sys.argv[2]
    os.makedirs(out, exist_ok=True)
    pos, mat = load(src)
    cols = shade(pos, mat)
    ortho(pos, cols, 0, True, name="frontal").save(os.path.join(out, "01_frontal.png"))
    ortho(pos, cols, 2, False, name="lateral").save(os.path.join(out, "02_lateral.png"))
    top_view(pos, cols).save(os.path.join(out, "03_superior.png"))
    # perspective from a distance: the landmark seen from far away
    persp(pos, cols, (260, 40, 330), (0, 85, 0), 900, w=1100, h=900).save(os.path.join(out, "04_perspectiva_lejana.png"))
    persp(pos, cols, (95, 28, 85), (0, 70, 0), 700, w=1100, h=900).save(os.path.join(out, "05_perspectiva_media.png"))
    # looking up from the foot of the tree, from the path (fall direction +X in this dump is q1 -> +Z; plate faces +Z)
    persp(pos, cols, (0.5, 1.7, 33), (0, 22, 0), 900, w=1100, h=900).save(os.path.join(out, "06_desde_el_camino.png"))
    print("vistas en", out)


if __name__ == "__main__":
    main()
