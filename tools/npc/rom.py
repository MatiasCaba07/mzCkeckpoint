#!/usr/bin/env python3
"""Rom: gigante encorvado con chaleco, cadena y faja en 3D. Las texturas salen de recortes de tools/npc/rom_sheet.png
(hoja aportada por el usuario; no tiene formato de skin). Genera textures/entity/npc_rom_3d.png y client/npc/RomLayout.java."""
import os
import random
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
FOOT = six(solid(cut(570, 968, 710, 1006)), top=solid(cut(170, 690, 220, 730)))
# hombros: solo la zona de musculo (sin el verde de mas abajo); puntas y costados del mismo recorte
def muscle(front, outer, side):
    cap = solid(cut(front, 682, front + 86, 722))
    f, o = solid(cut(front, 676, front + 86, 768)), solid(cut(outer, 676, outer + 96, 768))
    return six(f, right=o if side < 0 else f, left=o if side > 0 else f, top=cap, bottom=cap)

SHOULDER_R, SHOULDER_L = muscle(154, 26, -1), muscle(266, 386, 1)
UPPER_R = six(solid(cut(154, 738, 240, 806)), right=solid(cut(26, 738, 122, 806)))
UPPER_L = six(solid(cut(266, 738, 360, 806)), left=solid(cut(386, 738, 482, 806)))
# antebrazo sin la mano dibujada: la mano va aparte, en 3D
FORE_R = six(solid(cut(154, 814, 240, 938)), right=solid(cut(28, 814, 122, 938)))
FORE_L = six(solid(cut(266, 814, 360, 938)), left=solid(cut(388, 814, 482, 938)))
PALM_R = six(solid(cut(154, 940, 240, 975)), right=solid(cut(28, 936, 100, 978)))
PALM_L = six(solid(cut(266, 940, 360, 975)), left=solid(cut(410, 936, 482, 978)))
FINGERS = six(solid(cut(156, 964, 240, 996)))
THUMB = six(solid(cut(100, 932, 136, 972)))

def noisy(box, w, h, seed, teeth=0, stripe=None):
    """Tela con los colores de la hoja; teeth = borde inferior roto; stripe = 'left'/'right' para la vuelta azul."""
    rnd, src = random.Random(seed), solid(cut(*box))
    im = Image.new("RGBA", (w, h))
    px = im.load()
    for x in range(w):
        drop = rnd.randrange(teeth + 1) if teeth else 0
        for y in range(h):
            if y >= h - drop: continue
            px[x, y] = src.getpixel((rnd.randrange(src.width), rnd.randrange(src.height)))
    if stripe:
        for y in range(h):
            for k in range(w // 4):
                x = w - 1 - k if stripe == "right" else k
                if px[x, y][3]: px[x, y] = ((52, 104, 156, 255), (44, 90, 138, 255))[rnd.randrange(2)]
    return im

DARK = (884, 140, 940, 190)
VEST_R = six(noisy(DARK, 14, 24, 1, 3, "right"), noisy(DARK, 14, 24, 2, 3), right=noisy(DARK, 4, 24, 3, 3))
VEST_L = six(noisy(DARK, 14, 24, 4, 3, "left"), noisy(DARK, 14, 24, 5, 3), right=noisy(DARK, 4, 24, 6, 3))
VEST_BACK = six(noisy(DARK, 42, 26, 7, 5), right=noisy(DARK, 4, 26, 8, 5))
VEST_SIDE = six(noisy(DARK, 20, 20, 9, 5))
VEST_TOP = six(noisy(DARK, 14, 6, 10, 2), top=noisy(DARK, 14, 20, 11), right=noisy(DARK, 20, 6, 12, 2))

def link(w, h):
    """Eslabon de metal: aro con hueco (o de canto si es fino)."""
    im = Image.new("RGBA", (w * 4, h * 4))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w * 4 - 1, h * 4 - 1), fill=(70, 72, 78, 255))
    d.rectangle((1, 1, w * 4 - 2, h * 4 - 2), fill=(150, 154, 162, 255))
    if w > 1 and h > 1: d.rectangle((3, 3, w * 4 - 4, h * 4 - 4), fill=(0, 0, 0, 0))
    return im

def chevrons(flip):
    """Tres puas en V sobre fondo transparente."""
    im = Image.new("RGBA", (32, 44))
    d = ImageDraw.Draw(im)
    for y in (4, 17, 30):
        d.line((5, y, 16, y + 8), fill=(236, 230, 214, 255), width=5)
        d.line((16, y + 8, 27, y), fill=(206, 196, 176, 255), width=5)
    return im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im

CHEVRON_R, CHEVRON_L = six(chevrons(False)), six(chevrons(True))
RING = six(link(3, 2), top=link(3, 1), right=link(1, 2))
EDGE = six(link(3, 1), top=link(3, 1), right=link(1, 1))
HEM = six(noisy(DARK, 16, 8, 13, 4))
SKIN = six(solid(cut(170, 690, 220, 730)))
SASH = six(solid(cut(794, 647, 920, 674)))
KNOT = six(keyed(924, 646, 986, 748))

