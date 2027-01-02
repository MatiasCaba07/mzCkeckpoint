#!/usr/bin/env python3
"""Mabeast visual redesign (v8): writes MabeastLayout.java (cube geometry + UV + static part rotations) and the 3 textures (2 px per unit).
SUPERSEDES the model/texture part of gen_mabeasts.py (do NOT re-run that one: it would overwrite these; it also owns sounds/lang, which are untouched).
Run from the project root. Conventions: y down, ground y=24, front = -z. Part offsets are RELATIVE to the parent's pivot (inside the parent's rotated frame);
P(...) takes absolute pivots (valid under unrotated parents) and converts them. Cube sizes are multiples of 0.5 (= whole pixels at 2 px/unit)."""
import math, os, numpy as np
from PIL import Image
S = 2; W = 64
J = "src/main/java/com/mzcheckpoint/mabeast"; A = "src/main/resources/assets/mzcheckpoint/textures/entity"
ABS = {}
def P(name, parent, p, cubes, rot=(0, 0, 0)):
    ab = ABS.get(parent, (0, 0, 0)); ABS[name] = p
    return (name, parent, tuple(p[i] - ab[i] for i in range(3)), rot, cubes)
def R(name, parent, rel, cubes, rot=(0, 0, 0)): return (name, parent, rel, rot, cubes)
def leg(n, x, y, z, upper, lower, paw=True):
    return P(n, "", (x, y, z), upper)
M = {}
# ------------------------------------------------------------------ WOLGARM (long-legged, maned, ram-horned stalker; ~1 block tall without horns)
ABS.clear()
def wleg(n, x, z, up_w, ):
    s = 1 if x > 0 else -1
    up = [("fur", -up_w / 2, 0, -up_w / 2, up_w, 5, up_w)]
    low = [("leg", -1, 0, -1, 2, 3.5, 2), ("paw", -1.5, 3, -2.5, 3, 2, 3.5), ("claw", -1.5, 4.5, -3, 3, .5, .5)]
    return [P(n, "", (x, 14, z), up), R(n + "_low", n, (0, 5, 0 if up_w == 3.5 else .5), low)]
W_ = [P("body", "", (0, 12, 0), [("fur", -3.5, -2.5, -6.5, 7, 6, 6), ("fur", -2.5, -1.5, -.5, 5, 5, 4.5), ("fur", -3, -2, 3.5, 6, 5.5, 3.5), ("fur", -2.5, -2.5, -9, 5, 5.5, 3),
        ("spike", -.5, -3.5, -4.5, 1, 1, 1.5), ("spike", -.5, -2.5, -1.5, 1, 1, 1.5), ("spike", -.5, -2.5, 1.5, 1, 1, 1.5)]),
      P("mane", "body", (0, 11, -4), [("mane", -4, -2.5, -2.5, 8, 4, 5), ("mane", -3.5, 2, -4, 7, 4.5, 3.5), ("mane", -4.5, -.5, -1.5, 1, 4, 3), ("mane", 3.5, -.5, -1.5, 1, 4, 3)]),
      P("head", "body", (0, 11.5, -9), [("skull", -3, -3, -5, 6, 5.5, 5), ("brow", -3, -3.5, -5.5, 6, 1, 2.5), ("snout", -1.5, 0, -9.5, 3, 2.5, 4.5), ("nose", -1, -.5, -10, 2, 1, .5),
        ("fang", -1.5, 2.5, -8.5, .5, 1, .5), ("fang", 1, 2.5, -8.5, .5, 1, .5), ("cheek", -3.5, -.5, -3.5, .5, 3.5, 3.5), ("cheek", 3, -.5, -3.5, .5, 3.5, 3.5)]),
      R("jaw", "head", (0, 2.5, -5), [("jaw", -1.25, 0, -4.5, 2.5, 1, 4.5), ("fang", -1, -1, -4, .5, 1, .5), ("fang", .5, -1, -4, .5, 1, .5), ("tongue", -.75, -.5, -3.5, 1.5, .5, 3)]),
      R("ear_r", "head", (-2, -3, -1.5), [("ear", -1, -3.5, -.5, 2, 3.5, 1)]), R("ear_l", "head", (2, -3, -1.5), [("ear", -1, -3.5, -.5, 2, 3.5, 1)]),
      R("horn", "head", (0, -3, -2.5), []),
      R("horn_r", "horn", (-1.8, 0, 0), [("horn", -1, -3, -1, 2, 3, 2)], (-.35, 0, -.3)), R("horn_r2", "horn_r", (0, -3, 0), [("horn", -.75, -3, -.75, 1.5, 3, 1.5)], (-.6, 0, 0)),
      R("horn_r3", "horn_r2", (0, -3, 0), [("horntip", -.5, -3, -.5, 1, 3, 1)], (-.7, 0, 0)),
      R("horn_l", "horn", (1.8, 0, 0), [("horn", -1, -3, -1, 2, 3, 2)], (-.35, 0, .3)), R("horn_l2", "horn_l", (0, -3, 0), [("horn", -.75, -3, -.75, 1.5, 3, 1.5)], (-.6, 0, 0)),
      R("horn_l3", "horn_l2", (0, -3, 0), [("horntip", -.5, -3, -.5, 1, 3, 1)], (-.7, 0, 0)),
      R("tail", "body", (0, -.5, 6.5), [("tail", -1, -1, 0, 2, 2, 4.5)]), R("tail_2", "tail", (0, 0, 4.5), [("tail", -.75, -.75, 0, 1.5, 1.5, 5)], (-.4, 0, 0)),
      R("tail_3", "tail_2", (0, 0, 5), [("mane", -1.5, -1.5, 0, 3, 3.5, 4), ("mane", -1, -1, 4, 2, 2, 1.5)], (-.5, 0, 0))]
