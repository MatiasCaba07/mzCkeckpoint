#!/usr/bin/env python3
"""Fuente unica de los modelos, texturas y animaciones de Petelgeuse.
Genera: geo.json + animation.json (GeckoLib), .bbmodel (Blockbench) y .png.
OJO: volver a ejecutarlo SOBRESCRIBE lo editado a mano en Blockbench."""
import json, os, io, base64, uuid, random, math
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../../src/main/resources/assets/mzcheckpoint")
random.seed(7)

# ---------------------------------------------------------------- texturas
def noise(d, box, base, j=8):
    for x in range(box[0], box[2]):
        for y in range(box[1], box[3]):
            n = random.randint(-j, j)
            d.point((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))

def skin():   # skin generica 64x64 (formato estandar de jugador): reemplazable por cualquier skin
    im = Image.new("RGBA", (64, 64)); d = ImageDraw.Draw(im)
    noise(d, (0, 0, 32, 16), (188, 145, 112)); noise(d, (0, 0, 32, 11), (78, 58, 42)); noise(d, (8, 11, 16, 16), (188, 145, 112))
    for x in (9, 13): d.rectangle([x, 12, x + 1, 12], fill=(240, 240, 240, 255)); d.point((x + (1 if x == 9 else 0), 12), (50, 70, 110, 255))
    d.rectangle([11, 14, 12, 14], fill=(120, 80, 70, 255))
    noise(d, (16, 16, 40, 32), (92, 96, 108)); noise(d, (40, 16, 56, 32), (92, 96, 108)); noise(d, (32, 48, 48, 64), (92, 96, 108))
    noise(d, (40, 28, 56, 32), (188, 145, 112)); noise(d, (32, 60, 48, 64), (188, 145, 112))
    noise(d, (0, 16, 16, 32), (60, 62, 74)); noise(d, (16, 48, 32, 64), (60, 62, 74))
    noise(d, (0, 28, 16, 32), (38, 34, 32)); noise(d, (16, 60, 32, 64), (38, 34, 32))
    return im

MAT = {"limb": (0, 0), "cloak": (16, 0), "collar": (32, 0), "skin": (48, 0), "hair": (0, 16), "face": (16, 16), "hand": (32, 16), "claw": (48, 16)}
def atlas():
    im = Image.new("RGBA", (64, 32)); d = ImageDraw.Draw(im)
    def tile(n, c, j): x, y = MAT[n]; noise(d, (x, y, x + 16, y + 16), c, j); return x, y
    x, y = tile("limb", (16, 9, 26), 5)
    for i in range(16):
        d.point((x, y + i), (96, 32, 176, 255)); d.point((x + 15, y + i), (70, 24, 130, 255))
    x, y = tile("cloak", (48, 33, 40), 9)
    x, y = tile("collar", (128, 26, 62), 7); d.line([x, y + 3, x + 15, y + 3], fill=(206, 96, 100, 255))
    for k in (3, 10): d.line([x + k, y + 8, x + k + 3, y + 12], fill=(206, 96, 100, 255)); d.line([x + k + 3, y + 8, x + k, y + 12], fill=(206, 96, 100, 255))
    tile("skin", (196, 212, 170), 4); tile("hair", (38, 104, 66), 14)
    x, y = tile("face", (200, 216, 174), 3)
    d.rectangle([x, y, x + 15, y + 2], fill=(38, 104, 66, 255))
    for px in (x + 1, x + 6, x + 7, x + 12, x + 14): d.line([px, y + 3, px, y + 4], fill=(38, 104, 66, 255))
    for ex in (x + 3, x + 10): d.ellipse([ex, y + 5, ex + 3, y + 8], fill=(58, 22, 36, 255)); d.point((ex + 1, y + 7), (170, 40, 60, 255))
    d.rectangle([x + 4, y + 11, x + 11, y + 14], fill=(92, 14, 34, 255))
    for px in (x + 4, x + 6, x + 9, x + 11): d.point((px, y + 11), (236, 232, 214, 255)); d.point((px, y + 14), (236, 232, 214, 255))
    x, y = tile("hand", (30, 8, 46), 6)
    for i in range(16): d.point((x + i, y), (140, 52, 220, 255)); d.point((x, y + i), (140, 52, 220, 255))
    tile("claw", (112, 38, 180), 14)
    return im

# ---------------------------------------------------------------- geometria (convencion Bedrock: mira a -Z)
FACES = ("north", "south", "east", "west", "up", "down")
def mat(m):
    x, y = MAT[m]
    uv = {f: ([x, y], [16, 16]) for f in FACES}
    if m == "face": uv = {f: ([MAT["skin"][0], MAT["skin"][1]], [16, 16]) for f in FACES}; uv["north"] = ([x, y], [16, 16])
    return uv

def boxuv(u, v, w, h, d, off=0, part=None):
    """UV de caja de skin vanilla; off/part recortan un tramo vertical (brazo/antebrazo)."""
    part = part or h
    r = {"east": ([u, v + d + off], [d, part]), "north": ([u + d, v + d + off], [w, part]), "west": ([u + d + w, v + d + off], [d, part]),
         "south": ([u + 2 * d + w, v + d + off], [w, part]), "up": ([u + d, v], [w, d]), "down": ([u + d + w, v], [w, d])}
    return r

class Model:
    def __init__(s, name, tw, th): s.name, s.tw, s.th, s.bones = name, tw, th, []
    def bone(s, name, parent, pivot, rot=None):
        s.bones.append(dict(name=name, parent=parent, pivot=list(pivot), rot=list(rot) if rot else None, cubes=[])); return name
    def cube(s, bone, origin, size, uv, inflate=0):
        next(b for b in s.bones if b["name"] == bone)["cubes"].append(dict(origin=list(origin), size=list(size), uv=uv, inflate=inflate))

def human():
    m = Model("petelgeuse", 64, 64); B, C = m.bone, m.cube
    B("root", None, (0, 0, 0)); B("hips", "root", (0, 12, 0)); B("torso", "hips", (0, 12, 0)); B("chest", "torso", (0, 18, 0)); B("head", "chest", (0, 24, 0))
    C("torso", (-4, 12, -2), (8, 6, 4), boxuv(16, 16, 8, 12, 4, 6, 6)); C("chest", (-4, 18, -2), (8, 6, 4), boxuv(16, 16, 8, 12, 4, 0, 6))
    C("head", (-4, 24, -4), (8, 8, 8), boxuv(0, 0, 8, 8, 8)); C("head", (-4, 24, -4), (8, 8, 8), boxuv(32, 0, 8, 8, 8), .5)
    for side, sx, au, lu in (("right", -1, (40, 16), (0, 16)), ("left", 1, (32, 48), (16, 48))):
        ax = -8 if sx < 0 else 4; px = 5 * sx
        B(side + "_arm", "chest", (px, 22, 0)); B(side + "_forearm", side + "_arm", (6 * sx, 18, 0)); B(side + "_hand", side + "_forearm", (6 * sx, 14, 0))
        C(side + "_arm", (ax, 18, -2), (4, 6, 4), boxuv(*au, 4, 12, 4, 0, 6))
        C(side + "_forearm", (ax, 14, -2), (4, 4, 4), boxuv(*au, 4, 12, 4, 6, 4))
        C(side + "_hand", (ax, 12, -2), (4, 2, 4), boxuv(*au, 4, 12, 4, 10, 2))
        lx = -4 if sx < 0 else 0
        B(side + "_leg", "hips", (2 * sx, 12, 0)); B(side + "_shin", side + "_leg", (2 * sx, 6, 0))
        C(side + "_leg", (lx, 6, -2), (4, 6, 4), boxuv(*lu, 4, 12, 4, 0, 6)); C(side + "_shin", (lx, 0, -2), (4, 6, 4), boxuv(*lu, 4, 12, 4, 6, 6))
    return m

