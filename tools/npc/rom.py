#!/usr/bin/env python3
"""Rom: gigante encorvado con chaleco, cadena y faja en 3D. Las texturas salen de recortes de tools/npc/rom_sheet.png
(hoja aportada por el usuario; no tiene formato de skin). Genera textures/entity/npc_rom_3d.png y client/npc/RomLayout.java."""
import os
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "../..")
TEX = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity/npc_rom_3d.png")
JAVA = os.path.join(ROOT, "src/main/java/com/mzcheckpoint/client/npc/RomLayout.java")
SIZE, K = 256, 4          # la textura mide SIZE * K pixeles: cuatro por cada unidad del modelo

SHEET = Image.open(os.path.join(HERE, "rom_sheet.png")).convert("RGBA")

def cut(*box):
    return SHEET.crop(box)

def keyed(*box):
    """Recorte sin el fondo gris de la hoja (se borra desde los bordes y en los huecos grises)."""
    im = cut(*box)
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, _ = px[x, y]
            if max(r, g, b) - min(r, g, b) < 8 and 128 <= g <= 152:
                px[x, y] = (0, 0, 0, 0)
    return im

def solid(im):
    """Rellena con el color medio lo que quede de fondo, para que la piel no tenga agujeros."""
    px = [p for p in im.get_flattened_data() if not (max(p[:3]) - min(p[:3]) < 8 and 128 <= p[1] <= 152)]
    mean = tuple(sum(p[i] for p in px) // max(1, len(px)) for i in range(3)) + (255,)
    out = im.copy()
    o = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, _ = o[x, y]
            if max(r, g, b) - min(r, g, b) < 8 and 128 <= g <= 152:
                o[x, y] = mean
    return out

def six(front, back=None, right=None, left=None, top=None, bottom=None):
    side = right or front
    return [top or front.crop((0, 0, front.width, max(1, front.height // 8))), bottom or front.crop((0, front.height * 7 // 8, front.width, front.height)),
            side, front, left or side, back or front]

# ---- recortes
HEAD = six(solid(cut(128, 128, 256, 256)), solid(cut(384, 128, 512, 256)), solid(cut(0, 128, 128, 256)), solid(cut(256, 128, 384, 256)),
           solid(cut(128, 0, 256, 128)), solid(cut(128, 256, 256, 384)))
CHEST = six(solid(cut(360, 352, 512, 512)), solid(cut(592, 352, 744, 512)), solid(cut(280, 352, 360, 512)), solid(cut(512, 352, 592, 512)),
            solid(cut(360, 272, 512, 352)), solid(cut(360, 512, 512, 592)))
WAIST = six(solid(cut(512, 832, 768, 900)), solid(cut(512, 600, 768, 668)))
THIGH_R = six(solid(cut(512, 866, 640, 962)), solid(cut(512, 640, 640, 730)))
THIGH_L = six(solid(cut(640, 866, 768, 962)), solid(cut(640, 640, 768, 730)))
FOOT = six(solid(cut(570, 968, 710, 1006)))
UPPER_R = six(solid(cut(154, 674, 240, 812)), right=solid(cut(26, 674, 122, 812)))
UPPER_L = six(solid(cut(266, 674, 360, 812)), left=solid(cut(386, 674, 482, 812)))
FORE_R = six(solid(cut(154, 812, 240, 998)), right=solid(cut(26, 812, 122, 998)), bottom=solid(cut(150, 960, 244, 998)))
FORE_L = six(solid(cut(266, 812, 360, 998)), left=solid(cut(390, 812, 482, 998)), bottom=solid(cut(264, 960, 362, 998)))
VEST_R = six(keyed(590, 82, 664, 244))
VEST_L = six(keyed(718, 82, 792, 244))
VEST_BACK = six(keyed(852, 106, 1012, 228))
VEST_TOP = six(solid(cut(530, 112, 590, 190)))
CHAIN = six(keyed(794, 534, 978, 626))
SASH = six(solid(cut(794, 647, 920, 674)))
KNOT = six(keyed(924, 646, 986, 748))

def white(*box):
    """Solo lo blanco del recorte (cejas, patillas, puas)."""
    im = cut(*box)
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, _ = px[x, y]
            if min(r, g, b) < 165:
                px[x, y] = (0, 0, 0, 0)
    return im

BROW_R = six(white(112, 156, 182, 192))
BROW_L = six(white(202, 156, 266, 192))
BURN_R = six(white(112, 205, 146, 262))
BURN_L = six(white(236, 205, 272, 262))
BEADS = six(keyed(280, 216, 296, 284))
SPIKE = six(Image.new("RGBA", (8, 8), (232, 228, 214, 255)))

def c(x, y, z, w, h, d, tex, g=0):
    return (x, y, z, w, h, d, g, tex)

def spikes(side):
    return [c(side * 5 - (0 if side > 0 else 1), y, -1, 1, 2, 3, SPIKE) for y in (2, 5, 8)]

# (nombre, padre, pivote, giro, cubos). Frente = -Z, derecha del personaje = -X.
PARTS = [
    ("body", "", (0, 12, 0), (0, 0, 0), []),
    ("waist", "body", (0, 0, 0), (0, 0, 0), [c(-6, -4, -4, 12, 4, 8, WAIST), c(-7, -4, -4, 14, 2, 8, SASH, .4)]),
    ("knot", "body", (0, 0, 0), (0, 0, 0), [c(1, -3, -6, 5, 9, 1, KNOT)]),
    ("torso", "body", (0, -4, 0), (.22, 0, 0), [c(-9, -11, -5, 18, 11, 10, CHEST)]),
    ("vest", "torso", (0, 0, 0), (0, 0, 0), [c(-10, -12, -6, 6, 11, 1, VEST_R), c(4, -12, -6, 6, 11, 1, VEST_L), c(-10, -13, 5, 20, 13, 1, VEST_BACK),
                                             c(-10, -12, -5, 7, 1, 10, VEST_TOP, .2), c(3, -12, -5, 7, 1, 10, VEST_TOP, .2)]),
    ("chain", "body", (0, -4, -8), (.22, 0, -.55), [c(-9, -2, 0, 18, 4, 1, CHAIN)]),
    ("head", "body", (0, -13, -5), (0, 0, 0), [c(-4, -8, -6, 8, 8, 8, HEAD), c(-5, -7, -7, 5, 2, 1, BROW_R), c(0, -7, -7, 5, 2, 1, BROW_L),
                                               c(-5, -3, -7, 2, 4, 1, BURN_R), c(3, -3, -7, 2, 4, 1, BURN_L), c(4, -3, -5, 1, 5, 1, BEADS)]),
    ("right_arm", "body", (-11, -12, -2), (0, 0, .12), [c(-7, -3, -5, 9, 11, 9, UPPER_R)]),
    ("right_fore", "right_arm", (-2.5, 8, 0), (-.18, 0, -.08), [c(-5, -1, -5, 10, 15, 10, FORE_R)] + spikes(-1)),
    ("left_arm", "body", (11, -12, -2), (0, 0, -.12), [c(-2, -3, -5, 9, 11, 9, UPPER_L)]),
    ("left_fore", "left_arm", (2.5, 8, 0), (-.18, 0, .08), [c(-5, -1, -5, 10, 15, 10, FORE_L)] + spikes(1)),
    ("right_leg", "body", (-4.5, 0, 0), (0, 0, 0), [c(-3.5, 0, -3.5, 7, 9, 7, THIGH_R), c(-4, 9, -6, 8, 3, 10, FOOT)]),
    ("left_leg", "body", (4.5, 0, 0), (0, 0, 0), [c(-3.5, 0, -3.5, 7, 9, 7, THIGH_L), c(-4, 9, -6, 8, 3, 10, FOOT)]),
]

def faces(u, v, w, h, d):
    return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)]

def build():
    atlas = Image.new("RGBA", (SIZE * K, SIZE * K))
    x = y = row = 0
    out = []
    for name, parent, pivot, rot, cubes in PARTS:
        done = []
        for cx, cy, cz, w, h, d, g, tex in cubes:
            W, H = 2 * (w + d), d + h
            if x + W > SIZE: x, y, row = 0, y + row, 0
            assert y + H <= SIZE, "no entra en el atlas"
            for src, (tx, ty, tw, th) in zip(tex, faces(x, y, w, h, d)):
                atlas.paste(src.resize((tw * K, th * K), Image.NEAREST), (tx * K, ty * K))
            done.append(dict(u=x, v=y, x=cx, y=cy, z=cz, w=w, h=h, d=d, g=g))
            x += W; row = max(row, H)
        out.append((name, parent, pivot, rot, done))
    return out, atlas

def java(parts):
    f = lambda v: f"{v:.4f}F"
    L = ["package com.mzcheckpoint.client.npc;", "", "/** GENERADO por tools/npc/rom.py (no editar a mano). */",
         "final class RomLayout {", "    private RomLayout() {}", f"    static final int TEX = {SIZE};", "    static final NpcLayouts.Part[] PARTS = {"]
    for name, parent, pivot, rot, cubes in parts:
        cs = ", ".join(f"new NpcLayouts.Cube({q['u']}, {q['v']}, " + ", ".join(f(q[n]) for n in ("x", "y", "z", "w", "h", "d", "g")) + ", false)" for q in cubes)
        L.append(f'        new NpcLayouts.Part("{name}", "{parent}", ' + ", ".join(map(f, tuple(pivot) + tuple(rot))) + f", new NpcLayouts.Cube[] {{{cs}}}),")
    return "\n".join(L + ["    };", "}", ""])

if __name__ == "__main__":
    parts, atlas = build()
    atlas.save(TEX)
    open(JAVA, "w").write(java(parts))
    print("rom", len(parts), "partes")