for n, x, z, w in (("leg_fl", -2.5, -4.5, 3.5), ("leg_fr", 2.5, -4.5, 3.5), ("leg_bl", -2.5, 4.5, 4), ("leg_br", 2.5, 4.5, 4)): W_ += wleg(n, x, z, w)
M["wolgarm"] = W_
# ------------------------------------------------------------------ BLACK-WINGED RAT (tiny body, huge feathered wings that sweep up, long pink tail)
ABS.clear()
def wing(s, n):
    x = lambda a, b: (a if s < 0 else -a - b) if False else None
    sg = -1 if s < 0 else 1
    def bx(start, length): return -start - length if sg < 0 else start     # box x so it extends outward from the pivot
    inner = [("wingarm", bx(0, 4), -.5, -1.5, 4, 1, 3), ("feather", bx(0, 4), -.25, 1.5, 4, .5, 2.5)]
    outer = [("wingarm", bx(0, 4.5), -.5, -1.5, 4.5, 1, 2.5), ("feather", bx(0, 1.5), -.25, 1, 1.5, .5, 3), ("feather", bx(1.5, 1.5), -.25, 1, 1.5, .5, 4.5), ("feather", bx(3, 1.5), -.25, 1, 1.5, .5, 3.5)]
    return [R(n, "body", (sg * 1.5, -1.5, -.5), inner), R(n + "_2", n, (sg * 4, 0, 0), outer, (0, 0, -sg * .45))]
Rt = [P("body", "", (0, 19.5, 0), [("rfur", -2, -1.75, -3.5, 4, 3.5, 6.5), ("rfur", -2.5, -1.5, 2.5, 5, 3, 2.5), ("rback", -2, -2.25, -2.5, 4, .5, 4.5)]),
      P("head", "body", (0, 19.2, -3.5), [("rskull", -1.5, -1.5, -2.5, 3, 3, 2.5), ("rsnout", -1, -.5, -4.5, 2, 1.5, 2), ("rnose", -.5, -.5, -5, 1, 1, .5), ("tooth", -.5, 1, -4.5, .5, 1, .5), ("tooth", 0, 1, -4.5, .5, 1, .5),
        ("whisker", -3.5, .5, -4, 2, .5, .5), ("whisker", 1.5, .5, -4, 2, .5, .5)]),
      R("ear_r", "head", (-1.5, -1.5, -1.5), [("rear", -1.5, -2.5, -.5, 3, 2.5, 1)]), R("ear_l", "head", (1.5, -1.5, -1.5), [("rear", -1.5, -2.5, -.5, 3, 2.5, 1)]),
      R("tail", "body", (0, .5, 3.5), [("rtail", -.5, -.5, 0, 1, 1, 5)]), R("tail_2", "tail", (0, 0, 5), [("rtail", -.5, -.5, 0, 1, 1, 4.5)], (.35, 0, 0)), R("tail_3", "tail_2", (0, 0, 4.5), [("rtail", -.5, -.5, 0, 1, 1, 3.5)], (.5, 0, 0))]