def spider():
    m = Model("petelgeuse_spider", 64, 32); B, C = m.bone, m.cube
    B("root", None, (0, 0, 0)); B("body", "root", (0, 20, 0)); B("abdomen", "body", (0, 20, 5)); B("chest", "body", (0, 24, -2)); B("head", "chest", (0, 34, -5))
    C("body", (-6, 15, -5), (12, 10, 12), mat("limb")); C("abdomen", (-9, 14, 6), (18, 14, 17), mat("limb")); C("abdomen", (-8, 27, 7), (16, 3, 13), mat("cloak"))
    C("chest", (-7, 23, -6), (14, 12, 9), mat("cloak")); C("chest", (-9, 31, -6), (18, 5, 10), mat("cloak"))
    C("chest", (-5, 31, -8), (10, 6, 4), mat("collar")); C("chest", (-7, 34, -4), (14, 4, 7), mat("collar"))
    for i, x in enumerate((-9, -5, -1, 3, 7)): C("chest", (x, 17 + (i % 2) * 3, -6.5), (2.5, 7, 1), mat("cloak"))
    for i, x in enumerate((-8, -3, 2, 6)): C("chest", (x, 16 + (i % 2) * 4, 2.5), (3, 9, 1), mat("cloak"))
    C("head", (-4, 34, -10), (8, 9, 8), mat("face")); C("head", (-4.5, 41, -10.5), (9, 3, 9), mat("hair")); C("head", (-4.5, 36, -3), (9, 7, 2), mat("hair"))
    for x, h in ((-4.5, 6), (3.5, 7), (-3, 2), (-.5, 3), (2, 2)): C("head", (x, 41 - h, -10.6), (1.2, h, 1), mat("hair"))
    C("head", (0, 44, -6), (1, 3, 1), mat("hair"))
    # cuatro patas largas: femur sube (codo por encima de la cabeza), tibia cae al suelo
    for n, sx, z, yaw in (("leg_fr", -1, -4, 1), ("leg_fl", 1, -4, -1), ("leg_br", -1, 6, -1), ("leg_bl", 1, 6, 1)):
        hip = (6 * sx, 20, z); knee = (hip[0] + 24 * sx, 20, z); foot = (knee[0] + 33 * sx, 20, z)
        B(n, "body", hip, (0, -35 * yaw, 0)); B(n + "_up", n, hip, (0, 0, -52 * sx)); B(n + "_low", n + "_up", knee, (0, 0, 134 * sx)); B(n + "_tip", n + "_low", foot, (0, 0, -14 * sx))
        def seg(b, x0, x1, t, mm="limb"): C(b, (min(x0, x1), 20 - t / 2, z - t / 2), (abs(x1 - x0), t, t), mat(mm))
        seg(n + "_up", hip[0], knee[0], 6); seg(n + "_low", knee[0], foot[0], 4.6)
        for k in (-2, 0, 2): C(n + "_tip", (foot[0] + (0 if sx > 0 else -7), 19, z + k - .6), (7, 1.6, 1.2), mat("claw"))
    for side, sx in (("right", -1), ("left", 1)):     # brazos delanteros con manos
        sh = (8 * sx, 29, -4); el = (8 * sx, 17, -4); wr = (8 * sx, 5, -4)
        B(side + "_arm", "chest", sh, (-20, 0, -28 * sx)); B(side + "_forearm", side + "_arm", el, (-55, 0, 20 * sx)); B(side + "_hand", side + "_forearm", wr, (40, 0, 0))
        C(side + "_arm", (sh[0] - 2, 17, -6), (4, 12, 4), mat("limb")); C(side + "_forearm", (sh[0] - 1.5, 5, -5.5), (3, 12, 3), mat("limb"))
        C(side + "_hand", (sh[0] - 2.5, 2, -6), (5, 3, 3), mat("hand"))
        for k in range(4): C(side + "_hand", (sh[0] - 2.5 + k * 1.35, -3, -5.5), (1, 5, 1.2), mat("claw"))
    return m

def hand():
    m = Model("invisible_hand", 64, 32); B, C = m.bone, m.cube
    B("root", None, (0, 8, 0)); B("aim", "root", (0, 8, 0)); B("wrist", "aim", (0, 8, 8)); B("palm", "wrist", (0, 8, 4))
    C("wrist", (-4, 6, 4), (8, 4, 5), mat("hand")); C("palm", (-7, 6, -6), (14, 4, 10), mat("hand")); C("palm", (-5, 9.5, -3), (10, 1, 6), mat("limb"))
    for i, (x, L) in enumerate(((-7, 5), (-3.4, 6.5), (.2, 7), (3.8, 5.5))):
        p = "palm"; z = -6
        for j, (ln, t) in enumerate(((L, 3.2), (L * .8, 2.8), (L * .65, 2.2))):
            n = f"finger{i+1}_{j+1}"; B(n, p, (x + 1.6, 8, z)); C(n, (x + 1.6 - t / 2, 8 - t / 2, z - ln), (t, t, ln), mat("claw" if j == 2 else "hand")); p = n; z -= ln
    B("thumb_1", "palm", (7, 8, 1), (0, -42, 0)); C("thumb_1", (5.3, 6.3, -5), (3.4, 3.4, 6), mat("hand"))
    B("thumb_2", "thumb_1", (7, 8, -5)); C("thumb_2", (5.6, 6.6, -11), (2.8, 2.8, 6), mat("claw"))
    # brazo: se estira (escala Z) hasta Petelgeuse. Largo base = 32 px = 2 bloques
    B("arm", "aim", (0, 8, 8)); p = "arm"
    for i in range(5):
        n = f"arm_{i+1}"; z = 8 + i * 6.4; t = 5.4 - i * .55; B(n, p, (0, 8, z)); C(n, (-t / 2, 8 - t / 2, z), (t, t, 6.6), mat("limb")); p = n
    return m

