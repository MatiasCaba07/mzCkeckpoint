#!/usr/bin/env python3
"""Rom: cuerpo de gigante (ancho y alto) que se viste con una skin comun de 64x64.
Con tools/npc/skin_rom.png reparte la skin sobre las medidas grandes; sin ese archivo usa colores lisos de guia.
Genera textures/entity/npc_rom_3d.png y client/npc/RomLayout.java. Volver a correr al cambiar la skin."""
import os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "../..")
TEX = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity/npc_rom_3d.png")
JAVA = os.path.join(ROOT, "src/main/java/com/mzcheckpoint/client/npc/RomLayout.java")
SIZE = 128

# (nombre, padre, pivote, cubos); cada cubo: (x, y, z, w, h, d, inflado, (u, v, w, h, d) de la skin comun)
PARTS = [
    ("body", "", (0, 12, 0), []),
    ("head", "body", (0, -13, 0), [(-4, -8, -4, 8, 8, 8, 0, (0, 0, 8, 8, 8)), (-4, -8, -4, 8, 8, 8, .5, (32, 0, 8, 8, 8))]),
    ("torso", "body", (0, -13, 0), [(-7, 0, -4, 14, 13, 8, 0, (16, 16, 8, 12, 4)), (-7, 0, -4, 14, 13, 8, .25, (16, 32, 8, 12, 4))]),
    ("right_arm", "body", (-8, -11, 0), [(-5, -2, -3, 6, 17, 6, 0, (40, 16, 4, 12, 4)), (-5, -2, -3, 6, 17, 6, .25, (40, 32, 4, 12, 4))]),
    ("left_arm", "body", (8, -11, 0), [(-1, -2, -3, 6, 17, 6, 0, (32, 48, 4, 12, 4)), (-1, -2, -3, 6, 17, 6, .25, (48, 48, 4, 12, 4))]),
    ("right_leg", "body", (-3.6, 0, 0), [(-3, 0, -3, 6, 12, 6, 0, (0, 16, 4, 12, 4)), (-3, 0, -3, 6, 12, 6, .25, (0, 32, 4, 12, 4))]),
    ("left_leg", "body", (3.6, 0, 0), [(-3, 0, -3, 6, 12, 6, 0, (16, 48, 4, 12, 4)), (-3, 0, -3, 6, 12, 6, .25, (0, 48, 4, 12, 4))]),
]

def faces(u, v, w, h, d):
    return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)]

def guide():
    """Skin de guia: un color liso por parte, sin capa exterior."""
    im = Image.new("RGBA", (64, 64))
    colors = {"head": (170, 140, 120), "torso": (105, 100, 105), "right_arm": (160, 128, 108), "left_arm": (160, 128, 108), "right_leg": (70, 68, 74), "left_leg": (70, 68, 74)}
    for name, _, _, cubes in PARTS:
        if not cubes: continue
        for i, (x, y, w, h) in enumerate(faces(*cubes[0][7])):
            c = tuple(max(0, k - (0, 25, 15, 0, 15, 25)[i]) for k in colors[name])
            im.paste(c + (255,), (x, y, x + w, y + h))
    return im

def build():
    path = os.path.join(HERE, "skin_rom.png")
    skin = Image.open(path).convert("RGBA") if os.path.exists(path) else guide()
    assert skin.size == (64, 64), "la skin debe medir 64x64"
    atlas = Image.new("RGBA", (SIZE, SIZE))
    x = y = row = 0
    out = []
    for name, parent, pivot, cubes in PARTS:
        done = []
        for cx, cy, cz, w, h, d, g, src in cubes:
            W, H = 2 * (w + d), d + h
            if x + W > SIZE: x, y, row = 0, y + row, 0
            assert y + H <= SIZE, "no entra en el atlas"
            for (sx, sy, sw, sh), (tx, ty, tw, th) in zip(faces(*src), faces(x, y, w, h, d)):
                atlas.paste(skin.crop((sx, sy, sx + sw, sy + sh)).resize((tw, th), Image.NEAREST), (tx, ty))
            done.append(dict(u=x, v=y, x=cx, y=cy, z=cz, w=w, h=h, d=d, g=g))
            x += W; row = max(row, H)
        out.append((name, parent, pivot, (0, 0, 0), done))
    return out, atlas

def java(parts):
    f = lambda v: f"{v:.4f}F"
    L = ["package com.mzcheckpoint.client.npc;", "", "/** GENERADO por tools/npc/rom.py (no editar a mano). */",
         "final class RomLayout {", "    private RomLayout() {}", f"    static final int TEX = {SIZE};", "    static final NpcLayouts.Part[] PARTS = {"]
    for name, parent, pivot, rot, cubes in parts:
        cs = ", ".join(f"new NpcLayouts.Cube({c['u']}, {c['v']}, " + ", ".join(f(c[n]) for n in ("x", "y", "z", "w", "h", "d", "g")) + ", false)" for c in cubes)
        L.append(f'        new NpcLayouts.Part("{name}", "{parent}", ' + ", ".join(map(f, tuple(pivot) + rot)) + f", new NpcLayouts.Cube[] {{{cs}}}),")
    return "\n".join(L + ["    };", "}", ""])

if __name__ == "__main__":
    parts, atlas = build()
    atlas.save(TEX)
    open(JAVA, "w").write(java(parts))
    print("rom", len(parts), "partes")
