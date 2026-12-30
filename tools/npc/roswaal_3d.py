#!/usr/bin/env python3
"""Roswaal en 3D: la skin de textures/entity/npc_roswaal.png (64x64, brazos finos) mas piezas con volumen.
Genera textures/entity/npc_roswaal_3d.png (128x128) y client/npc/RoswaalLayout.java. No modifica la skin original.
Coordenadas de modelo Java: Y hacia abajo, frente en -Z, derecha del personaje en -X."""
import os, random
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
TEX = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity")
JAVA = os.path.join(ROOT, "src/main/java/com/mzcheckpoint/client/npc/RoswaalLayout.java")
rng = random.Random(11)

# colores tomados de la skin
PELO, PELO2, PELO3 = (52, 86, 128), (38, 66, 104), (72, 112, 154)
ABRIGO, ABRIGO2, SOMBRA = (96, 52, 122), (62, 40, 74), (48, 30, 56)
FORRO, ORO, CREMA, ROJO = (160, 88, 208), (240, 214, 140), (244, 232, 190), (158, 56, 62)

# ---------------------------------------------------------------- piezas: (nombre, padre, pivote, giro, [(x,y,z,w,h,d,g,material)])
def P(name, parent, pivot, cubes, rot=(0, 0, 0)): return (name, parent, pivot, rot, cubes)

PARTS = [
    P("body", "", (0, 12, 0), []),
    P("head", "body", (0, -12, 0), [
        (-4.5, -9.5, -4.5, 9, 2, 9, 0, "hair"), (-3.5, -10.5, -3.5, 7, 1, 7, 0, "hair"),        # cupula
        (-5, -8.5, -3.5, 1, 9, 8, 0, "hair"), (4, -8.5, -3.5, 1, 9, 8, 0, "hair"),              # costados
        (-5, -8.5, 4, 10, 9, 1, 0, "hair"),                                                     # nuca
        (-5, -8, -5, 1, 11, 1, 0, "hair"), (4, -8, -5, 1, 13, 1, 0, "hair"),                    # mechones largos a los lados de la cara
        (-4, -8.8, -5, 2, 3, 1, 0, "hair"), (-2, -8.8, -5, 2, 2, 1, 0, "hair"), (0, -8.8, -5, 2, 1, 1, 0, "hair"), (2, -8.8, -5, 2, 2, 1, 0, "hair"),
    ]),
    P("torso", "body", (0, -12, 0), [
        (-4, -1, 2.6, 8, 10, 1, 0, "hair"), (-4.5, 8, 2.8, 2, 6, 1, 0, "hair"), (-1, 9, 2.8, 2, 8, 1, 0, "hair"), (2.5, 8, 2.8, 2, 5, 1, 0, "hair"),   # melena larga
        (-2, 0.5, -3.1, 4, 3, 1, 0, "lace"), (-1, 3.5, -3, 2, 3, 1, 0, "lace"),                  # chorrera
        (-0.5, 0.8, -3.6, 1, 1, 1, 0, "gem"),
        (-4.5, 9, -2.5, 9, 2, 5, 0.1, "belt"),
    ]),
    P("collar_right", "torso", (-3.5, 0.5, 0), [(-1, -5, -2, 1, 6, 5, 0, "collar")], (0, 0, -0.42)),       # cuello alto abierto
    P("collar_left", "torso", (3.5, 0.5, 0), [(0, -5, -2, 1, 6, 5, 0, "collar")], (0, 0, 0.42)),
    P("collar_back", "torso", (0, 0.5, 2.5), [(-4, -6, 0, 8, 6, 1, 0, "collar")], (-0.32, 0, 0)),
    P("tail_back", "torso", (0, 10, 2.3), [(-4.5, 0, 0, 9, 11, 1, 0, "coat")], (0.2, 0, 0)),                # faldones
    P("tail_right", "torso", (-4.3, 10, 0), [(-1, 0, -1.5, 1, 10, 4, 0, "coat")], (0, 0, 0.07)),
    P("tail_left", "torso", (4.3, 10, 0), [(0, 0, -1.5, 1, 10, 4, 0, "coat")], (0, 0, -0.07)),
    P("right_arm", "body", (-5, -10, 0), [
        (-2.5, -2.8, -2.5, 4, 2, 5, 0.1, "shoulder"), (-2.5, 4, -2.5, 4, 3, 5, 0.1, "coat"),
        (-2.8, 6.5, -2.5, 4, 3, 5, 0.25, "cuff"),                                                  # punos acampanados
    ]),
    P("left_arm", "body", (5, -10, 0), [
        (-1.5, -2.8, -2.5, 4, 2, 5, 0.1, "shoulder"), (-1.5, 4, -2.5, 4, 3, 5, 0.1, "coat"),
        (-1.2, 6.5, -2.5, 4, 3, 5, 0.25, "cuff"),
    ]),
    P("right_leg", "body", (-1.9, 0, 0), [(-2.5, 6.5, -2.5, 5, 2, 5, 0.05, "boot"), (-2, 10.5, -3, 4, 1, 1, 0, "gold")]),
    P("left_leg", "body", (1.9, 0, 0), [(-2.5, 6.5, -2.5, 5, 2, 5, 0.05, "boot"), (-2, 10.5, -3, 4, 1, 1, 0, "gold")]),
]