# ---------------------------------------------------------------- animaciones
# {nombre: (duracion, bucle, {hueso: {canal: [(t,(x,y,z))]}})}. Rotacion: brazo x<0 = hacia adelante; dedo x>0 = cerrar.
def R(*k): return {"rotation": list(k)}
def P(*k): return {"position": list(k)}
def RP(r, p): return {"rotation": r, "position": p}
Z = (0, 0, 0)
def wave(L, amp, ph=0, n=8, base=Z):
    return [(round(L * i / n, 3), tuple(round(base[c] + amp[c] * math.sin(2 * math.pi * i / n + ph + c * 1.3), 2) for c in range(3))) for i in range(n + 1)]

def keys(L, *steps): return [(t, v) for t, v in steps]

def human_anims():
    a = {}
    def add(n, L, loop, **b): a[n] = (L, loop, b)
    add("idle", 3, True, chest=R(*wave(3, (1.8, 0, 0))), head=R(*wave(3, (2, 5, 3), 1)), right_arm=R(*wave(3, (3, 0, 2), 0, base=(0, 0, 4))), left_arm=R(*wave(3, (3, 0, 2), 2, base=(0, 0, -4))))
    def walk(n, L, sw, lean, jit):
        add(n, L, True, torso=R(*wave(L, (jit, 6, jit), 0, base=(lean, 0, 0))), head=R(*wave(L, (jit * 2, jit * 2, jit * 3), 2)),
            right_leg=R(*wave(L, (sw, 0, 0))), left_leg=R(*wave(L, (sw, 0, 0), math.pi)),
            right_shin=R(*wave(L, (sw * .6, 0, 0), 1.6, base=(sw * .6, 0, 0))), left_shin=R(*wave(L, (sw * .6, 0, 0), 1.6 + math.pi, base=(sw * .6, 0, 0))),
            right_arm=R(*wave(L, (sw * .8, 0, jit * 2), math.pi, base=(0, 0, 5))), left_arm=R(*wave(L, (sw * .8, 0, jit * 2), 0, base=(0, 0, -5))),
            hips=P(*[(t, (0, abs(v[0]) / sw * .8, 0)) for t, v in wave(L, (sw, 0, 0))]))
    walk("walk", 1.2, 28, 3, 1); walk("p2_walk", .8, 40, 12, 6); walk("p3_walk", 1.1, 34, 26, 11)
    add("talk", 4, True,
        head=R((0, Z), (.6, (-6, 14, 8)), (1.4, (8, -6, -10)), (2.2, (-3, -16, 4)), (3, (12, 4, 0)), (4, Z)),
        chest=R((0, Z), (1, (6, -8, 0)), (2.4, (-5, 10, 0)), (4, Z)),
        right_arm=R((0, (0, 0, 6)), (.6, (-62, -10, 26)), (1.4, (-30, 0, 40)), (2.4, (-85, 10, 12)), (3.2, (-20, 0, 10)), (4, (0, 0, 6))),
        right_forearm=R((0, Z), (.6, (-48, 0, 0)), (1.4, (-75, 0, 0)), (2.4, (-12, 0, 0)), (4, Z)),
        right_hand=R((0, Z), (.8, (0, 60, 0)), (1.6, (25, -40, 0)), (2.6, (-30, 0, 0)), (4, Z)),
        left_arm=R((0, (0, 0, -6)), (1, (-20, 0, -30)), (2, (-55, 20, -14)), (3, (-34, 0, -44)), (4, (0, 0, -6))),
        left_forearm=R((0, Z), (1.2, (-55, 0, 0)), (2, (-90, 0, 0)), (4, Z)))
    add("point", 1.4, False, torso=R((0, Z), (.35, (-4, 18, 0)), (.6, (9, -14, 0)), (1.4, Z)), head=R((0, Z), (.6, (2, 10, 14)), (1.4, Z)),
        right_arm=R((0, Z), (.35, (-40, 0, 30)), (.6, (-96, -8, 0)), (1.05, (-92, -8, 0)), (1.4, Z)), right_forearm=R((0, Z), (.35, (-80, 0, 0)), (.6, Z), (1.4, Z)))
    add("command", 1.2, False, chest=R((0, Z), (.4, (-10, 0, 0)), (.65, (14, 0, 0)), (1.2, Z)), head=R((0, Z), (.4, (-14, 0, 0)), (.65, (10, 0, 6)), (1.2, Z)),
        right_arm=R((0, Z), (.4, (-150, 0, 34)), (.65, (-62, 0, 14)), (1.2, Z)), left_arm=R((0, Z), (.4, (-150, 0, -34)), (.65, (-62, 0, -14)), (1.2, Z)))
    add("laugh_soft", 2, False, head=R((0, Z), (.4, (-14, 6, 12)), (.6, (-8, 6, 12)), (.8, (-15, 4, 11)), (1, (-8, 4, 11)), (1.2, (-14, 4, 10)), (2, Z)),
        chest=R((0, Z), (.4, (-5, 0, 0)), (.6, (3, 0, 0)), (.8, (-4, 0, 0)), (1, (3, 0, 0)), (2, Z)),
        right_arm=R((0, Z), (.5, (-48, 0, -18)), (1.5, (-52, 0, -20)), (2, Z)), right_forearm=R((0, Z), (.5, (-105, 0, 0)), (1.5, (-105, 0, 0)), (2, Z)))
    add("laugh_mad", 1.6, True, torso=R(*wave(1.6, (16, 9, 7), 0, 16, (-10, 0, 0))), head=R(*wave(1.6, (22, 14, 24), 1, 16, (-18, 0, 0))),
        right_arm=R(*wave(1.6, (20, 0, 25), 0, 16, (-70, 0, 55))), left_arm=R(*wave(1.6, (20, 0, 25), 2.4, 16, (-70, 0, -55))),
        right_forearm=R(*wave(1.6, (35, 0, 0), 1, 16, (-85, 0, 0))), left_forearm=R(*wave(1.6, (35, 0, 0), 3, 16, (-85, 0, 0))))
    add("prepare", 1, False, torso=R((0, Z), (.6, (14, -16, 0)), (1, (-6, 12, 0))), head=R((0, Z), (.6, (16, 14, -18)), (1, (-4, -6, 0))),
        right_arm=R((0, Z), (.6, (22, 0, 48)), (1, (-105, 0, 8))), left_arm=R((0, Z), (.6, (-38, 0, -12)), (1, (30, 0, -36))))
    add("hurt", .5, False, torso=R((0, Z), (.1, (-18, 10, 6)), (.5, Z)), head=R((0, Z), (.08, (-24, -16, 12)), (.5, Z)), hips=P((0, Z), (.12, (0, -.6, 1.6)), (.5, Z)))
    add("recover", 1, False, torso=R((0, (26, 0, 10)), (.4, (18, -8, -8)), (.7, (-6, 0, 3)), (1, Z)), right_arm=R((0, (-30, 0, 70)), (.5, (-10, 0, 35)), (1, Z)), left_arm=R((0, (-10, 0, -55)), (.5, (-30, 0, -20)), (1, Z)))
    add("posture", 2.4, False, hips=P((0, Z), (.8, (1.4, -.8, 0)), (1.8, (1.4, -.8, 0)), (2.4, Z)), torso=R((0, Z), (.8, (8, 0, -10)), (1.8, (8, 0, -10)), (2.4, Z)), head=R((0, Z), (.9, (0, 20, 28)), (1.8, (6, 24, 32)), (2.4, Z)),
        right_arm=R((0, Z), (1, (-20, 0, 4)), (2.4, Z)), right_forearm=R((0, Z), (1, (-120, 0, 0)), (1.8, (-112, 0, 0)), (2.4, Z)))
    add("p2_idle", 1.8, True, torso=R(*wave(1.8, (6, 9, 5), 0, 12, (8, 0, 0))), head=R((0, Z), (.3, (4, 6, 38)), (.34, (4, 6, -26)), (.9, (10, -30, -20)), (.95, (-8, 34, 14)), (1.4, (-8, 30, 18)), (1.8, Z)),
        right_arm=R(*wave(1.8, (26, 10, 18), 0, 12, (-28, 0, 24))), left_arm=R(*wave(1.8, (18, 8, 14), 2, 12, (-18, 0, -18))), right_forearm=R(*wave(1.8, (30, 0, 0), 1, 12, (-60, 0, 0))), right_hand=R(*wave(1.8, (30, 80, 0), 1, 18)), left_hand=R(*wave(1.8, (30, 80, 0), 4, 18)))
    add("madness_dance", 3, False,
        hips=RP([(0, Z), (.5, (0, 35, 0)), (1, (0, -40, 0)), (1.5, (0, 120, 0)), (2.2, (0, 340, 0)), (2.5, (0, 360, 0)), (3, (0, 360, 0))], [(0, Z), (.5, (0, -2, 0)), (1, (0, 0, 0)), (1.5, (0, -2.5, 0)), (3, Z)]),
        torso=R((0, Z), (.5, (24, 0, -18)), (1, (-22, 0, 18)), (1.6, (16, 0, -10)), (2.5, (-30, 0, 0)), (3, Z)), head=R((0, Z), (.5, (-10, 20, 40)), (1, (18, -20, -40)), (2.5, (-34, 0, 14)), (3, Z)),
        right_arm=R((0, Z), (.5, (-160, 0, 40)), (1, (-20, 0, 110)), (1.6, (-95, -40, 0)), (2.5, (-170, 0, 20)), (3, Z)), left_arm=R((0, Z), (.5, (-20, 0, -110)), (1, (-160, 0, -40)), (1.6, (-95, 40, 0)), (2.5, (-170, 0, -20)), (3, Z)),
        right_leg=R((0, Z), (.5, (-35, 0, 6)), (1, (8, 0, 0)), (3, Z)), right_shin=R((0, Z), (.5, (60, 0, 0)), (1, Z), (3, Z)), left_leg=R((0, Z), (1, (-35, 0, -6)), (1.5, Z), (3, Z)), left_shin=R((0, Z), (1, (60, 0, 0)), (1.5, Z), (3, Z)))
    add("p3_idle", 2.4, True, hips=P(*wave(2.4, (1.6, .7, 0), 0, 12)), torso=R(*wave(2.4, (10, 14, 13), 0, 12, (22, 0, 0))), chest=R(*wave(2.4, (12, 6, 9), 2, 12)),
        head=R((0, (-20, 0, 40)), (.5, (-30, 20, 75)), (.56, (-10, -25, -50)), (1.3, (-24, -10, -35)), (1.38, (20, 30, 20)), (2.4, (-20, 0, 40))),
        right_arm=R(*wave(2.4, (18, 0, 16), 0, 12, (-14, 0, 40))), right_forearm=R(*wave(2.4, (40, 0, 0), 1, 12, (-100, 0, 0))), left_arm=R(*wave(2.4, (30, 0, 10), 3, 12, (24, 0, -22))), left_forearm=R((0, (-10, 0, 0)), (1.2, (-135, 0, 0)), (2.4, (-10, 0, 0))),
        right_hand=R(*wave(2.4, (45, 70, 30), 1, 18)), left_hand=R(*wave(2.4, (45, 70, 30), 4, 18)))
    add("false_fall", 2.2, False, hips=RP([(0, Z), (.5, (10, 0, 14)), (.8, (60, 0, 20)), (1.4, (64, 0, 20)), (1.6, (-18, 0, 0)), (2.2, Z)], [(0, Z), (.8, (0, -8, 0)), (1.4, (0, -8, 0)), (1.6, (0, 1, 0)), (2.2, Z)]),
        head=R((0, Z), (.8, (30, 0, 30)), (1.4, (-50, 0, 0)), (2.2, Z)), right_arm=R((0, Z), (.5, (-140, 0, 80)), (.8, (-95, 0, 20)), (1.4, (-95, 0, 20)), (1.6, (-170, 0, 30)), (2.2, Z)), left_arm=R((0, Z), (.5, (60, 0, -90)), (.8, (-95, 0, -20)), (1.6, (-170, 0, -30)), (2.2, Z)))
    add("rupture", 2, False, torso=R((0, Z), (.2, (-35, 30, 0)), (.3, (-35, 30, 0)), (.55, (40, -35, 14)), (.9, (-10, 40, -20)), (1.2, (45, 0, 0)), (1.45, (-40, 0, 0)), (2, Z)),
        head=R((0, Z), (.2, (-40, -40, 30)), (.55, (30, 45, -40)), (.9, (-20, -50, 50)), (1.45, (-45, 0, 0)), (2, Z)),
        right_arm=R((0, Z), (.2, (-175, 0, 60)), (.55, (-10, 0, 20)), (.9, (-110, -50, 0)), (1.45, (-150, 0, 75)), (2, Z)), left_arm=R((0, Z), (.2, (30, 0, -80)), (.55, (-150, 0, -20)), (.9, (-20, 40, -60)), (1.45, (-150, 0, -75)), (2, Z)))
    # entrada cinematografica: 11 s. Sentado/encorvado -> se quiebra -> se incorpora -> reverencia -> se presenta
    add("intro", 11, False,
        hips=RP([(0, Z), (11, Z)], [(0, (0, -5, 0)), (2, (0, -5, 0)), (3.6, (0, 0, 0)), (11, Z)]),
        right_leg=R((0, (-62, 8, 6)), (2, (-62, 8, 6)), (3.6, Z), (11, Z)), left_leg=R((0, (-62, -8, -6)), (2, (-62, -8, -6)), (3.6, Z), (11, Z)),
        right_shin=R((0, (100, 0, 0)), (2, (100, 0, 0)), (3.6, Z), (11, Z)), left_shin=R((0, (100, 0, 0)), (2, (100, 0, 0)), (3.6, Z), (11, Z)),
        torso=R((0, (46, 0, 0)), (2, (48, 0, 0)), (2.7, (30, 0, 8)), (3.6, (-14, 0, 0)), (4.4, (0, 0, 0)), (5.2, (38, 0, 0)), (6, (38, 0, 0)), (6.8, (-8, 0, 0)), (8, (6, -20, 0)), (9, (-6, 18, 0)), (10, (-16, 0, 0)), (11, Z)),
        head=R((0, (34, 0, 0)), (1.2, (34, 0, 0)), (1.3, (30, 0, 44)), (1.9, (30, 0, 44)), (2, (-4, 18, -52)), (2.7, (-8, -14, 30)), (3.6, (-24, 0, 0)), (4.4, (0, 0, 22)), (5.2, (-30, 0, 30)), (6, (-30, 0, 30)), (6.8, (-6, 0, 0)), (7.6, (0, 30, 36)), (8.6, (4, -28, -30)), (10, (-34, 0, 0)), (11, Z)),
        right_arm=R((0, (-30, 0, 4)), (2, (-30, 0, 4)), (3.6, (10, 0, 62)), (4.4, (-20, 0, 20)), (5.2, (-58, 0, -34)), (6, (-58, 0, -34)), (6.8, (-30, 0, 60)), (8, (-92, -10, 10)), (9, (-40, 0, 36)), (10, (-165, 0, 42)), (11, (0, 0, 4))),
        left_arm=R((0, (-30, 0, -4)), (2, (-30, 0, -4)), (3.6, (10, 0, -62)), (4.4, (-20, 0, -20)), (5.2, (40, 0, -45)), (6, (40, 0, -45)), (6.8, (-30, 0, -60)), (8, (-24, 0, -40)), (9, (-88, 10, -8)), (10, (-165, 0, -42)), (11, (0, 0, -4))),
        right_forearm=R((0, (-80, 0, 0)), (2, (-80, 0, 0)), (3.6, (-8, 0, 0)), (5.2, (-100, 0, 0)), (6, (-100, 0, 0)), (6.8, (-20, 0, 0)), (8, (-10, 0, 0)), (9, (-90, 0, 0)), (10, (-25, 0, 0)), (11, Z)),
        left_forearm=R((0, (-80, 0, 0)), (2, (-80, 0, 0)), (3.6, (-8, 0, 0)), (5.2, (-10, 0, 0)), (6.8, (-20, 0, 0)), (8, (-85, 0, 0)), (9, (-8, 0, 0)), (10, (-25, 0, 0)), (11, Z)),
        right_hand=R((0, Z), (7.6, Z), (8, (40, 60, 0)), (8.5, (-30, -60, 0)), (9, (30, 40, 0)), (11, Z)))
    add("transform", 9, False,
        hips=RP([(0, Z), (3, (0, 12, 0)), (4, (0, -18, 0)), (5.5, (20, 10, 14)), (7, (48, 0, -10)), (9, (80, 0, 0))], [(0, Z), (2, (0, -1, 0)), (3, (0, 1.5, 0)), (5.5, (0, -4, 0)), (7, (0, -7, 0)), (9, (0, -6, 0))]),
        torso=R((0, Z), (.8, (24, 0, 0)), (1.6, (32, 8, 12)), (2.4, (-30, 0, -10)), (3.2, (34, 22, 0)), (4, (-44, -20, 14)), (4.8, (20, 30, -26)), (5.6, (52, -18, 22)), (6.5, (-38, 0, 0)), (7.5, (30, 0, 0)), (9, (18, 0, 0))),
        chest=R((0, Z), (2.4, (-22, 16, 0)), (3.2, (20, -20, 14)), (4.8, (-28, 0, -20)), (6.5, (-30, 0, 0)), (9, (14, 0, 0))),
        head=R((0, Z), (.8, (26, 0, 16)), (1.6, (20, 0, -44)), (1.7, (20, 0, 48)), (2.4, (-48, 20, 0)), (3.2, (28, -44, 34)), (4, (-52, 40, -46)), (4.8, (10, -55, 60)), (5.6, (35, 40, -60)), (6.5, (-62, 0, 0)), (9, (-80, 0, 0))),
        right_arm=R((0, Z), (1.6, (-50, 0, -30)), (2.4, (30, 0, 95)), (3.2, (-120, -30, 20)), (4, (40, 0, 130)), (4.8, (-170, 20, 30)), (5.6, (-40, 0, 110)), (6.5, (-130, 0, 85)), (7.5, (-80, 0, 40)), (9, (-105, 0, 36))),
        left_arm=R((0, Z), (1.6, (-50, 0, 30)), (2.4, (-60, 0, -60)), (3.2, (35, 0, -120)), (4, (-150, 30, -20)), (4.8, (30, 0, -130)), (5.6, (-160, 0, -30)), (6.5, (-130, 0, -85)), (7.5, (-80, 0, -40)), (9, (-105, 0, -36))),
        right_forearm=R((0, Z), (1.6, (-120, 0, 0)), (2.4, (25, 0, 0)), (3.2, (-135, 0, 0)), (4, (30, 0, 0)), (4.8, (-110, 0, 0)), (6.5, (20, 0, 0)), (9, (-30, 0, 0))),
        left_forearm=R((0, Z), (1.6, (-120, 0, 0)), (2.4, (-10, 0, 0)), (3.2, (30, 0, 0)), (4, (-130, 0, 0)), (4.8, (25, 0, 0)), (6.5, (20, 0, 0)), (9, (-30, 0, 0))),
        right_leg=R((0, Z), (3.2, (-20, 0, 18)), (4.8, (15, 0, 6)), (7, (-85, 0, 34)), (9, (-105, 0, 48))), left_leg=R((0, Z), (3.2, (12, 0, -6)), (4.8, (-30, 0, -20)), (7, (-85, 0, -34)), (9, (-105, 0, -48))),
        right_shin=R((0, Z), (3.2, (40, 0, 0)), (7, (110, 0, 0)), (9, (125, 0, 0))), left_shin=R((0, Z), (4.8, (55, 0, 0)), (7, (110, 0, 0)), (9, (125, 0, 0))))
    first = {bn: {c: [ks[0], (1, ks[0][1])] for c, ks in ch.items()} for bn, ch in a["intro"][2].items()}
    a["intro_pose"] = (1, True, first)
    a["down"] = (1, "hold", {"torso": R((0, Z), (1, (40, 0, 8))), "head": R((0, Z), (1, (34, 0, 16)))})
    return a

