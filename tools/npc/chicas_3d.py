#!/usr/bin/env python3
"""Volumen en 3D para Rem, Ram, Emilia y Echidna, ENCIMA de sus modelos actuales (no modifica las texturas originales).
Genera npc_{rem,ram,emilia}_3d.png (256x256), echidna_3d.png (128x128), client/npc/NpcExtras.java y client/echidna/EchidnaExtras.java.
El pecho de Rem, Ram y Emilia ya viene en su modelo (pieza torso_r1); a Echidna se le agrega la misma, cubierta por el vestido.
Coordenadas de modelo Java: Y hacia abajo, frente en -Z, derecha del personaje en -X."""
import os, random
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
TEX = os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity")
CLIENT = os.path.join(ROOT, "src/main/java/com/mzcheckpoint/client")
BLANCO, ORO, NEGRO = (228, 226, 232), (232, 196, 110), (38, 36, 42)

# pelo = (medio, oscuro, claro); tela, borde y adorno
PAL = {
    "rem":     dict(hair=((112, 144, 226), (92, 118, 196), (140, 176, 236)), cloth=(46, 44, 52), trim=BLANCO, gem=(118, 82, 172)),
    "ram":     dict(hair=((232, 112, 142), (204, 88, 118), (242, 144, 166)), cloth=(46, 44, 52), trim=BLANCO, gem=(118, 82, 172)),
    "emilia":  dict(hair=((214, 212, 224), (188, 184, 202), (234, 232, 242)), cloth=BLANCO, trim=(112, 74, 144), gem=ORO),
    "echidna": dict(hair=((232, 232, 236), (206, 206, 214), (246, 246, 248)), cloth=(34, 32, 38), trim=(176, 170, 180), gem=(60, 168, 128)),
}

def C(x, y, z, w, h, d, mat, g=0): return (x, y, z, w, h, d, g, mat)
def part(name, parent, cubes, pivot=(0, 0, 0), rot=(0, 0, 0)): return (name, parent, pivot, rot, cubes)

def dome():                                    # volumen de la coronilla, por encima de la capa exterior
    return [C(-4.5, -9.5, -4.5, 9, 1, 9, "hair"), C(-3.5, -10.5, -3.5, 7, 1, 7, "hair")]

def sleeves(head_parent_right, head_parent_left):
    return [part("x_sleeve_right", head_parent_right, [C(-3, -3, -3, 5, 4, 6, "cloth"), C(-2.5, 7, -2.5, 4, 2, 5, "cuff", .4)]),
            part("x_sleeve_left", head_parent_left, [C(-2, -3, -3, 5, 4, 6, "cloth"), C(-1.5, 7, -2.5, 4, 2, 5, "cuff", .4)])]

def maid(long_side):
    """Rem y Ram: melena corta con volumen, flequillo mas largo de un lado, broche, cofia, lazo del delantal y zapatos."""
    s = long_side                              # -1 = lado derecho del personaje, 1 = izquierdo
    fr = [C(-4.5 + i * 1.8, -9, -5.5, 2, h, 1, "hair") for i, h in enumerate((4, 3, 2, 2, 2) if s < 0 else (2, 2, 2, 3, 4))]
    clip = 3.6 if s < 0 else -5.6              # el broche va del otro lado
    head = dome() + fr + [C(-5.5, -7, -4, 1, 8, 8, "hair"), C(4.5, -7, -4, 1, 8, 8, "hair"), C(-5, -7, 4.5, 10, 8, 1, "hair"),
        C(clip, -6.5, -6, 2, 1, 1, "gem"), C(clip + .5, -7, -6, 1, 2, 1, "gem"),
        C(-4.5, -11, -2.5, 9, 1, 2, "lace"), C(-3.5, -12, -2.5, 1, 1, 1, "lace"), C(-.5, -12, -2.5, 1, 1, 1, "lace"), C(2.5, -12, -2.5, 1, 1, 1, "lace")]
    return [part("x_head", "head", head),
            part("x_bow", "torso", [C(-3.5, 8, 3, 3, 3, 1, "lace"), C(.5, 8, 3, 3, 3, 1, "lace"), C(-.5, 8.5, 3.2, 1, 2, 1, "lace"),
                                    C(-2.5, 11, 3.4, 1, 6, 1, "lace"), C(1.5, 11, 3.4, 1, 6, 1, "lace")]),
            *sleeves("right_arm", "left_arm"),
            part("x_shoe_right", "right_leg", [C(-2, 10, -2.5, 4, 2, 5, "shoe", .3)]), part("x_shoe_left", "left_leg", [C(-2, 10, -2.5, 4, 2, 5, "shoe", .3)])]