Rt += wing(-1, "wing_r") + wing(1, "wing_l")
for n, x, z, up, h in (("leg_fr", -1.25, -2.2, 1, 2.5), ("leg_fl", 1.25, -2.2, 1, 2.5), ("leg_br", -1.5, 2.5, 1.5, 2.5), ("leg_bl", 1.5, 2.5, 1.5, 2.5)):
    Rt.append(R(n, "body", (x, 1, z), [("rleg", -up / 2, 0, -up / 2, up, h, up), ("rpaw", -up / 2 - .5, h - .5, -up / 2 - 1, up + 1, 1, up + 1.5), ("claw", -up / 2 - .5, h + .5, -up / 2 - 1.5, up + 1, .5, .5)]))
M["black_winged_rat"] = Rt
# ------------------------------------------------------------------ WAGPIG (stone-plated boar: wide, low, heavy; tusks, bristle crest)
ABS.clear()
def pleg(n, x, z):
    o = -1 if x < 0 else 1
    return [P(n, "", (x, 18, z), [("rockleg", -2, 0, -2, 4, 3.5, 4), ("plate", -2.5 if o < 0 else 2, 0, -1.5, .5, 2.5, 3)]),
            R(n + "_low", n, (0, 3.5, 0), [("rockleg", -1.5, 0, -1.5, 3, 2, 3), ("hoof", -2, 1.5, -2, 4, 1, 4)])]
Wg = [P("body", "", (0, 14, 0), [("rock", -4.75, -5, -7.5, 9.5, 9.5, 8), ("rock", -4.25, -4.5, .5, 8.5, 9, 7.5), ("plate", -4, -6.5, -6.5, 3.5, 1.5, 4.5), ("plate", .5, -6.5, -6.5, 3.5, 1.5, 4.5),
        ("plate", -3.5, -6, .5, 3, 1, 4), ("plate", .5, -6, .5, 3, 1, 4), ("plate", -5.75, -3.5, -6, 1, 5, 5), ("plate", 4.75, -3.5, -6, 1, 5, 5), ("plate", -4.75, -3, 1, .5, 4.5, 5), ("plate", 4.25, -3, 1, .5, 4.5, 5)]),
      R("mane", "body", (0, -5, 0), [("bristle", -.5, -3, -6.5, 1, 3, 1.5), ("bristle", -.5, -3.5, -4, 1, 3.5, 1.5), ("bristle", -.5, -3.5, -1.5, 1, 3.5, 1.5), ("bristle", -.5, -3, 1, 1, 3, 1.5),
        ("bristle", -.5, -2.5, 3.5, 1, 2.5, 1.5), ("bristle", -.5, -2, 6, 1, 2, 1.5)]),
      P("head", "body", (0, 13.5, -8), [("rockhead", -3.5, -3.5, -5.5, 7, 7, 5.5), ("plate", -3.5, -4.5, -5.5, 7, 1.5, 3.5), ("snout", -2, 0, -9, 4, 3.5, 3.5), ("nose", -2.5, .5, -9.5, 5, 2.5, .5),
        ("tusk", -3, 2, -9, 1, 1, 3), ("tusk", -3, 0, -9, 1, 2, 1), ("tusk", 2, 2, -9, 1, 1, 3), ("tusk", 2, 0, -9, 1, 2, 1), ("fluff", -4, 1, -5, .5, 3, 4), ("fluff", 3.5, 1, -5, .5, 3, 4)]),
      R("ear_r", "head", (-2.5, -3.5, -3), [("rockhead", -1, -3, -.5, 2, 3, 1)]), R("ear_l", "head", (2.5, -3.5, -3), [("rockhead", -1, -3, -.5, 2, 3, 1)]),
      R("tail", "body", (0, -1, 8), [("rock", -.5, 0, 0, 1, 1, 3)]), R("tail_2", "tail", (0, 0, 3), [("bristle", -1, -.5, 0, 2, 2, 2.5)], (.3, 0, 0))]
for n, x, z in (("leg_fl", -3, -4.5), ("leg_fr", 3, -4.5), ("leg_bl", -3, 4.5), ("leg_br", 3, 4.5)): Wg += pleg(n, x, z)
M["wagpig"] = Wg

