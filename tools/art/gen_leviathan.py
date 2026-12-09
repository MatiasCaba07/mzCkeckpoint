#!/usr/bin/env python3
"""Generates, from tools/art/leviathan_model.py (single source of truth):
  - src/main/java/com/mzcheckpoint/leviathan/LeviathanLayout.java   (cubes, pivots, UVs)
  - src/main/resources/assets/mzcheckpoint/textures/entity/leviathan.png   (original texture, 1 texel = 1 model unit = 1/8 block)
Run:  python3 -I tools/art/gen_leviathan.py        (needs Pillow + numpy; deterministic output)
"""
import os, sys, zlib
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import leviathan_model as M

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
TEX_W = 1024

# ------------------------------------------------------------------ palette (original; ivory / pearl grey, rose-red fins)
def C(r, g, b): return np.array([r, g, b], dtype=np.float32)
IVORY = C(246, 248, 252); IVORY_L = C(255, 255, 255); IVORY_D = C(212, 222, 238)
PEARL = C(198, 210, 234); PEARL_D = C(150, 164, 200); SLATE = C(96, 108, 142); DARK = C(52, 60, 90)
CREAM = C(250, 251, 254)
ROSE = C(176, 40, 150); ROSE_D = C(106, 24, 100); ROSE_L = C(238, 84, 140)
MOUTH = C(196, 68, 92); MOUTH_D = C(150, 40, 66); TONGUE = C(218, 100, 118)
TOOTH = C(247, 243, 230); TOOTH_D = C(206, 198, 180)
BONE = C(242, 242, 244); BONE_D = C(176, 182, 200)


def seed_of(name): return zlib.crc32(name.encode()) & 0xFFFFFFFF