def emilia():
    head = dome() + [C(-4.5, -9, -5.5, 2, 3, 1, "hair"), C(-2.5, -9, -5.5, 2, 2, 1, "hair"), C(-.5, -9, -5.5, 1, 4, 1, "hair"), C(.5, -9, -5.5, 2, 2, 1, "hair"), C(2.5, -9, -5.5, 2, 3, 1, "hair"),
        C(-5.5, -7, -4, 1, 14, 2, "hair"), C(4.5, -7, -4, 1, 14, 2, "hair"),
        # flor blanca del costado, con centro dorado
        C(-6.5, -7, -2, 1, 2, 2, "lace"), C(-6.5, -9, -1.5, 1, 2, 1, "lace"), C(-6.5, -5, -1.5, 1, 2, 1, "lace"), C(-6.5, -6.5, -4, 1, 1, 2, "lace"), C(-6.5, -6.5, 0, 1, 1, 2, "lace"), C(-7, -6.5, -1.5, 1, 1, 1, "gem")]
    return [part("x_head", "head", head),
            part("x_hair_tips", "head", [C(-3.5, 17, .5, 2, 3, 3, "hair"), C(-.5, 17, .5, 2, 5, 3, "hair"), C(2, 17, .5, 2, 2, 3, "hair")]),
            part("x_brooch", "torso", [C(-.5, .5, -5, 1, 1, 1, "gem")]),
            *sleeves("right_arm", "left_arm"),
            part("x_boot_right", "right_leg", [C(-2, 9, -2, 4, 3, 4, "cuff", .45)]), part("x_boot_left", "left_leg", [C(-2, 9, -2, 4, 3, 4, "cuff", .45)])]

def echidna():
    """Partes para EchidnaModel: el cuerpo tiene el eje en la cadera (el cuello queda en y = -12)."""
    head = dome() + [C(-5.5, -8.5, -3.5, 1, 13, 7, "hair"), C(4.5, -8.5, -3.5, 1, 13, 7, "hair"), C(-5, -8, -5.5, 1, 14, 1, "hair"), C(4, -8, -5.5, 1, 14, 1, "hair"),
        C(-4, -9, -5.5, 2, 3, 1, "hair"), C(-2, -9, -5.5, 2, 2, 1, "hair"), C(0, -9, -5.5, 2, 2, 1, "hair"), C(2, -9, -5.5, 2, 3, 1, "hair"),
        # mariposa negra con gema, en el costado izquierdo
        C(5.5, -8, -3, 1, 3, 2, "cloth"), C(5.5, -8, 0, 1, 3, 2, "cloth"), C(5.6, -7, -1, 1, 1, 1, "gem")]
    return [part("x_head", "head", head),
            part("x_hair_long", "body", [C(-4.5, -6, 2.7, 3, 9, 1, "hair"), C(-1.5, -6, 2.7, 3, 11, 1, "hair"), C(1.5, -6, 2.7, 3, 8, 1, "hair")]),
            part("x_chest", "body", [C(-4, -5, -2, 8, 4, 2, "cloth", .26)], (0, -6.6, -2.07), (-0.3927, 0, 0)),
            part("x_collar", "body", [C(-2, -12, -3, 4, 1, 1, "lace"), C(-.5, -11, -4.2, 1, 1, 1, "gem")]),
            part("x_skirt", "body", [C(-4.5, -1, -2.5, 9, 4, 5, "skirt", .1), C(-5, 3, -3, 10, 4, 6, "skirt", .1), C(-5.5, 7, -3.5, 11, 3, 7, "skirt")]),
            part("x_sleeve_right", "arm_r", [C(-3, 5, -3, 5, 4, 6, "sleeve")]), part("x_sleeve_left", "arm_l", [C(-2, 5, -3, 5, 4, 6, "sleeve")])]

# ---------------------------------------------------------------- pintura
def paint(pal, rng, mat, face, i, j, w, h):
    side = face not in ("up", "down")
    if mat == "hair":
        c = pal["hair"][(0, 1, 0, 2)[(i * 3 + (face in ("east", "west"))) % 4]]
        if side and h > 3 and j == h - 1: c = pal["hair"][1]
    elif mat == "cloth": c = pal["trim"] if side and j == h - 1 else pal["cloth"]
    elif mat == "skirt": c = pal["trim"] if side and j == h - 1 and h == 3 else tuple(k + (10 if i % 3 == 0 else 0) for k in pal["cloth"])
    elif mat == "sleeve": c = pal["trim"] if side and j == h - 1 else pal["cloth"]
    elif mat == "cuff": c = pal["trim"] if j == 0 else (pal["cloth"] if pal["cloth"] != BLANCO else BLANCO)
    elif mat == "lace": c = BLANCO if (i + j) % 2 == 0 else (206, 202, 212)
    elif mat == "gem": c = pal["gem"]
    elif mat == "shoe": c = NEGRO
    n = rng.randint(-4, 4)
    return tuple(max(0, min(255, k + n)) for k in c) + (255,)