LEGS = ("leg_fr", "leg_fl", "leg_br", "leg_bl")
def spider_anims():
    a = {}
    def add(n, L, loop, b): a[n] = (L, loop, b)
    sx = dict(leg_fr=1, leg_fl=-1, leg_br=1, leg_bl=-1)
    def legs(f): return {k: v for n in LEGS for k, v in f(n, sx[n]).items()}
    add("idle", 3, True, {"body": P(*wave(3, (0, 1.4, 0), 0, 12)), "abdomen": R(*wave(3, (4, 3, 0), 1, 12)), "head": R((0, Z), (.8, (6, 22, 30)), (.9, (-8, -20, -26)), (2, (0, -10, -12)), (3, Z)),
        "right_arm": R(*wave(3, (8, 0, 5), 0, 12)), "left_arm": R(*wave(3, (8, 0, 5), 2.5, 12)), **legs(lambda n, s: {n + "_up": R(*wave(3, (0, 0, 3 * s), LEGS.index(n), 12))})})
    def gait(n, L, sw, lift, lean):
        def f(nm, s):
            ph = 0 if nm in ("leg_fr", "leg_bl") else math.pi
            return {nm: R(*wave(L, (0, sw * s, 0), ph, 12)), nm + "_up": R(*[(t, (0, 0, s * max(0, v[0]))) for t, v in wave(L, (lift, 0, 0), ph + math.pi / 2, 12)])}
        add(n, L, True, {"body": RP(wave(L, (3, 0, 4), 0, 12, (lean, 0, 0)), wave(L, (0, 1.5, 0), 0, 12)), "head": R(*wave(L, (8, 10, 14), 1, 12, (-lean, 0, 0))),
                         "right_arm": R(*wave(L, (30, 0, 0), 0, 12)), "left_arm": R(*wave(L, (30, 0, 0), math.pi, 12)), **legs(f)})
    gait("walk", 1, 22, 26, 4); gait("charge", .45, 32, 34, 16); gait("climb", .8, 24, 40, -8)
    add("reveal", 5, False, {"body": RP([(0, (38, 0, 0)), (1.4, (38, 0, 0)), (2.4, (-24, 0, 0)), (3.2, (-30, 0, 0)), (4.2, (8, 0, 0)), (5, Z)], [(0, (0, -15, 0)), (1.2, (0, -15, 0)), (2.4, (0, 8, 0)), (3.4, (0, 6, 0)), (4.2, (0, -3, 0)), (5, Z)]),
        "head": R((0, (60, 0, 0)), (1.6, (55, 0, 0)), (1.7, (20, 0, 60)), (2.4, (-30, 0, 0)), (2.8, (-34, 30, 40)), (3.2, (-34, -30, -40)), (3.6, (-30, 15, 20)), (5, Z)),
        "right_arm": R((0, (30, 0, -20)), (1.4, (30, 0, -20)), (2.4, (-120, 0, 60)), (3.4, (-130, 0, 70)), (4.2, (10, 0, 0)), (5, Z)), "left_arm": R((0, (30, 0, 20)), (1.4, (30, 0, 20)), (2.4, (-120, 0, -60)), (3.4, (-130, 0, -70)), (4.2, (10, 0, 0)), (5, Z)),
        **legs(lambda n, s: {n + "_up": R((0, (0, 0, -55 * s)), (.6 + LEGS.index(n) * .25, (0, 0, -55 * s)), (1.3 + LEGS.index(n) * .25, (0, 0, 22 * s)), (2.6, (0, 0, 8 * s)), (5, Z)),
                             n + "_low": R((0, (0, 0, 80 * s)), (.6 + LEGS.index(n) * .25, (0, 0, 80 * s)), (1.6 + LEGS.index(n) * .25, (0, 0, -16 * s)), (5, Z))})})
    add("charge_windup", 1, False, {"body": RP([(0, Z), (.8, (-18, 0, 0)), (1, (14, 0, 0))], [(0, Z), (.8, (0, -5, 5)), (1, (0, -2, -4))]), "head": R((0, Z), (.8, (20, 0, 34)), (1, (-14, 0, 0))),
        "right_arm": R((0, Z), (.8, (45, 0, 30)), (1, (-80, 0, 10))), "left_arm": R((0, Z), (.8, (45, 0, -30)), (1, (-80, 0, -10)))})
    add("leap", 1.6, False, {"body": RP([(0, Z), (.4, (20, 0, 0)), (.7, (-34, 0, 0)), (1.2, (30, 0, 0)), (1.6, Z)], [(0, Z), (.4, (0, -9, 0)), (.8, (0, 8, 0)), (1.3, (0, -5, 0)), (1.6, Z)]),
        "right_arm": R((0, Z), (.7, (-150, 0, 40)), (1.2, (-55, 0, 8)), (1.6, Z)), "left_arm": R((0, Z), (.7, (-150, 0, -40)), (1.2, (-55, 0, -8)), (1.6, Z)),
        **legs(lambda n, s: {n + "_up": R((0, Z), (.4, (0, 0, 20 * s)), (.8, (0, 0, -40 * s)), (1.2, (0, 0, 18 * s)), (1.6, Z)), n + "_low": R((0, Z), (.4, (0, 0, -20 * s)), (.8, (0, 0, 55 * s)), (1.3, (0, 0, -10 * s)), (1.6, Z))})})
    add("descend", 1.2, False, {"body": R((0, (50, 0, 0)), (.7, (60, 0, 0)), (1.2, Z)), "head": R((0, (-45, 0, 0)), (1.2, Z)), "right_arm": R((0, (-160, 0, 20)), (.7, (-40, 0, 0)), (1.2, Z)), "left_arm": R((0, (-160, 0, -20)), (.7, (-40, 0, 0)), (1.2, Z))})
    add("net", 2, False, {"body": R((0, Z), (.6, (-28, 0, 0)), (1.4, (-28, 0, 0)), (2, Z)), "head": R((0, Z), (.6, (-30, 0, 20)), (1, (-30, 0, -20)), (1.4, (-30, 0, 20)), (2, Z)),
        "right_arm": R((0, Z), (.6, (-110, -40, 60)), (1.4, (-100, 30, 20)), (2, Z)), "left_arm": R((0, Z), (.6, (-110, 40, -60)), (1.4, (-100, -30, -20)), (2, Z))})
    add("hurt", .5, False, {"body": R((0, Z), (.1, (-12, 8, 9)), (.5, Z)), "head": R((0, Z), (.1, (-30, -22, 24)), (.5, Z))})
    add("down", 3, "hold", {"body": RP([(0, Z), (.8, (-14, 0, 10)), (2.2, (18, 0, -6)), (3, (16, 0, -4))], [(0, Z), (2.2, (0, -12, 0)), (3, (0, -12, 0))]), "head": R((0, Z), (1, (-40, 0, 30)), (2.4, (44, 0, 14)), (3, (40, 0, 12))),
        "right_arm": R((0, Z), (2.4, (15, 0, 14)), (3, (15, 0, 14))), "left_arm": R((0, Z), (2.4, (15, 0, -14)), (3, (15, 0, -14))), **legs(lambda n, s: {n + "_up": R((0, Z), (2.2, (0, 0, -38 * s)), (3, (0, 0, -36 * s))), n + "_low": R((0, Z), (2.2, (0, 0, 40 * s)), (3, (0, 0, 38 * s)))})})
    a["command"] = a["net"]
    a["point"] = (1.2, False, {"right_arm": R((0, Z), (.4, (-105, -10, 10)), (.9, (-100, -10, 10)), (1.2, Z)), "head": R((0, Z), (.4, (6, 14, 18)), (1.2, Z))})
    return a

