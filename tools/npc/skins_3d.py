#!/usr/bin/env python3
"""Ram, Rem, Felt y Elsa: sus skins (tools/npc/skin_*.png, 64x64, aportadas por el usuario) mas piezas en 3D.
Genera textures/entity/npc_{ram,rem,felt,elsa}_3d.png (128x128) y client/npc/SkinnedLayouts.java.
Ram y Rem usan brazos de 4 px; Felt y Elsa, de 3 px. Coordenadas Java: Y hacia abajo, frente en -Z, derecha del personaje en -X."""
import os, random
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "../..")
TEX = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity")
JAVA = os.path.join(ROOT, "src/main/java/com/mzcheckpoint/client/npc/SkinnedLayouts.java")
BLANCO, NEGRO = (240, 241, 246), (46, 47, 50)

# pelo = (medio, oscuro, claro)
PAL = {
    "ram":  dict(hair=((219, 118, 146), (196, 94, 122), (232, 138, 164)), cloth=NEGRO, trim=BLANCO, gem=(66, 72, 77), shoe=(30, 31, 32)),
    "rem":  dict(hair=((66, 140, 216), (48, 118, 196), (100, 165, 230)), cloth=NEGRO, trim=BLANCO, gem=(66, 72, 77), shoe=(30, 31, 32)),
    "felt": dict(hair=((236, 224, 136), (214, 198, 112), (248, 238, 164)), cloth=(142, 97, 90), trim=(137, 56, 56), gem=(40, 40, 40), shoe=(109, 76, 70)),
    "elsa": dict(hair=((54, 54, 54), (43, 43, 43), (74, 72, 72)), cloth=(53, 47, 56), trim=(130, 89, 158), gem=(232, 190, 90), shoe=(43, 36, 46)),
}

def C(x, y, z, w, h, d, mat, g=0): return (x, y, z, w, h, d, g, mat)
def part(name, parent, cubes, pivot=(0, 0, 0), rot=(0, 0, 0)): return (name, parent, pivot, rot, cubes)

def dome(): return [C(-4.5, -9.5, -4.5, 9, 1, 9, "hair"), C(-3.5, -10.5, -3.5, 7, 1, 7, "hair")]
def fringe(lengths): return [C(-4.5 + i * 1.8, -9, -5.5, 2, h, 1, "hair") for i, h in enumerate(lengths)]

def maid(side):
    """Ram y Rem: melena corta, cofia, lazo negro del pelo, mangas abombadas, falda con delantal, lazo en la espalda y zapatos."""
    s = side                                   # de que lado lleva el adorno: -1 derecha del personaje, 1 izquierda
    clip = 4.6 if s > 0 else -5.6
    head = dome() + fringe((3, 2, 2, 2, 2) if s > 0 else (2, 2, 2, 2, 3)) + [
        C(-5.5, -8, -3.5, 1, 9, 7, "hair"), C(4.5, -8, -3.5, 1, 9, 7, "hair"), C(-5, -8, 4.5, 10, 8, 1, "hair"),
        C(-4.5, -10.6, -3, 9, 1, 1, "lace"), C(-3.5, -11.6, -3, 1, 1, 1, "lace"), C(-.5, -11.6, -3, 1, 1, 1, "lace"), C(2.5, -11.6, -3, 1, 1, 1, "lace"),
        C(clip, -7, -3, 1, 1, 3, "ribbon"), C(clip, -6, -3, 1, 2, 1, "ribbon"), C(clip, -6, -1, 1, 2, 1, "ribbon")]
    return [part("x_head", "head", head),
            part("x_skirt", "torso", [C(-4.5, 9, -2.5, 9, 3, 5, "cloth", .15), C(-5, 12, -3, 10, 3, 6, "skirt"), C(-2.5, 9.5, -3.6, 5, 5, 1, "apron"),
                                      C(-3, 8.5, 2.6, 2, 2, 1, "lace"), C(1, 8.5, 2.6, 2, 2, 1, "lace"), C(-1.5, 10, 3, 1, 4, 1, "lace"), C(.5, 10, 3, 1, 4, 1, "lace")]),
            part("x_arm_right", "right_arm", [C(-3.5, -2.8, -2.5, 5, 4, 5, "puff", .1), C(-3, 7, -2, 4, 2, 4, "cuff", .45)]),
            part("x_arm_left", "left_arm", [C(-1.5, -2.8, -2.5, 5, 4, 5, "puff", .1), C(-1, 7, -2, 4, 2, 4, "cuff", .45)]),
            part("x_shoe_right", "right_leg", [C(-2, 10, -2.5, 4, 2, 5, "shoe", .3)]), part("x_shoe_left", "left_leg", [C(-2, 10, -2.5, 4, 2, 5, "shoe", .3)])]