# la skin de siempre (la misma distribucion que SkinLayout)
SKIN = {
    "head": [(0, 0, -4, -8, -4, 8, 8, 8, 0), (32, 0, -4, -8, -4, 8, 8, 8, .5)],
    "torso": [(16, 16, -4, 0, -2, 8, 12, 4, 0), (16, 32, -4, 0, -2, 8, 12, 4, .25)],
    "right_arm": [(40, 16, -2, -2, -2, 3, 12, 4, 0), (40, 32, -2, -2, -2, 3, 12, 4, .25)],
    "left_arm": [(32, 48, -1, -2, -2, 3, 12, 4, 0), (48, 48, -1, -2, -2, 3, 12, 4, .25)],
    "right_leg": [(0, 16, -2, 0, -2, 4, 12, 4, 0), (0, 32, -2, 0, -2, 4, 12, 4, .25)],
    "left_leg": [(16, 48, -2, 0, -2, 4, 12, 4, 0), (0, 48, -2, 0, -2, 4, 12, 4, .25)],
}

# ---------------------------------------------------------------- pintura
def paint(mat, face, i, j, w, h):
    """Color del texel (i, j) de una cara de w x h."""
    n = rng.randint(-4, 4)
    if mat == "hair":
        c = (PELO, PELO2, PELO, PELO3)[(i * 3 + (1 if face in ("east", "west") else 0)) % 4]
        if face != "up" and h > 3 and j == h - 1: c = PELO2
    elif mat == "coat":
        c = SOMBRA if (i % 4 == 0) else ABRIGO2
        if face not in ("up", "down") and j >= h - 1: c = ORO
        elif face not in ("up", "down") and j == h - 2 and h > 4: c = ROJO
    elif mat == "collar":
        c = FORRO if face in ("north", "east", "west") else ABRIGO2
        if j == 0 or face == "up": c = ORO
    elif mat == "lace":
        c = CREMA if (i + j) % 3 else (222, 206, 164)
        if i in (0, w - 1) and j % 2: c = ROJO
    elif mat == "gem": c = (90, 200, 220) if face == "north" else ORO
    elif mat == "gold": c = ORO
    elif mat == "belt": c = ORO if (face == "north" and i in (w // 2 - 1, w // 2)) else ROJO if j == 0 else SOMBRA
    elif mat == "shoulder": c = ORO if (j == h - 1 and face not in ("up", "down")) else ABRIGO
    elif mat == "cuff":
        c = ABRIGO
        if face not in ("up", "down") and j == h - 1: c = ORO
        elif face not in ("up", "down") and j == 0: c = ROJO
        if face == "down": c = SOMBRA
    elif mat == "boot": c = ORO if (j == 0 and face not in ("up", "down")) else SOMBRA
    return tuple(max(0, min(255, k + n)) for k in c) + (255,)

def build():
    atlas = Image.new("RGBA", (128, 128))
    atlas.paste(Image.open(os.path.join(TEX, "npc_roswaal.png")).convert("RGBA"), (0, 0))
    spots = [(64, 0, 128, 64), (0, 64, 128, 128)]                  # zonas libres
    si, x, y, row = 0, spots[0][0], spots[0][1], 0
    parts = []
    for name, parent, pivot, rot, cubes in PARTS:
        out = [dict(u=u, v=v, x=a, y=b, z=c, w=w, h=h, d=d, g=g) for u, v, a, b, c, w, h, d, g in SKIN.get(name, [])]
        for a, b, c, w, h, d, g, mat in cubes:
            W, H = 2 * (w + d), d + h
            if x + W > spots[si][2]: x, y, row = spots[si][0], y + row, 0
            if y + H > spots[si][3]: si += 1; x, y, row = spots[si][0], spots[si][1], 0
            u, v = x, y; x += W; row = max(row, H)
            faces = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h),
                     "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
            for f, (fx, fy, fw, fh) in faces.items():
                for i in range(fw):
                    for j in range(fh): atlas.putpixel((fx + i, fy + j), paint(mat, f, i, j, fw, fh))
            out.append(dict(u=u, v=v, x=a, y=b, z=c, w=w, h=h, d=d, g=g))
        parts.append((name, parent, pivot, rot, out))
    return parts, atlas

def java(parts):
    f = lambda v: f"{v:.4f}F"
    lines = ["package com.mzcheckpoint.client.npc;", "",
             "/** GENERADO por tools/npc/roswaal_3d.py (no editar a mano): la skin de Roswaal mas sus piezas en 3D (textura de 128x128). */",
             "final class RoswaalLayout {", "    private RoswaalLayout() {}", "    static final int TEX = 128;", "",
             "    static final NpcLayouts.Part[] PARTS = {"]
    for name, parent, pivot, rot, cubes in parts:
        cs = ", ".join(f"new NpcLayouts.Cube({c['u']}, {c['v']}, " + ", ".join(f(c[k]) for k in ("x", "y", "z", "w", "h", "d", "g")) + ", false)" for c in cubes)
        lines.append(f'        new NpcLayouts.Part("{name}", "{parent}", ' + ", ".join(map(f, tuple(pivot) + tuple(rot))) + f", new NpcLayouts.Cube[] {{{cs}}}),")
    lines += ["    };", "}", ""]
    return "\n".join(lines)

if __name__ == "__main__":
    parts, atlas = build()
    atlas.save(os.path.join(TEX, "npc_roswaal_3d.png"))
    open(JAVA, "w").write(java(parts))
    print(len(parts), "partes,", sum(len(p[4]) for p in parts), "cubos")