def hand_anims(model):
    a = {}
    fingers = [f"finger{i}_{j}" for i in range(1, 5) for j in range(1, 4)]
    def curl(L, seq, spread=0, stagger=0):
        """seq: [(t, grados)]; stagger retrasa dedo a dedo."""
        out = {}
        for i in range(1, 5):
            for j in range(1, 4):
                d = stagger * (i - 1)
                out[f"finger{i}_{j}"] = R(*[(round(min(L, t + (d if 0 < t < L else 0)), 3), (v * (1, 1.1, .9)[j - 1], (i - 2.5) * spread if j == 1 else 0, 0)) for t, v in seq])
        out["thumb_1"] = R(*[(t, (v * .5, -v * .35, 0)) for t, v in seq]); out["thumb_2"] = R(*[(t, (v * .7, 0, 0)) for t, v in seq])
        return out
    def arm(L, amp, ph=0, n=8): return {f"arm_{i}": R(*wave(L, (amp, amp, 0), ph + i * 1.1, n)) for i in range(1, 6)}
    def add(n, L, loop, fing, amp, ph=0, **b): a[n] = (L, loop, {**fing, **arm(L, amp, ph), **b})
    def idle(n, L, ph, base, amp):
        f = {nm: R(*wave(L, (amp, 0, 0), ph + int(nm[6]) * .8 + int(nm[8]) * .4, 8, (base, 0, 0))) for nm in fingers}
        f["thumb_1"] = R(*wave(L, (8, 6, 0), ph)); f["thumb_2"] = R(*wave(L, (12, 0, 0), ph + 1))
        add(n, L, True, f, 7, ph, palm=R(*wave(L, (5, 4, 7), ph)), root=P(*wave(L, (.6, 1.8, 0), ph)))
    idle("idle", 3.2, 0, 14, 9); idle("idle_alt", 2.3, 2.1, 30, 20); idle("orbit", 1.6, 1, 8, 14)
    add("appear", 1.2, False, curl(1.2, [(0, 85), (.5, 70), (.9, -18), (1.2, 12)], 5, .06), 30, 0, root=RP([(0, (0, 0, 140)), (1.2, Z)], [(0, (0, 0, 14)), (.8, (0, 0, -3)), (1.2, Z)]))
    add("approach", 1, True, curl(1, [(0, -6), (.5, 10), (1, -6)], 7), 16)
    add("retreat", .9, False, curl(.9, [(0, 0), (.3, 55), (.9, 20)]), 18, root=P((0, Z), (.35, (0, 3, 6)), (.9, Z)))
    add("grab", 1, False, curl(1, [(0, 10), (.3, -24), (.5, 72), (1, 70)], 8, .03), 8)
    add("hold", 1, True, curl(1, [(0, 70), (.5, 78), (1, 70)]), 5)
    add("release", .7, False, curl(.7, [(0, 70), (.25, -20), (.7, 12)], 9, .05), 10)
    f = curl(1.2, [(0, 10), (.35, 80), (1, 80), (1.2, 10)]);
    for j in (1, 2, 3): f[f"finger2_{j}"] = R((0, (10, 0, 0)), (.35, (-8, 0, 0)), (1, (-4, 0, 0)), (1.2, (10, 0, 0)))
    add("point", 1.2, False, f, 6)
    add("threat", 1.6, False, curl(1.6, [(0, 12), (.4, -26), (.7, 40), (.9, -14), (1.1, 45), (1.6, 12)], 12, .08), 26, palm=R((0, Z), (.4, (-30, 0, 24)), (1, (-20, 0, -24)), (1.6, Z)))
    add("turn", 1, False, curl(1, [(0, 12), (.5, 40), (1, 12)]), 10, palm=R((0, Z), (.5, (0, 0, 180)), (1, (0, 0, 360))))
    add("hit", .45, False, curl(.45, [(0, 10), (.1, 66), (.45, 14)], 14), 40, root=P((0, Z), (.1, (2, 1, 7)), (.45, Z)))
    add("interrupted", 2, "hold", curl(2, [(0, 70), (.3, -34), (.8, 40), (1.2, 62), (2, 58)], 16, .1), 34, palm=R((0, Z), (.2, (50, 0, 40)), (.6, (-30, 0, -50)), (1.2, (62, 0, 20)), (2, (58, 0, 16))), root=P((0, Z), (.2, (0, 4, 8)), (1.2, (0, -9, 3)), (2, (0, -10, 2))))
    add("recover", 1.2, False, curl(1.2, [(0, 58), (.4, 82), (.8, -22), (1.2, 14)], 6, .08), 18, palm=R((0, (58, 0, 16)), (.7, (-14, 0, -8)), (1.2, Z)), root=P((0, (0, -10, 2)), (.9, (0, 2, 0)), (1.2, Z)))
    add("windup_side", .9, False, curl(.9, [(0, 12), (.6, -20), (.9, -10)], 10), 20, palm=R((0, Z), (.9, (0, 55, 86))), root=P((0, Z), (.9, (8, 0, 5))))
    add("sweep", .6, False, curl(.6, [(0, -10), (.3, 34), (.6, 20)], 4), 34, palm=R((0, (0, 55, 86)), (.3, (0, -40, 86)), (.6, (0, -55, 70))), root=P((0, (8, 0, 5)), (.3, (-6, 0, -5)), (.6, (-10, 0, 0))))
    add("windup_down", 1, False, curl(1, [(0, 12), (.7, 84), (1, 88)]), 12, palm=R((0, Z), (.8, (-60, 0, 0)), (1, (-68, 0, 0))), root=P((0, Z), (1, (0, 8, 5))))
    add("slam", .6, False, curl(.6, [(0, 88), (.2, 88), (.35, 62), (.6, 70)]), 26, palm=R((0, (-68, 0, 0)), (.2, (78, 0, 0)), (.6, (70, 0, 0))), root=P((0, (0, 8, 5)), (.2, (0, -7, -4)), (.6, (0, -5, -2))))
    add("windup_front", .8, False, curl(.8, [(0, 12), (.8, 46)], 6), 24, root=P((0, Z), (.8, (0, 0, 11))), palm=R((0, Z), (.8, (-36, 0, 0))))
    add("thrust", .5, False, curl(.5, [(0, 46), (.15, -24), (.5, -10)], 14), 8, root=P((0, (0, 0, 11)), (.18, (0, 0, -10)), (.5, (0, 0, -6))))
    add("push", .7, False, curl(.7, [(0, 20), (.2, -30), (.7, -8)], 12), 8, palm=R((0, Z), (.2, (-74, 0, 0)), (.7, (-60, 0, 0))), root=P((0, (0, 0, 8)), (.25, (0, 0, -11)), (.7, Z)))
    add("cross", .7, False, curl(.7, [(0, -10), (.35, 60), (.7, 34)], 3), 30, palm=R((0, (0, 40, -70)), (.35, (0, -35, -20)), (.7, (0, -45, 0))))
    add("chase", .7, True, curl(.7, [(0, -16), (.35, 46), (.7, -16)], 8, .07), 24)
    add("ambush", 1.3, False, curl(1.3, [(0, 90), (.8, 90), (1, -28), (1.3, 30)], 12), 22, root=P((0, (0, -14, 6)), (.8, (0, -12, 5)), (1.05, (0, 3, -6)), (1.3, Z)))
    add("encircle", 1.4, True, curl(1.4, [(0, 30), (.7, 52), (1.4, 30)], 9, .09), 20, palm=R((0, (0, 0, 70)), (.7, (0, 14, 90)), (1.4, (0, 0, 70))))
    add("crush", 1.4, False, curl(1.4, [(0, 0), (.7, -26), (.95, 92), (1.4, 80)], 12), 16, palm=R((0, Z), (.7, (-50, 0, 0)), (.95, (40, 0, 0)), (1.4, (30, 0, 0))), root=P((0, Z), (.7, (0, 10, 0)), (.95, (0, -8, 0)), (1.4, (0, -6, 0))))
    add("frenzy", .9, True, curl(.9, [(0, -20), (.22, 76), (.45, -6), (.68, 58), (.9, -20)], 14, .09), 46, palm=R(*wave(.9, (44, 36, 62), 0, 8)), root=P(*wave(.9, (4, 4, 2), 2, 8)))
    return a