def felt():
    head = dome() + [C(-4.5, -9, -5.5, 2, 3, 1, "hair"), C(-2.5, -9, -5.5, 2, 2, 1, "hair"), C(-.5, -9, -5.5, 2, 3, 1, "hair"), C(1.5, -9, -5.5, 2, 1, 1, "hair"), C(3.5, -9, -5.5, 1, 4, 1, "hair"),
        C(-5.5, -8, -3.5, 1, 8, 7, "hair"), C(4.5, -8, -3.5, 1, 8, 7, "hair"), C(-4.5, -8, 4.5, 9, 7, 1, "hair"),
        C(-6.5, -3, 0, 1, 3, 2, "hair"), C(5.5, -4, 1, 1, 3, 2, "hair"), C(-2, -1, 4.8, 1, 3, 1, "hair"), C(1, -1, 4.8, 1, 2, 1, "hair"), C(-1, -11.5, 0, 1, 1, 3, "hair"),
        C(-6, -8, -3, 1, 2, 2, "ribbon"), C(-6, -9, -1.5, 1, 2, 1, "ribbon"), C(-6, -6.5, -3, 1, 2, 1, "ribbon")]
    return [part("x_head", "head", head),
            part("x_scarf", "torso", [C(-4.5, -.5, -2.6, 9, 2, 5, "trimc", .1), C(1, 1, 2.6, 2, 7, 1, "trimc"), C(-2.5, 1, 2.8, 2, 4, 1, "trimc")]),
            part("x_boot_right", "right_leg", [C(-2, 8, -2, 4, 2, 4, "shoe", .5)]), part("x_boot_left", "left_leg", [C(-2, 8, -2, 4, 2, 4, "shoe", .5)])]

def elsa():
    head = dome() + [C(-4.5, -9, -5.5, 3, 3, 1, "hair"), C(-1.5, -9, -5.5, 1, 4, 1, "hair"), C(-.5, -9, -5.5, 2, 2, 1, "hair"), C(1.5, -9, -5.5, 3, 3, 1, "hair"),
        C(-5.5, -8, -4, 1, 13, 7, "hair"), C(4.5, -8, -4, 1, 13, 7, "hair"), C(-5, -8, 4.5, 10, 11, 1, "hair"), C(-5.2, -8, -5.3, 1, 11, 1, "hair"), C(4.2, -8, -5.3, 1, 11, 1, "hair")]
    braid = [C(1.6 + (i % 2) * .5, 2.5 + i * 2, -4.6 - (0 if i else .2), 2, 2, 1, "hair") for i in range(5)] + [C(2, 12.5, -4.6, 1, 1, 1, "gem"), C(1.8, 13.5, -4.6, 2, 2, 1, "hair")]
    return [part("x_head", "head", head),
            part("x_back_hair", "torso", [C(-4.5, 0, 2.6, 9, 6, 1, "hair"), C(-4, 6, 2.8, 3, 5, 1, "hair"), C(-.5, 6, 2.8, 2, 7, 1, "hair"), C(2, 6, 2.8, 2, 4, 1, "hair")]),
            part("x_braid", "torso", braid),
            part("x_chest", "torso", [C(-4, -5, -3, 8, 5, 3, "cloth", .35)], (0, 7.0, -2.07), (-0.3927, 0, 0)),
            part("x_cape", "torso", [C(-4.5, 0, 0, 9, 12, 1, "skirt")], (0, 9, 2.4), (0.22, 0, 0)),
            part("x_tail_right", "torso", [C(-1, 0, -2, 1, 9, 4, "skirt")], (-4.3, 10, 0), (0, 0, 0.08)),
            part("x_tail_left", "torso", [C(0, 0, -2, 1, 9, 4, "skirt")], (4.3, 10, 0), (0, 0, -0.08)),
            part("x_arm_right", "right_arm", [C(-2, 5, -2, 3, 4, 4, "sleeve", .5)]), part("x_arm_left", "left_arm", [C(-1, 5, -2, 3, 4, 4, "sleeve", .5)]),
            part("x_boot_right", "right_leg", [C(-2, 9, -2, 4, 3, 4, "shoe", .45)]), part("x_boot_left", "left_leg", [C(-2, 9, -2, 4, 3, 4, "shoe", .45)])]