# ------------------------------------------------------------------ jagged fur planes (zero thickness; "^b"/"^t" = toothed bottom/top edge)
PLANES = {
 "wolgarm": {"mane": [("mane^t", 0, -5.5, -2.5, 0, 3, 5), ("mane^b", -4.5, -1, -3.5, 0, 7, 7), ("mane^b", 4.5, -1, -3.5, 0, 7, 7), ("mane^b", -3.5, 4, -4.5, 7, 5, 0)],
             "body": [("spike^t", 0, -5, -6, 0, 2.5, 12), ("fur^b", -3.5, 0, 2, 0, 5.5, 5), ("fur^b", 3.5, 0, 2, 0, 5.5, 5), ("fur^b", -3.5, 1.5, -4, 0, 4, 5), ("fur^b", 3.5, 1.5, -4, 0, 4, 5)],
             "head": [("mane^b", -3.5, 0, -3, 0, 4.5, 3), ("mane^b", 3.5, 0, -3, 0, 4.5, 3)],
             "tail_3": [("mane^b", 0, 1, 0, 0, 3.5, 6), ("mane^t", 0, -4.5, 0, 0, 3, 6)]},
 "black_winged_rat": {"body": [("rback^t", 0, -4, -2.5, 0, 2, 5), ("rfur^b", -2.5, 0, -1, 0, 3, 5), ("rfur^b", 2.5, 0, -1, 0, 3, 5)], "head": [("rfur^b", -1.5, .5, -2.5, 0, 2, 2.5), ("rfur^b", 1.5, .5, -2.5, 0, 2, 2.5)]},
 "wagpig": {"body": [("bristle^t", -3, -8, -6, 0, 3, 11), ("bristle^t", 3, -8, -6, 0, 3, 11), ("fluff^b", -4.75, 3.5, -6, 0, 3, 12), ("fluff^b", 4.75, 3.5, -6, 0, 3, 12)],
            "mane": [("bristle^t", 0, -6, -6.5, 0, 4, 14)], "head": [("fluff^b", -3.5, 3.5, -4, 7, 2.5, 0)], "tail_2": [("bristle^b", 0, 1, 0, 0, 2.5, 3)]},
}
for _n, _add in PLANES.items():
    M[_n] = [(pn, par, ofs, rot, cs + _add.get(pn, [])) for pn, par, ofs, rot, cs in M[_n]]

# ------------------------------------------------------------------ palette + painter
PAL = {  # base colours (wolgarm: near-black with olive/blue shifts, ochre horns, red eyes; rat: slate fur, pink flesh, plum feathers; wagpig: blue-grey stone, amber cracks)
 "fur": (26, 28, 27), "mane": (38, 36, 29), "spike": (16, 15, 17), "skull": (30, 31, 31), "brow": (18, 18, 20), "snout": (36, 33, 32), "nose": (8, 8, 9), "fang": (232, 228, 210), "cheek": (40, 38, 31),
 "jaw": (24, 22, 24), "tongue": (120, 38, 48), "ear": (34, 30, 30), "horn": (196, 150, 52), "horntip": (226, 196, 96), "tail": (22, 23, 24), "leg": (24, 25, 25), "paw": (30, 29, 28), "claw": (210, 204, 184),
 "rfur": (62, 60, 76), "rback": (46, 36, 54), "rskull": (66, 64, 80), "rsnout": (112, 86, 96), "rnose": (176, 112, 126), "tooth": (232, 196, 80), "whisker": (200, 196, 210), "rear": (170, 118, 130),
 "rtail": (150, 104, 122), "wingarm": (58, 42, 62), "feather": (44, 30, 52), "rleg": (66, 62, 80), "rpaw": (172, 120, 132),
 "rock": (62, 68, 80), "plate": (78, 82, 92), "rockhead": (58, 62, 74), "snout_": (0, 0, 0), "nose_": (0, 0, 0), "rockleg": (58, 62, 72), "hoof": (30, 30, 34), "tusk": (232, 222, 190), "bristle": (60, 56, 52), "fluff": (176, 170, 158)}
PAL["snout"] = PAL["snout"]
STONE = {"rock", "plate", "rockhead", "rockleg"}
def mix(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)