def build(name, parts, base, size, x0):
    """Empaqueta las cajas nuevas a la derecha de la textura original (desde x0)."""
    rng = random.Random(len(name) * 97)
    atlas = Image.new("RGBA", (size, size)); atlas.paste(Image.open(os.path.join(TEX, base)).convert("RGBA"), (0, 0))
    x, y, row, out = x0, 0, 0, []
    for pname, parent, pivot, rot, cubes in parts:
        done = []
        for a, b, c, w, h, d, g, mat in cubes:
            W, H = 2 * (w + d), d + h
            if x + W > size: x, y, row = x0, y + row, 0
            assert y + H <= size, (name, "atlas lleno")
            u, v = x, y; x += W; row = max(row, H)
            faces = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h),
                     "north": (u + d, v + d, w, h), "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
            for f, (fx, fy, fw, fh) in faces.items():
                for i in range(fw):
                    for j in range(fh): atlas.putpixel((fx + i, fy + j), paint(PAL[name], rng, mat, f, i, j, fw, fh))
            done.append(dict(u=u, v=v, x=a, y=b, z=c, w=w, h=h, d=d, g=g))
        out.append((pname, parent, pivot, rot, done))
    return out, atlas

def all_parts():
    r = {k: build(k, p, f"npc_{k}.png", 256, 128) for k, p in (("rem", maid(-1)), ("ram", maid(1)), ("emilia", emilia()))}
    r["echidna"] = build("echidna", echidna(), "echidna.png", 128, 64)
    return r

f = lambda v: f"{v:.4f}F"

def npc_java(r):
    L = ["package com.mzcheckpoint.client.npc;", "", "import java.util.Map;", "",
         "/** GENERADO por tools/npc/chicas_3d.py (no editar a mano): piezas en 3D que se suman a los modelos de Rem, Ram y Emilia. */",
         "final class NpcExtras {", "    private NpcExtras() {}", "    static final int TEX = 256;", ""]
    for k in ("rem", "ram", "emilia"):
        L.append(f"    private static final NpcLayouts.Part[] {k.upper()} = {{")
        for name, parent, pivot, rot, cubes in r[k][0]:
            cs = ", ".join(f"new NpcLayouts.Cube({c['u']}, {c['v']}, " + ", ".join(f(c[n]) for n in ("x", "y", "z", "w", "h", "d", "g")) + ", false)" for c in cubes)
            L.append(f'        new NpcLayouts.Part("{name}", "{parent}", ' + ", ".join(map(f, tuple(pivot) + tuple(rot))) + f", new NpcLayouts.Cube[] {{{cs}}}),")
        L.append("    };")
    L += ['    static final Map<String, NpcLayouts.Part[]> ALL = Map.of("rem", REM, "ram", RAM, "emilia", EMILIA);', "}", ""]
    return "\n".join(L)

def echidna_java(parts):
    L = ["package com.mzcheckpoint.client.echidna;", "",
         "import net.minecraft.client.model.geom.PartPose;", "import net.minecraft.client.model.geom.builders.CubeDeformation;",
         "import net.minecraft.client.model.geom.builders.CubeListBuilder;", "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
         "/** GENERADO por tools/npc/chicas_3d.py (no editar a mano): piezas en 3D de Echidna. */",
         "final class EchidnaExtras {", "    private EchidnaExtras() {}", "",
         "    static void add(PartDefinition body, PartDefinition head, PartDefinition armR, PartDefinition armL) {"]
    var = {"body": "body", "head": "head", "arm_r": "armR", "arm_l": "armL"}
    for name, parent, pivot, rot, cubes in parts:
        L.append(f'        {var[parent]}.addOrReplaceChild("{name}", CubeListBuilder.create()')
        L += [f"            .texOffs({c['u']}, {c['v']}).addBox(" + ", ".join(f(c[n]) for n in ("x", "y", "z", "w", "h", "d")) + f", new CubeDeformation({f(c['g'])}))" for c in cubes]
        L[-1] += ", PartPose.offsetAndRotation(" + ", ".join(map(f, tuple(pivot) + tuple(rot))) + "));"
    L += ["    }", "}", ""]
    return "\n".join(L)

if __name__ == "__main__":
    r = all_parts()
    for k, (parts, atlas) in r.items():
        atlas.save(os.path.join(TEX, ("echidna_3d.png" if k == "echidna" else f"npc_{k}_3d.png")))
        print(k, sum(len(p[4]) for p in parts), "cubos nuevos")
    open(os.path.join(CLIENT, "npc/NpcExtras.java"), "w").write(npc_java(r))
    open(os.path.join(CLIENT, "echidna/EchidnaExtras.java"), "w").write(echidna_java(r["echidna"][0]))