CHARS = {"ram": (maid(1), 4), "rem": (maid(-1), 4), "felt": (felt(), 3), "elsa": (elsa(), 3)}

def base(arm):
    """Distribucion estandar de una skin (la misma que SkinLayout), con brazos de 3 o 4 px."""
    def c(u, v, x, y, z, w, h, d, g=0): return dict(u=u, v=v, x=x, y=y, z=z, w=w, h=h, d=d, g=g)
    rx = -arm + 1
    return [("body", "", (0, 12, 0), (0, 0, 0), []),
            ("head", "body", (0, -12, 0), (0, 0, 0), [c(0, 0, -4, -8, -4, 8, 8, 8), c(32, 0, -4, -8, -4, 8, 8, 8, .5)]),
            ("torso", "body", (0, -12, 0), (0, 0, 0), [c(16, 16, -4, 0, -2, 8, 12, 4), c(16, 32, -4, 0, -2, 8, 12, 4, .25)]),
            ("right_arm", "body", (-5, -10, 0), (0, 0, 0), [c(40, 16, rx, -2, -2, arm, 12, 4), c(40, 32, rx, -2, -2, arm, 12, 4, .25)]),
            ("left_arm", "body", (5, -10, 0), (0, 0, 0), [c(32, 48, -1, -2, -2, arm, 12, 4), c(48, 48, -1, -2, -2, arm, 12, 4, .25)]),
            ("right_leg", "body", (-1.9, 0, 0), (0, 0, 0), [c(0, 16, -2, 0, -2, 4, 12, 4), c(0, 32, -2, 0, -2, 4, 12, 4, .25)]),
            ("left_leg", "body", (1.9, 0, 0), (0, 0, 0), [c(16, 48, -2, 0, -2, 4, 12, 4), c(0, 48, -2, 0, -2, 4, 12, 4, .25)])]

def paint(pal, rng, mat, face, i, j, w, h):
    side = face not in ("up", "down")
    last = side and j == h - 1
    if mat == "hair":
        c = pal["hair"][(0, 1, 0, 2)[(i * 3 + (face in ("east", "west"))) % 4]]
        if side and h > 3 and j == h - 1: c = pal["hair"][1]
    elif mat == "cloth": c = pal["cloth"]
    elif mat == "skirt": c = pal["trim"] if last else tuple(k + (9 if i % 3 == 0 else 0) for k in pal["cloth"])
    elif mat == "apron": c = (212, 214, 224) if i in (0, w - 1) or last else BLANCO
    elif mat == "puff": c = BLANCO if last else pal["cloth"]
    elif mat == "sleeve": c = pal["trim"] if side and j in (0, h - 1) else pal["cloth"]
    elif mat == "cuff": c = pal["cloth"] if side and j == 0 else BLANCO
    elif mat == "lace": c = BLANCO if (i + j) % 2 == 0 else (214, 216, 226)
    elif mat == "ribbon": c = BLANCO if side and i == 0 and j == 0 else pal["gem"]
    elif mat == "trimc": c = pal["trim"]
    elif mat == "gem": c = pal["gem"]
    elif mat == "shoe": c = tuple(min(255, k + 22) for k in pal["shoe"]) if side and j == 0 else pal["shoe"]
    n = rng.randint(-4, 4)
    return tuple(max(0, min(255, k + n)) for k in c) + (255,)