BROW_R = six(white(112, 156, 182, 192))
BROW_L = six(white(202, 156, 266, 192))
BURN_R = six(white(112, 205, 146, 262))
BURN_L = six(white(236, 205, 272, 262))
BEADS = six(keyed(280, 216, 296, 284))
SPIKE = six(Image.new("RGBA", (8, 8), (232, 228, 214, 255)))

def c(x, y, z, w, h, d, tex, g=0):
    return (x, y, z, w, h, d, g, tex)

def links(x0, x1, y, z):
    """Fila de eslabones alternados, de x0 a x1."""
    return [c(x, y - (1 if i % 2 == 0 else .5), z, 3, 2 if i % 2 == 0 else 1, 1, RING if i % 2 == 0 else EDGE) for i, x in enumerate(range(x0, x1, 2))]

def arm(side, shoulder, upper, fore, palm, chevron):
    """side -1 = derecha del personaje, 1 = izquierda. Hombro, biceps, antebrazo y puno (palma, dedos y pulgar)."""
    name = "right" if side < 0 else "left"
    out = 5 if side > 0 else -6
    inner = -5 if side > 0 else 1
    return [
        (name + "_arm", "body", (11 * side, -12, -2), (0, 0, -.14 * side), [c(-5 + side, -4, -5.5, 10, 8, 11, shoulder), c(-4 + side, 4, -4, 8, 6, 8, upper)]),
        (name + "_fore", name + "_arm", (1.5 * side, 9, 0), (-.2, 0, .1 * side), [
            c(-5, -1, -5, 10, 13, 10, fore), c(-4.5, 12, -5.5, 9, 4, 9, palm), c(-4.5, 15, -6, 9, 3, 4, FINGERS),
            c(inner, 12, -7, 4, 5, 3, THUMB), c(out, 0, -4, 1, 11, 8, chevron)]),
    ]

# (nombre, padre, pivote, giro, cubos). Frente = -Z, derecha del personaje = -X.
PARTS = [
    ("body", "", (0, 12, 0), (0, 0, 0), []),
    ("waist", "body", (0, 0, 0), (0, 0, 0), [c(-6, -4, -4, 12, 4, 8, WAIST), c(-7, -4, -4, 14, 2, 8, SASH, .4)]),
    ("knot", "body", (0, 0, 0), (0, 0, 0), [c(1.5, -4.5, -6, 4, 3, 2, SASH)]),
    ("tails", "body", (3, -2, -6), (-.08, 0, -.06), [c(-2.5, 0, 0, 5, 8, 1, KNOT)]),
    ("torso", "body", (0, -4, 0), (.22, 0, 0), [c(-9, -11, -5, 18, 11, 10, CHEST)]),
    ("vest", "torso", (0, 0, 0), (0, 0, 0), [
        c(-9.5, -11, -6.5, 5, 11, 2, VEST_R), c(4.5, -11, -6.5, 5, 11, 2, VEST_L), c(-10.5, -13, 4.5, 21, 13, 2, VEST_BACK),
        c(-10.5, -11, -4.5, 1, 10, 9, VEST_SIDE), c(9.5, -11, -4.5, 1, 10, 9, VEST_SIDE),
        c(-9.5, -12.5, -6, 5, 2, 12, VEST_TOP, .1), c(4.5, -12.5, -6, 5, 2, 12, VEST_TOP, .1)]),
    ("chain", "body", (0, -7.5, -8.6), (.16, 0, -.62), links(-10, 9, 0, 0)),
    ("chain_waist", "body", (0, -2.5, -5.2), (0, 0, 0), links(-8, -1, 0, -.5)),
    ("head", "body", (0, -13, -5), (0, 0, 0), [
        c(-4, -8, -6, 8, 8, 8, HEAD), c(-5, -6.5, -6.8, 5, 2, 1, BROW_R), c(0, -6.5, -6.8, 5, 2, 1, BROW_L),
        c(-1, -4.5, -7, 2, 2, 1, SKIN), c(-4.5, -3.5, -6.8, 2, 5, 1, BURN_R), c(2.5, -3.5, -6.8, 2, 5, 1, BURN_L),
        c(-5, -5, -3, 1, 3, 2, SKIN), c(4, -5, -3, 1, 3, 2, SKIN), c(4.2, -2, -4, 1, 5, 1, BEADS)]),
    *arm(-1, SHOULDER_R, UPPER_R, FORE_R, PALM_R, CHEVRON_R),
    *arm(1, SHOULDER_L, UPPER_L, FORE_L, PALM_L, CHEVRON_L),
] + [
    (name, "body", (4.8 * side, 0, 0), (0, 0, 0), [
        c(-3.5, 0, -3.5, 7, 9, 7, tex), c(-4, 5, -4, 8, 4, 8, HEM), c(-4, 9, -5.5, 8, 3, 9, FOOT),
        c(-3.8, 10.5, -6.5, 2, 1, 1, SKIN), c(-1, 10.5, -6.5, 2, 1, 1, SKIN), c(1.8, 10.5, -6.5, 2, 1, 1, SKIN)])
    for name, side, tex in (("right_leg", -1, THIGH_R), ("left_leg", 1, THIGH_L))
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