def vnoise(w, h, cell, rng):
    """Smooth value noise in [0,1], w x h."""
    gw, gh = max(2, w // cell + 2), max(2, h // cell + 2)
    g = rng.rand(gh, gw).astype(np.float32)
    im = Image.fromarray((g * 255).astype(np.uint8)).resize((gw * cell, gh * cell), Image.BICUBIC)
    a = np.asarray(im, dtype=np.float32)[:h, :w] / 255.0
    return a


def mix(a, b, t): return a + (b - a) * t[..., None]


def scars(img, rng, n, length=(5, 14), col=(112, 112, 122)):
    h, w, _ = img.shape
    for _ in range(n):
        x, y = rng.randint(0, w), rng.randint(0, h)
        ln = rng.randint(*length)
        dx, dy = rng.choice([-1, 0, 1]), rng.choice([-1, 0, 1])
        if dx == 0 and dy == 0: dx = 1
        c = np.array(col, dtype=np.float32) if rng.rand() < 0.75 else np.array((206, 170, 168), dtype=np.float32)
        for i in range(ln):
            xx, yy = x + dx * i, y + dy * i
            if 0 <= xx < w and 0 <= yy < h:
                img[yy, xx] = img[yy, xx] * 0.45 + c * 0.55


def plate_grid(img, rng, cell, amp, grout):
    """Carved plate look: cells of slightly different brightness separated by faint grout lines."""
    h, w, _ = img.shape
    for cy in range(0, h, cell):
        for cx in range(0, w, cell):
            img[cy:cy + cell, cx:cx + cell] *= 1.0 + (rng.rand() - 0.5) * amp
    img[::cell, :] *= 1 - grout
    img[:, ::cell] *= 1 - grout


def paint(mat, w, h, face, name):
    """Returns an (h, w, 3) float image for one face of a cube."""
    rng = np.random.RandomState(seed_of(name + face))
    n1 = vnoise(w, h, 4, rng); n2 = vnoise(w, h, 9, rng)
    yy = (np.arange(h, dtype=np.float32) / max(1, h - 1))[:, None] * np.ones((1, w), np.float32)
    xx = (np.arange(w, dtype=np.float32) / max(1, w - 1))[None, :] * np.ones((h, 1), np.float32)

    if mat == "w_top":
        img = mix(IVORY_L, IVORY, 0.5 * n2)
        img = mix(img, PEARL, np.clip(n1 - 0.7, 0, 1) * 0.6)
    elif mat == "w_side":                                                       # white head, light blue shade low down
        img = mix(IVORY_L, IVORY, 0.4 * n2)
        img = mix(img, PEARL, np.clip(yy - 0.45, 0, 1) * 1.4)
    elif mat == "b_top":
        img = mix(IVORY, PEARL, 0.4 + 0.3 * n2)
    elif mat == "b_side":                                                       # body behind the head: white back fading to lavender
        img = mix(IVORY, PEARL, np.clip(yy * 1.3, 0, 1) * 0.95)
        img = mix(img, IVORY_L, np.clip(n2 - 0.6, 0, 1))
    elif mat == "w_bottom":
        img = mix(PEARL, PEARL_D, 0.5 * n1)
    elif mat == "stripe":                                                       # grooved throat / belly: blue-grey bands
        band = ((np.arange(h)[:, None] // 2) % 2) * np.ones((1, w))
        img = np.where((band > 0)[..., None], mix(PEARL, IVORY_L, n1) , mix(PEARL_D, SLATE, 0.25 + 0.3 * n1))
    elif mat == "blade_t":                                                      # fin: magenta leading edge on top, pale blade below
        img = mix(IVORY_L, PEARL, np.clip(yy, 0, 1) * 0.8)
        img = np.where((yy < 0.30)[..., None], mix(ROSE, ROSE_L, n1 * 0.7), img)
    elif mat == "blade_b":                                                      # pale on top, magenta underside
        img = mix(IVORY_L, PEARL, np.clip(yy, 0, 1) * 0.6)
        img = np.where((yy > 0.55)[..., None], mix(ROSE_D, ROSE, 0.4 + 0.5 * n1), img)
    elif mat == "blade_m":
        img = mix(ROSE, ROSE_L, np.clip(0.5 - xx, 0, 1) * 0.8 + 0.2 * n1)
    elif mat in ("back", "head_top"):
        t = 0.5 * n1 + 0.5 * n2
        img = mix(PEARL_D, PEARL, t)
        img = mix(img, IVORY, np.clip(n2 - 0.55, 0, 1) * 1.2)
        plate_grid(img, rng, 6, 0.10, 0.07)
        scars(img, rng, max(1, w * h // 700))
    elif mat in ("flank", "head_side"):
        t = 0.55 * n2 + 0.45 * n1
        img = mix(IVORY, IVORY_L, t)
        img = mix(img, PEARL, np.clip(0.55 - yy, 0, 1) * 0.9)               # grey shoulder towards the back, ivory below
        img = mix(img, PEARL_D, np.clip(n1 - 0.72, 0, 1) * 1.6)             # grey blotches
        plate_grid(img, rng, 6, 0.08, 0.06)
        img[::5, :] *= 0.96                                                   # faint growth lines
        scars(img, rng, max(1, w * h // 500))
    elif mat == "jaw_side":
        img = mix(IVORY_D, IVORY, 0.6 * n2 + 0.4 * n1)
        img = mix(img, SLATE, np.clip(0.18 - yy, 0, 1) * 3.0)                # dark lip line at the top edge
        plate_grid(img, rng, 6, 0.08, 0.05)
        scars(img, rng, max(1, w * h // 400))
    elif mat == "belly":
        img = mix(CREAM, IVORY_L, n2)
        img[3::4, :] = img[3::4, :] * 0.90 + np.array([226, 190, 184], np.float32) * 0.10   # soft pleat lines
        img = mix(img, IVORY_D, np.clip(n1 - 0.65, 0, 1))
    elif mat == "belly_ridge":
        img = mix(IVORY_D, IVORY, n1)
        img[::3, :] *= 0.88
    elif mat == "plate":
        img = mix(PEARL_D, PEARL, 0.4 * n1 + 0.2)
        img[:, ::4] *= 0.90                                                   # carved ribs
        img *= (0.92 + 0.16 * (1 - np.abs(xx - 0.5) * 2))[..., None]          # lighter centre
        scars(img, rng, max(0, w * h // 500), (3, 8))
    elif mat == "lip":
        img = mix(DARK, SLATE, n1)
        img[:1, :] = img[:1, :] * 0.5 + 0.5 * PEARL
    elif mat in ("mouth", "mouth_floor"):
        img = mix(MOUTH_D, MOUTH, 0.6 * n1 + 0.4)
        img[2::5, :] *= 0.80                                                  # palate ridges
        img[3::5, :] *= 1.08
    elif mat == "tongue":
        img = mix(MOUTH, TONGUE, n1)
        img[:, w // 2:w // 2 + 1] *= 0.72                                     # central groove
        img = mix(img, ROSE_L, np.clip(n2 - 0.7, 0, 1) * 0.6)
    elif mat == "tooth":
        img = mix(TOOTH, TOOTH_D, np.clip(yy * 0.9 + n1 * 0.2, 0, 1))
    elif mat == "horn_base":
        img = mix(IVORY_D, BONE, n1)
        img[::4, :] *= 0.88
    elif mat == "horn":
        img = mix(BONE, IVORY_L, n1 * 0.6)
        band = ((np.arange(h)[:, None] + (np.arange(w)[None, :] // 3)) % 6)             # spiral bands
        img = np.where((band < 2)[..., None], img * 0.82 + BONE_D * 0.18, img)
        scars(img, rng, max(0, w * h // 300), (3, 7), (150, 136, 112))
    elif mat == "horn_tip":
        img = mix(IVORY_L, CREAM, n1)
        img[::5, :] *= 0.92
    elif mat == "fin_base":
        img = mix(mix(ROSE_D, ROSE, 0.5 * n1 + 0.25), IVORY_D, np.clip(0.55 - xx * 0.9, 0, 1) * 0.6)
        plate_grid(img, rng, 5, 0.10, 0.10)
    elif mat == "fin":                                                         # pectoral fin membrane: ribs along the span (columns)
        img = mix(ROSE_D, ROSE, 0.55 * n1 + 0.3)
        img[::4, :] = img[::4, :] * 0.55 + ROSE_D * 0.45                      # ribs (rows = along the span for these faces)
        img = mix(img, ROSE_L, np.clip(n2 - 0.66, 0, 1) * 0.9)                # pale veins
    elif mat == "fluke":                                                       # tail fluke: radial ribs (columns)
        img = mix(ROSE_D, ROSE, 0.55 * n1 + 0.3)
        img[:, ::4] = img[:, ::4] * 0.55 + ROSE_D * 0.45
        img = mix(img, ROSE_L, np.clip(n2 - 0.66, 0, 1) * 0.9)
    elif mat == "fin_edge":
        img = mix(IVORY_L, IVORY, n1)
        img = mix(img, ROSE_L, np.clip(yy - 0.4, 0, 1) * 1.1)
    elif mat == "socket":
        img = mix(DARK, SLATE, n1 * 0.6)
    elif mat == "nose":
        img = mix(IVORY_D, IVORY, 0.5 * n1 + 0.3)
        img = mix(img, PEARL_D, np.clip(n2 - 0.6, 0, 1) * 1.2)
        for cx in (w // 3, 2 * w // 3):                                        # two nostril slits
            img[max(0, h // 2 - 2):h // 2 + 2, max(0, cx - 1):cx + 1] = DARK
        plate_grid(img, rng, 6, 0.08, 0.05)
    elif mat == "jaw_front":
        img = mix(CREAM, IVORY, n1)
        plate_grid(img, rng, 6, 0.08, 0.05)
        scars(img, rng, 2)
    elif mat == "eye":
        img = np.ones((h, w, 3), np.float32) * np.array([34, 22, 26], np.float32)
        cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
        r = np.sqrt((np.arange(w)[None, :] - cx) ** 2 + (np.arange(h)[:, None] - cy) ** 2)
        img[r <= min(w, h) * 0.42] = np.array([236, 152, 28], np.float32)       # iris (orange)
        img[r <= min(w, h) * 0.28] = np.array([226, 92, 48], np.float32)
        slit = (np.abs(np.arange(w)[None, :] - cx) <= 0.6) & (np.abs(np.arange(h)[:, None] - cy) <= h * 0.34)
        img[slit] = np.array([14, 8, 10], np.float32)                          # vertical pupil
        if w >= 4 and h >= 4: img[1, 1] = np.array([255, 232, 200], np.float32)  # highlight
    else:
        raise KeyError(mat)

    # ---- bevel: light top/left, dark bottom/right (reads as stacked layers at 8 texels per block)
    if w >= 3 and h >= 3:
        img[0, :] *= 1.07; img[:, 0] *= 1.04; img[-1, :] *= 0.84; img[:, -1] *= 0.90
    return np.clip(img, 0, 255)


def face_materials(c):
    m = c.mat
    if isinstance(m, str): top = side = bottom = m
    else: top, side, bottom = m
    return {"top": top, "bottom": bottom, "west": side, "east": side, "back": side, "front": c.front or side}


def regions(u, v, w, h, d):
    """Vanilla box-UV regions: face -> (x, y, width, height) in texels."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "west": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "east": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def pack():
    """Shelf-pack the unfolded boxes. Returns ({cube name: (u, v)}, texture height)."""
    items = []
    for p, c in M.all_cubes():
        items.append((c.d + c.h, 2 * (c.d + c.w), c.name))
    items.sort(key=lambda t: (-t[0], -t[1], t[2]))
    pos = {}
    x = y = shelf = 0
    for hh, ww, name in items:
        if x + ww > TEX_W:
            y += shelf; x = 0; shelf = 0
        pos[name] = (x, y)
        x += ww; shelf = max(shelf, hh)
    height = y + shelf
    th = 1
    while th < height: th *= 2
    return pos, th


def build_texture():
    pos, th = pack()
    atlas = np.zeros((th, TEX_W, 4), np.uint8)
    for p, c in M.all_cubes():
        u, v = pos[c.name]
        mats = face_materials(c)
        for face, (rx, ry, rw, rh) in regions(u, v, c.w, c.h, c.d).items():
            if rw <= 0 or rh <= 0: continue
            img = paint(mats[face], rw, rh, face, c.name)
            atlas[ry:ry + rh, rx:rx + rw, :3] = img.astype(np.uint8)
            atlas[ry:ry + rh, rx:rx + rw, 3] = 255
    return atlas, pos, th


def f(x): return "%sF" % repr(float(x))


def emit_java(pos, th):
    L = []
    L.append("package com.mzcheckpoint.leviathan;\n")
    L.append("/** GENERATED by tools/art/gen_leviathan.py from tools/art/leviathan_model.py - DO NOT EDIT BY HAND. Cuboid layout of the Leviathan (flying giant whale).\n"
             " *  Model space like every vanilla model (y down, front = -z); authored at 1 unit = 1/8 block and rendered with scale {s} (see LeviathanRenderer), so 8 units = 1 block.\n"
             " *  Ground (entity feet) is at y = 24. Part pivots are RELATIVE to the parent part's pivot; parents are listed before their children. No static rest rotations.\n"
             " *  Texture: {w} x {h}, 1 texel = 1 unit, vanilla box UV. */".format(s=M.SCALE, w=TEX_W, h=th))
    L.append("public final class LeviathanLayout {")
    L.append("    private LeviathanLayout() {}")
    L.append("    public record Cube(String name, float x, float y, float z, int w, int h, int d, int u, int v) {}")
    L.append("    public record Part(String name, String parent, float px, float py, float pz, Cube[] cubes) {}")
    L.append("")
    L.append("    public static final int TEX_W = %d;" % TEX_W)
    L.append("    public static final int TEX_H = %d;" % th)
    L.append("    /** Renderer scale: world blocks = model units / 8 (entity feet at y = 24). */")
    L.append("    public static final float SCALE = %s;" % f(M.SCALE))
    L.append("")
    byname = {p.name: p for p in M.PARTS}
    L.append("    public static final Part[] PARTS = {")
    for p in M.PARTS:
        px, pup, pf = p.pivot
        if p.parent:
            q = byname[p.parent].pivot
            off = (px - q[0], -(pup - q[1]), -(pf - q[2]))
        else:
            off = (px, 24 - pup, -pf)
        cubes = []
        for c in p.cubes:
            u, v = pos[c.name]
            cubes.append("new Cube(\"%s\", %s, %s, %s, %d, %d, %d, %d, %d)" % (
                c.name, f(c.x0 - px), f(-(c.u1 - pup)), f(-(c.f1 - pf)), c.w, c.h, c.d, u, v))
        L.append("        new Part(\"%s\", \"%s\", %s, %s, %s, new Cube[] {" % (p.name, p.parent, f(off[0]), f(off[1]), f(off[2])))
        for i, cs in enumerate(cubes):
            L.append("            %s%s" % (cs, "," if i < len(cubes) - 1 else ""))
        L.append("        }),")
    L.append("    };")
    L.append("}")
    return "\n".join(L) + "\n"


def main():
    atlas, pos, th = build_texture()
    tex_dir = os.path.join(ROOT, "src", "main", "resources", "assets", "mzcheckpoint", "textures", "entity")
    os.makedirs(tex_dir, exist_ok=True)
    Image.fromarray(atlas, "RGBA").save(os.path.join(tex_dir, "leviathan.png"), optimize=True)
    jdir = os.path.join(ROOT, "src", "main", "java", "com", "mzcheckpoint", "leviathan")
    os.makedirs(jdir, exist_ok=True)
    with open(os.path.join(jdir, "LeviathanLayout.java"), "w", encoding="utf-8", newline="\n") as fh:
        fh.write(emit_java(pos, th))
    n = sum(len(p.cubes) for p in M.PARTS)
    print("texture %dx%d, %d cubes, %d parts" % (TEX_W, th, n, len(M.PARTS)))


if __name__ == "__main__":
    main()