def skin_front(atlas, faces, top):
    """Pinta la pieza con el diseño del frente del torso de la skin (base mas capa exterior), para que no lo tape."""
    base_px, over = atlas.crop((20, 20, 28, 32)), atlas.crop((20, 36, 28, 48))
    base_px.alpha_composite(over)
    for f, (fx, fy, fw, fh) in faces.items():
        for i in range(fw):
            for j in range(fh):
                col = 0 if f == "east" else 7 if f == "west" else i
                row = top if f == "up" else top + 4 if f == "down" else top + j
                atlas.putpixel((fx + i, fy + j), base_px.getpixel((col, max(0, min(11, row)))))

def build(key):
    extras, arm = CHARS[key]
    rng = random.Random(sum(map(ord, key)))
    atlas = Image.new("RGBA", (128, 128)); atlas.paste(Image.open(os.path.join(HERE, f"skin_{key}.png")).convert("RGBA"), (0, 0))
    spots = [(64, 0, 128, 64), (0, 64, 128, 128)]
    si, x, y, row, out = 0, 64, 0, 0, []
    for name, parent, pivot, rot, cubes in extras:
        done = []
        for a, b, c, w, h, d, g, mat in cubes:
            W, H = 2 * (w + d), d + h
            if x + W > spots[si][2]: x, y, row = spots[si][0], y + row, 0
            if y + H > spots[si][3]: si += 1; x, y, row = spots[si][0], spots[si][1], 0
            u, v = x, y; x += W; row = max(row, H)
            faces = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h),
                     "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
            for f, (fx, fy, fw, fh) in faces.items():
                for i in range(fw):
                    for j in range(fh): atlas.putpixel((fx + i, fy + j), paint(PAL[key], rng, mat, f, i, j, fw, fh))
            if name == "x_chest" and key == "elsa": skin_front(atlas, faces, int(pivot[1] + b))
            done.append(dict(u=u, v=v, x=a, y=b, z=c, w=w, h=h, d=d, g=g))
        out.append((name, parent, pivot, rot, done))
    return base(arm) + out, atlas

def java(all_parts):
    f = lambda v: f"{v:.4f}F"
    L = ["package com.mzcheckpoint.client.npc;", "", "import java.util.Map;", "",
         "/** GENERADO por tools/npc/skins_3d.py (no editar a mano): Ram, Rem, Felt y Elsa, su skin mas piezas en 3D. */",
         "final class SkinnedLayouts {", "    private SkinnedLayouts() {}", "    static final int TEX = 128;", ""]
    for k, parts in all_parts.items():
        L.append(f"    private static final NpcLayouts.Part[] {k.upper()} = {{")
        for name, parent, pivot, rot, cubes in parts:
            cs = ", ".join(f"new NpcLayouts.Cube({c['u']}, {c['v']}, " + ", ".join(f(c[n]) for n in ("x", "y", "z", "w", "h", "d", "g")) + ", false)" for c in cubes)
            L.append(f'        new NpcLayouts.Part("{name}", "{parent}", ' + ", ".join(map(f, tuple(pivot) + tuple(rot))) + f", new NpcLayouts.Cube[] {{{cs}}}),")
        L.append("    };")
    L += ["    static final Map<String, NpcLayouts.Part[]> ALL = Map.of(" + ", ".join(f'"{k}", {k.upper()}' for k in all_parts) + ");", "}", ""]
    return "\n".join(L)

if __name__ == "__main__":
    made = {}
    for k in CHARS:
        parts, atlas = build(k)
        atlas.save(os.path.join(TEX, f"npc_{k}_3d.png")); made[k] = parts
        print(k, len(parts), "partes")
    open(JAVA, "w").write(java(made))