def paint_face(img, rnd, mat, kind, x, y, w, h, face):
    mat, _, cut = mat.partition("^")
    w *= S; h *= S; x *= S; y *= S
    base = PAL[mat]; shade = {"top": 1.18, "bot": .62, "front": 1.0, "back": .9, "r": .85, "l": .85}[face]
    px = np.zeros((h, w, 3))
    if mat in STONE:                                                    # Voronoi plates with glowing cracks between them
        k = max(2, w * h // 26); pts = np.c_[rnd.uniform(0, w, k), rnd.uniform(0, h, k)]
        tone = rnd.uniform(.78, 1.22, k); hue = rnd.uniform(-1, 1, k)
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.sqrt((xx[..., None] + .5 - pts[:, 0]) ** 2 + (yy[..., None] + .5 - pts[:, 1]) ** 2); o = np.sort(d, 2); n = d.argmin(2); edge = (o[..., 1] - o[..., 0]) < (.55 if mat != "plate" else .4)
        for j in range(h):
            for i in range(w):
                t = tone[n[j, i]]; c = np.array(base, float) * t; c[0] += hue[n[j, i]] * 7; c[2] -= hue[n[j, i]] * 6
                if edge[j, i]: c = np.array((214, 112, 34) if (mat != "plate" or rnd.random() < .5) else (28, 30, 36), float) * (rnd.uniform(.8, 1.1) if mat != "plate" else 1)
                px[j, i] = c * (1 if edge[j, i] else shade) + rnd.normal(0, 2.5, 3)
    else:
        col = rnd.uniform(.82, 1.18, w)[None, :] if mat in ("fur", "mane", "cheek", "tail", "leg", "paw", "rfur", "rskull", "rleg", "bristle", "fluff", "ear", "skull", "snout", "jaw", "spike", "rback") else np.ones((1, w))
        for j in range(h):
            for i in range(w):
                t = rnd.uniform(.88, 1.12) * col[0, i]
                if mat in ("feather", "wingarm") and (i + j) % 3 == 0: t *= 1.28                # barbs
                if mat in ("horn", "horntip") and (j // 2) % 3 == 0: t *= .55                  # dark growth rings
                if mat in ("rtail",) and (j // 2) % 3 == 0 and face in ("front", "back", "r", "l"): t *= .82
                if mat == "bristle": t *= .75 + .5 * (1 - j / max(1, h))
                if mat in ("feather",) : t *= .8 + .4 * (i / max(1, w))
                px[j, i] = np.array(base, float) * t * shade
    # ---- species features
    if face == "front" and mat in ("skull", "rskull", "rockhead") and kind == "wolgarm" and mat == "skull":
        for ex in (1, w - 3):
            px[h // 2 - 1:h // 2 + 1, ex:ex + 2] = (240, 28, 28); px[h // 2 + 1, ex:ex + 2] = (140, 8, 8)
        px[h // 2 - 1, 0:w] = px[h // 2 - 1, 0:w] * .55 + np.array((60, 8, 8)) * .0
        for ex in (1, w - 3): px[h // 2 - 2, ex:ex + 2] = (10, 8, 8)                              # heavy angry lid
    if mat == "skull" and face in ("r", "l"): px[h // 2 - 1:h // 2 + 1, (w - 3 if face == "r" else 1):(w - 1 if face == "r" else 3)] = (240, 28, 28)
    if mat == "rskull" and face in ("r", "l"): ex = w - 3 if face == "r" else 1; px[h // 2 - 1:h // 2 + 1, ex:ex + 2] = (14, 8, 12); px[h // 2 - 1, ex] = (220, 60, 60)
    if mat == "rskull" and face == "front": px[h // 2, 0] = px[h // 2, w - 1] = (14, 8, 12)
    if mat == "rockhead" and face in ("r", "l", "front"): ex = (w - 3 if face == "r" else 1) if face != "front" else 1; px[h // 3:h // 3 + 1, ex:ex + 2] = (255, 170, 40); px[h // 3 + 1, ex:ex + 2] = (120, 60, 10)
    if mat == "snout" and kind == "wolgarm" and face == "front": px[h // 2:h // 2 + 1, 1:2] = (10, 8, 8); px[h // 2:h // 2 + 1, w - 2:w - 1] = (10, 8, 8)
    if mat == "snout" and kind == "wagpig" and face == "front": px[h // 2:h // 2 + 2, w // 4:w // 4 + 1] = (40, 20, 20); px[h // 2:h // 2 + 2, 3 * w // 4:3 * w // 4 + 1] = (40, 20, 20)
    if mat == "snout" and kind == "wagpig": px[:] = np.array((120, 82, 78)) * np.clip(px.mean(2, keepdims=True) / 60, .8, 1.2) * shade / 1.0
    if mat == "nose" and kind == "wagpig": px[:] = np.array((150, 96, 92)) * shade
    if mat == "ear" and face == "front": px[1:h - 1, 1:w - 1] = (92, 34, 44)
    if mat == "rear" and face == "front": px[1:h - 1, 1:w - 1] = (210, 150, 164)
    if mat == "horn" and face in ("front", "back"): px[::6, :] = px[::6, :] * .5
    teeth = (0, 2, 1, 3, 0, 1, 4, 2, 0, 3, 1, 2)
    for j in range(h):
        for i in range(w):
            alpha = 255
            if cut == "b" and j >= h - teeth[i % 12]: alpha = 0
            if cut == "t" and j < teeth[i % 12]: alpha = 0
            img.putpixel((x + i, y + j), tuple(int(max(0, min(255, v))) for v in px[j, i]) + (alpha,))

def build(name):
    parts = M[name]; cubes = []
    for pn, par, ofs, rot, cs in parts:
        for c in cs:
            assert all((v * 2) % 1 == 0 for v in c[4:7]), (name, pn, c)
            cubes.append((pn, c))
    x = y = rowh = 0; pos = []
    for pn, c in cubes:
        w, h, d = c[4], c[5], c[6]; cw = math.ceil(2 * (d + w)); ch = math.ceil(d + h)
        if x + cw > W: x = 0; y += rowh; rowh = 0
        pos.append((x, y)); x += cw; rowh = max(rowh, ch)
    H = y + rowh; H = max(32, (H + 7) // 8 * 8)
    img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0)); rnd = np.random.RandomState(sum(map(ord, name)) * 7919 % 100000)
    for (pn, c), (u, v) in zip(cubes, pos):
        mat, w, h, d = c[0], c[4], c[5], c[6]; wi, hi, di = math.ceil(w), math.ceil(h), math.ceil(d)
        fw, fh, fd = w, h, d
        faces = {"top": (u + d, v, w, d), "bot": (u + d + w, v, w, d), "r": (u, v + d, d, h), "front": (u + d, v + d, w, h), "l": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for f, (a, b, cw, ch) in faces.items():
            if cw and ch: paint_face(img, rnd, mat, name, int(round(a)), int(round(b)), max(1, int(round(cw))), max(1, int(round(ch))), f)
    img.save(f"{A}/{name}.png"); return pos, H, cubes

java = ["package com.mzcheckpoint.mabeast;\n", "/** GENERATED by tools/art/gen_mabeast_models.py (v8 redesign) - cuboid layout of each Mabeast (y down, ground at y=24), UVs in a 64xH unit grid (PNG is 2 px/unit)",
        " *  and static rest rotations. Part offsets are RELATIVE to the parent part's pivot. Part names of v7 are kept; new parts only add joints (legs *_low, tails *_2/_3, horns, jaw, wing_*_2). */",
        "public final class MabeastLayout {", "    private MabeastLayout() {}", "    public record Cube(float x, float y, float z, float w, float h, float d, int u, int v) {}",
        "    public record Part(String name, String parent, float px, float py, float pz, float rx, float ry, float rz, Cube[] cubes) {}\n"]
f = lambda v: f"{float(v)}F"
for name, parts in M.items():
    pos, H, cubes = build(name); i = 0; L = []
    for pn, par, ofs, rot, cs in parts:
        cl = []
        for c in cs: u, v = pos[i]; i += 1; cl.append(f"new Cube({f(c[1])}, {f(c[2])}, {f(c[3])}, {f(c[4])}, {f(c[5])}, {f(c[6])}, {u}, {v})")
        L.append(f'        new Part("{pn}", "{par}", {f(ofs[0])}, {f(ofs[1])}, {f(ofs[2])}, {f(rot[0])}, {f(rot[1])}, {f(rot[2])}, new Cube[] {{{", ".join(cl)}}})')
    java.append(f"    public static final int {name.upper()}_TEX_H = {H};\n    public static final Part[] {name.upper()} = {{\n" + ",\n".join(L) + "\n    };\n")
    print(name, "cubes", len(cubes), "tex", W * S, "x", H * S)
java.append("}\n"); open(J + "/MabeastLayout.java", "w").write("\n".join(java))