# ---------------------------------------------------------------- salida
def num(v): return round(v, 3)
def write_geo(m):
    bones = []
    for b in m.bones:
        j = {"name": b["name"], "pivot": b["pivot"]}
        if b["parent"]: j["parent"] = b["parent"]
        if b["rot"]: j["rotation"] = b["rot"]
        if b["cubes"]: j["cubes"] = [dict({"origin": [num(v) for v in c["origin"]], "size": [num(v) for v in c["size"]], "uv": {f: {"uv": u, "uv_size": s} for f, (u, s) in c["uv"].items()}}, **({"inflate": c["inflate"]} if c["inflate"] else {})) for c in b["cubes"]]
        bones.append(j)
    dump(f"{A}/geckolib/models/entity/{m.name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + m.name, "texture_width": m.tw, "texture_height": m.th, "visible_bounds_width": 12, "visible_bounds_height": 8, "visible_bounds_offset": [0, 2, 0]}, "bones": bones}]})

def dump(p, j):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(j, open(p, "w"), separators=(",", ":"))

def write_anims(m, anims):
    out = {}
    names = {b["name"] for b in m.bones}
    for n, (L, loop, bones) in anims.items():
        jb = {}
        for bn, ch in bones.items():
            assert bn in names, (m.name, n, bn)
            jb[bn] = {c: {f"{t:g}": {"post": list(v), "lerp_mode": "catmullrom"} for t, v in ks} for c, ks in ch.items()}
            for ks in ch.values(): assert all(0 <= t <= L + 1e-6 for t, _ in ks) and [t for t, _ in ks] == sorted(t for t, _ in ks), (m.name, n, bn)
        out[n] = {"animation_length": L, "bones": jb}
        if loop: out[n]["loop"] = True if loop is True else "hold_on_last_frame"
    dump(f"{A}/geckolib/animations/entity/{m.name}.animation.json", {"format_version": "1.8.0", "animations": out})

def uid(*k): return str(uuid.uuid5(uuid.NAMESPACE_URL, "/".join(map(str, k))))
def write_bb(m, anims, tex):
    buf = io.BytesIO(); tex.save(buf, "PNG"); elements = []; groups = {}; top = []
    for b in m.bones:
        px, py, pz = b["pivot"]; r = b["rot"] or [0, 0, 0]
        g = {"name": b["name"], "uuid": uid(m.name, b["name"]), "origin": [-px, py, pz], "rotation": [-r[0], -r[1], r[2]], "isOpen": True, "children": []}
        groups[b["name"]] = g; (groups[b["parent"]]["children"] if b["parent"] else top).append(g)
        for i, c in enumerate(b["cubes"]):
            (x, y, z), (w, h, d) = c["origin"], c["size"]; e = uid(m.name, b["name"], i)
            faces = {}
            for f, (u, s) in c["uv"].items():
                faces[f] = {"uv": [u[0], u[1], u[0] + s[0], u[1] + s[1]] if f not in ("up", "down") else [u[0] + s[0], u[1] + s[1], u[0], u[1]], "texture": 0}
            elements.append({"name": b["name"], "uuid": e, "type": "cube", "from": [-(x + w), y, z], "to": [-x, y + h, z + d], "origin": [-px, py, pz], "inflate": c["inflate"], "box_uv": False, "faces": faces})
            g["children"].append(e)
    ja = []
    for n, (L, loop, bones) in anims.items():
        an = {}
        for bn, ch in bones.items():
            an[uid(m.name, bn)] = {"name": bn, "type": "bone", "keyframes": [{"channel": c, "time": t, "uuid": uid(m.name, n, bn, c, k), "interpolation": "catmullrom", "data_points": [{"x": v[0], "y": v[1], "z": v[2]}]} for c, ks in ch.items() for k, (t, v) in enumerate(ks)]}
        ja.append({"name": n, "uuid": uid(m.name, "anim", n), "length": L, "loop": "loop" if loop is True else ("hold" if loop else "once"), "snapping": 20, "animators": an})
    dump(f"{HERE}/blockbench/{m.name}.bbmodel", {"meta": {"format_version": "4.10", "model_format": "bedrock", "box_uv": False}, "name": m.name, "model_identifier": m.name,
        "resolution": {"width": m.tw, "height": m.th}, "elements": elements, "outliner": top, "textures": [{"name": m.name + ".png", "id": "0", "uuid": uid(m.name, "tex"), "uv_width": m.tw, "uv_height": m.th, "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}], "animations": ja})

def build():
    s, at = skin(), atlas()
    h, sp, hd = human(), spider(), hand()
    return [(h, human_anims(), s), (sp, spider_anims(), at), (hd, hand_anims(hd), at)]

if __name__ == "__main__":
    for m, an, tex in build():
        os.makedirs(f"{A}/textures/entity", exist_ok=True); tex.save(f"{A}/textures/entity/{m.name}.png")
        write_geo(m); write_anims(m, an); write_bb(m, an, tex); print(m.name, len(m.bones), "huesos,", len(an), "animaciones")
