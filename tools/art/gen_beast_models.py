#!/usr/bin/env python3
"""Large Mabeasts (GeckoLib): geo, animations, texture and glowmask for guiltylowe, orthrus and snow_blight. Own geometry and procedural
textures; nothing is copied. Bedrock space: y up (feet at 0), front = -z, pivots and cube corners absolute, box UV (integer cube sizes).
Rotations in degrees: x+ pitches the front down (a hanging leg swings back). Run from the project root; needs numpy and Pillow."""
import json, math, os, random
from PIL import Image

A = "src/main/resources/assets/mzcheckpoint"
TW = 256

def B(name, parent, pivot, cubes=(), rot=None):
    return {"name": name, "parent": parent, "pivot": list(pivot), "cubes": list(cubes), "rot": rot}

def C(mat, x, y, z, w, h, d):
    return (mat, x, y, z, w, h, d)

def mirror(c):
    m, x, y, z, w, h, d = c
    return (m, -x - w, y, z, w, h, d)

def pair(fn):
    """fn(side, suffix) with side -1 (_r) and +1 (_l)."""
    return fn(-1, "_r") + fn(1, "_l")

def sc(side, c):
    return c if side < 0 else mirror(c)

# ------------------------------------------------------------------ GUILTYLOWE (lion head, goat body, snake tail)
def guiltylowe():
    bones = [
        B("root", None, (0, 0, 0)),
        B("body", "root", (0, 16, 0), [C("goat", -5, 13, -6, 10, 10, 8), C("goat", -4, 14, 2, 8, 8, 8), C("belly", -4, 12, -5, 8, 1, 13),
                                       C("ridge", -1, 23, -5, 2, 1, 6), C("ridge", -1, 22, 2, 2, 1, 7)]),
        B("neck", "body", (0, 20, -5), [C("goat", -3, 17, -10, 6, 8, 5), C("mane", -6, 17, -10, 12, 11, 4)]),
        B("head", "neck", (0, 23, -10), [C("lion", -4, 19, -15, 8, 8, 6), C("mane", -5, 27, -12, 10, 2, 3), C("muzzle", -3, 20, -19, 6, 4, 4),
                                        C("nose", -1, 23, -20, 2, 1, 1), C("eye", -3, 24, -16, 2, 1, 1), C("eye", 1, 24, -16, 2, 1, 1),
                                        C("horn", -1, 27, -15, 2, 3, 2), C("horn", -1, 30, -14, 1, 2, 1),
                                        C("tooth", -3, 18, -19, 1, 2, 1), C("tooth", 2, 18, -19, 1, 2, 1)]),
        B("jaw", "head", (0, 20, -14), [C("muzzle", -3, 17, -19, 6, 2, 5), C("tooth", -2, 19, -19, 1, 1, 1), C("tooth", 1, 19, -19, 1, 1, 1),
                                       C("mane", -2, 14, -17, 4, 3, 3)]),
        B("ear_r", "head", (-4, 27, -12), [C("lion", -6, 26, -13, 2, 3, 1)], (0, 0, -20)),
        B("ear_l", "head", (4, 27, -12), [C("lion", 4, 26, -13, 2, 3, 1)], (0, 0, 20)),
    ]
    def legs(z, front):
        def f(s, sf):
            n = ("leg_f" if front else "leg_b") + sf
            top = [sc(s, C("goat", -6, 9, z - 2, 4, 8, 4))] if front else [sc(s, C("goat", -6, 9, z - 2, 4, 9, 5))]
            return [B(n, "body", (3.5 * s, 16, z), top),
                    B(n + "_low", n, (3.5 * s, 9, z), [sc(s, C("shin", -5, 2, z - 1, 3, 7, 3))]),
                    B(n + "_hoof", n + "_low", (3.5 * s, 2, z), [sc(s, C("hoof", -6, 0, z - 2, 2, 2, 4)), sc(s, C("hoof", -3, 0, z - 2, 2, 2, 4))])]
        return pair(f)
    bones += legs(-3, True) + legs(7, False)
    prev = "body"; z = 10; y = 20
    for i in range(1, 6):
        w = 3 if i < 4 else 2
        bones.append(B(f"tail{i}", prev, (0, y, z), [C("snake", -w / 2 if w == 2 else -1.5, y - w / 2 if w == 2 else y - 1.5, z, w, w, 5),
                                                    C("snakebelly", -1, y - w / 2 - 0.5 if w == 2 else y - 2, z, 2, 1, 5)], (14 if i < 3 else -4, 0, 0)))
        prev = f"tail{i}"; z += 5
    bones.append(B("snake_head", prev, (0, 20, z), [C("snake", -2, 18, z, 4, 3, 5), C("snakebelly", -2, 17, z + 1, 4, 1, 4),
                  C("eye", -3, 20, z + 2, 1, 1, 1), C("eye", 2, 20, z + 2, 1, 1, 1), C("tooth", -2, 16, z + 4, 1, 2, 1), C("tooth", 1, 16, z + 4, 1, 2, 1),
                  C("tongue", -1, 18, z + 5, 1, 1, 3), C("tongue", 0, 18, z + 7, 1, 1, 2)], (-20, 0, 0)))
    pal = {"goat": (58, 46, 40), "belly": (108, 92, 76), "ridge": (32, 24, 22), "mane": (36, 22, 18), "lion": (128, 88, 46), "muzzle": (164, 132, 90),
           "nose": (30, 16, 14), "eye": (255, 40, 30), "horn": (206, 176, 80), "tooth": (232, 224, 200), "shin": (46, 36, 32), "hoof": (20, 16, 14),
           "snake": (44, 66, 40), "snakebelly": (150, 142, 90), "tongue": (170, 30, 50)}
    return bones, pal, {"eye"}

# ------------------------------------------------------------------ ORTHRUS (black two-headed demon hound, horns, long claws)
def orthrus():
    bones = [
        B("root", None, (0, 0, 0)),
        B("body", "root", (0, 22, 0), [C("fur", -9, 19, -12, 18, 16, 12), C("fur", -6, 20, 0, 12, 12, 10), C("fur", -7, 19, 10, 14, 13, 7),
                                       C("chest", -7, 17, -11, 14, 3, 9), C("mane", -6, 35, -10, 12, 3, 9), C("mane", -3, 32, 0, 6, 3, 9),
                                       C("horn", -1, 38, -8, 2, 3, 2), C("horn", -1, 38, -3, 2, 2, 2)]),
    ]
    def head(s, sf):
        def c(mat, x, y, z, w, h, d):            # authored for the right head, centred on x = -8
            return sc(s, C(mat, x, y, z, w, h, d))
        return [
            B("neck" + sf, "body", (6 * s, 30, -10), [c("fur", -10, 26, -18, 7, 9, 9), c("mane", -9, 35, -17, 5, 2, 8)], (0, -18 * s, 0)),
            B("head" + sf, "neck" + sf, (6.5 * s, 33, -17), [c("fur", -11, 28, -25, 9, 9, 8), c("muzzle", -9, 30, -32, 5, 4, 7),
                c("nose", -8, 33, -33, 3, 2, 1), c("eye", -10, 34, -26, 2, 1, 1), c("eye", -5, 34, -26, 2, 1, 1),
                c("tooth", -9, 28, -32, 1, 2, 1), c("tooth", -5, 28, -32, 1, 2, 1), c("tooth", -9, 29, -29, 1, 1, 1), c("tooth", -5, 29, -29, 1, 1, 1),
                c("horn", -8, 37, -24, 3, 3, 3), c("horn", -7, 40, -23, 2, 3, 2), c("horn", -7, 43, -22, 1, 3, 1),
                c("horn", -12, 36, -22, 2, 2, 5), c("horn", -12, 38, -18, 1, 3, 1),
                c("fur", -11, 37, -20, 2, 4, 2), c("fur", -4, 37, -20, 2, 4, 2)]),
            B("jaw" + sf, "head" + sf, (6.5 * s, 29, -25), [c("muzzle", -9, 26, -31, 5, 2, 7), c("tongue", -8, 28, -30, 3, 1, 5),
                c("tooth", -9, 28, -31, 1, 2, 1), c("tooth", -5, 28, -31, 1, 2, 1)]),
        ]
    bones += pair(head)
    def legs(z, front):
        def f(s, sf):
            n = ("leg_f" if front else "leg_b") + sf
            x0 = -12 if front else -11
            out = [B(n, "body", (7 * s, 24, z), [sc(s, C("fur", x0, 13, z - 4, 6, 14, 8))]),
                   B(n + "_low", n, (8 * s, 13, z), [sc(s, C("leg", -11, 3, z - 2, 5, 11, 5))]),
                   B(n + "_paw", n + "_low", (8 * s, 3, z), [sc(s, C("leg", -12, 0, z - 5, 7, 3, 8))] +
                     [sc(s, C("claw", -12 + 3 * i, 0, z - 9, 1, 2, 4)) for i in range(3)])]
            return out
        return pair(f)
    bones += legs(-7, True) + legs(13, False)
    bones += [B("tail", "body", (0, 29, 17), [C("fur", -2, 27, 17, 4, 4, 9)], (25, 0, 0)),
              B("tail2", "tail", (0, 29, 26), [C("fur", -3, 26, 26, 6, 6, 8)], (12, 0, 0)),
              B("tail3", "tail2", (0, 29, 34), [C("mane", -2, 27, 34, 4, 4, 6)], (8, 0, 0))]
    pal = {"fur": (30, 27, 34), "chest": (52, 46, 56), "mane": (16, 13, 20), "horn": (176, 160, 122), "muzzle": (46, 40, 48), "nose": (10, 8, 12),
           "eye": (255, 60, 24), "tooth": (228, 220, 196), "tongue": (138, 34, 52), "leg": (38, 32, 42), "claw": (190, 180, 160)}
    return bones, pal, {"eye"}

# ------------------------------------------------------------------ SNOW BLIGHT (white-brown demon ape, yellow eyes, forehead horn)
def snow_blight():
    bones = [
        B("root", None, (0, 0, 0)),
        B("body", "root", (0, 15, 4), [C("white", -8, 14, -2, 16, 10, 9), C("skin", -6, 12, 0, 12, 4, 8)], (18, 0, 0)),
        B("chest", "body", (0, 23, 2), [C("white", -12, 22, -7, 24, 15, 13), C("chestskin", -8, 23, -8, 16, 11, 1), C("brown", -10, 37, -4, 20, 3, 11),
                                        C("brown", -7, 26, 6, 14, 10, 2)], (14, 0, 0)),
        B("head", "chest", (0, 33, -7), [C("white", -6, 30, -15, 12, 11, 9), C("face", -5, 30, -17, 10, 8, 2), C("brown", -6, 38, -17, 12, 2, 3),
                                        C("eye", -4, 36, -18, 2, 1, 1), C("eye", 2, 36, -18, 2, 1, 1), C("nose", -2, 33, -18, 4, 2, 1),
                                        C("horn", -2, 40, -16, 4, 3, 4), C("horn", -1, 43, -16, 2, 4, 2), C("horn", -1, 47, -17, 1, 2, 1)], (-24, 0, 0)),
        B("jaw", "head", (0, 31, -12), [C("face", -5, 27, -17, 10, 3, 6), C("tooth", -4, 30, -18, 2, 3, 1), C("tooth", 2, 30, -18, 2, 3, 1)]),
    ]
    def arms(s, sf):
        return [B("arm" + sf, "chest", (13 * s, 33, -1), [sc(s, C("white", -19, 30, -5, 8, 9, 9)), sc(s, C("white", -18, 18, -4, 6, 13, 7))], (-24, 0, -4 * s)),
                B("forearm" + sf, "arm" + sf, (15 * s, 19, -1), [sc(s, C("brown", -19, 4, -5, 8, 16, 9))], (-12, 0, 0)),
                B("fist" + sf, "forearm" + sf, (15 * s, 5, -1), [sc(s, C("skin", -20, -3, -7, 9, 8, 11))] + [sc(s, C("claw", -20 + 3 * i, -3, -9, 2, 2, 2)) for i in range(3)], (4, 0, 0))]
    def legs(s, sf):
        return [B("leg" + sf, "root", (6 * s, 14, 6), [sc(s, C("white", -10, 6, 2, 7, 10, 8))], (-20, 0, 0)),
                B("leg" + sf + "_low", "leg" + sf, (6.5 * s, 7, 5), [sc(s, C("brown", -9, 0, 3, 6, 8, 6))], (30, 0, 0)),
                B("foot" + sf, "leg" + sf + "_low", (6.5 * s, 2, 6), [sc(s, C("skin", -10, 0, -1, 7, 3, 10))], (-10, 0, 0))]
    bones += pair(arms) + pair(legs)
    pal = {"white": (222, 224, 226), "brown": (112, 90, 72), "skin": (74, 66, 72), "chestskin": (140, 122, 116), "face": (98, 82, 84),
           "eye": (255, 220, 40), "nose": (38, 28, 30), "horn": (196, 214, 226), "tooth": (236, 232, 214), "claw": (44, 40, 46)}
    return bones, pal, {"eye"}

FURRY = {"goat", "mane", "lion", "fur", "white", "brown", "chest"}

# ------------------------------------------------------------------ geometry, UV and texture
def clamp(v):
    return max(0, min(255, int(v)))

def paint(img, glow, rnd, mat, color, glows, x, y, w, h, shade):
    for j in range(h):
        for i in range(w):
            k = shade * (1 + rnd.uniform(-0.09, 0.09))
            if mat in FURRY:
                k *= 1 + 0.14 * math.sin((i * 2.3 + (j // 3) * 1.7)) * (1 if (j % 3) else 0.4)
            elif mat in ("snake", "snakebelly"):
                k *= 0.72 if (i + j % 2 * 1) % 3 == 0 or j % 3 == 0 else 1.08
            elif mat in ("horn", "tooth", "claw"):
                k *= 0.82 + 0.3 * (1 - j / max(1, h))
            if mat in glows:
                k = 1.0
            px = tuple(clamp(c * k) for c in color) + (255,)
            img.putpixel((x + i, y + j), px)
            if mat in glows:
                glow.putpixel((x + i, y + j), px)

def build(name, bones, pal, glows):
    cubes = [(b, c) for b in bones for c in b["cubes"]]
    order = sorted(range(len(cubes)), key=lambda i: -(cubes[i][1][6] + cubes[i][1][5]))
    uv = {}; x = y = row = 0
    for i in order:
        _, (_, _, _, _, w, h, d) = cubes[i]
        fw, fh = 2 * (w + d), d + h
        if x + fw > TW:
            x = 0; y += row; row = 0
        uv[i] = (x, y); x += fw; row = max(row, fh)
    th = 64
    while th < y + row:
        th += 64
    img = Image.new("RGBA", (TW, th), (0, 0, 0, 0)); glow = Image.new("RGBA", (TW, th), (0, 0, 0, 0))
    rnd = random.Random(name)
    for i, (_, (mat, _, _, _, w, h, d)) in enumerate(cubes):
        u, v = uv[i]; col = pal[mat]
        for fx, fy, fw, fh, sh in ((u + d, v, w, d, 1.12), (u + d + w, v, w, d, 0.68),                     # top, bottom
                                   (u, v + d, d, h, 0.86), (u + d, v + d, w, h, 1.0),                      # side, front
                                   (u + d + w, v + d, d, h, 0.86), (u + d + w + d, v + d, w, h, 0.92)):    # side, back
            paint(img, glow, rnd, mat, col, glows, fx, fy, fw, fh, sh)
    img.save(f"{A}/textures/entity/{name}.png"); glow.save(f"{A}/textures/entity/{name}_glowmask.png")
    out = []; i = 0
    for b in bones:
        o = {"name": b["name"], "pivot": b["pivot"]}
        if b["parent"]:
            o["parent"] = b["parent"]
        if b["rot"]:
            o["rotation"] = list(b["rot"])
        cl = []
        for c in b["cubes"]:
            cl.append({"origin": [c[1], c[2], c[3]], "size": [c[4], c[5], c[6]], "uv": list(uv[i])}); i += 1
        if cl:
            o["cubes"] = cl
        out.append(o)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{name}", "texture_width": TW,
           "texture_height": th, "visible_bounds_width": 6, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": out}]}
    json.dump(geo, open(f"{A}/geckolib/models/entity/{name}.geo.json", "w"), separators=(",", ":"))
    return th, len(cubes)

# ------------------------------------------------------------------ animations: state -> (length, loop, fn(t in 0..1) -> {bone: (rx, ry, rz, dy)})
S = lambda t: math.sin(2 * math.pi * t)
CO = lambda t: math.cos(2 * math.pi * t)
def bump(t, a=0.0, b=1.0):
    return math.sin(math.pi * (t - a) / (b - a)) if a < t < b else 0.0
def ramp(t, a=0.25):
    return min(1.0, t / a)

def quad(t, swing, knee, lower="_low"):
    out = {}
    for n, ph in (("leg_f_r", 0.0), ("leg_b_l", 0.0), ("leg_f_l", 0.5), ("leg_b_r", 0.5)):
        out[n] = (swing * S(t + ph), 0, 0, 0)
        out[n + lower] = (knee * max(0.0, CO(t + ph)), 0, 0, 0)
    return out

def gallop(t, swing, knee):
    out = {}
    for n, ph in (("leg_f_r", 0.0), ("leg_f_l", 0.08), ("leg_b_r", 0.5), ("leg_b_l", 0.58)):
        out[n] = (swing * S(t + ph), 0, 0, 0)
        out[n + "_low"] = (knee * max(0.0, CO(t + ph)), 0, 0, 0)
    return out

def tail(t, amp, names):
    return {n: (0, amp * S(t - i * 0.12), 0, 0) for i, n in enumerate(names)}

GT = ["tail1", "tail2", "tail3", "tail4", "tail5", "snake_head"]
OT = ["tail", "tail2", "tail3"]

def a_guiltylowe():
    def idle(t):
        return {"body": (0, 0, 0, 0.25 * S(t)), "head": (2 * S(t), 5 * S(t + .25), 0, 0), "jaw": (3 + 2 * S(2 * t), 0, 0, 0), **tail(t, 14, GT)}
    def walk(t):
        return {**quad(t, 24, 26), "body": (0, 0, 1.5 * S(t), 0.4 * abs(CO(t))), "head": (3 * S(2 * t), 0, 0, 0), **tail(t, 10, GT)}
    def run(t):
        return {**gallop(t, 48, 40), "body": (7 * S(t), 0, 0, 1.6 * max(0.0, S(t))), "neck": (-6 * S(t), 0, 0, 0), "head": (-3 * S(t), 0, 0, 0), **tail(t, 8, GT)}
    def stalk(t):
        legs = {n: (-22, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}; legs.update({n: (30, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        low = {n + "_low": (38, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}; low.update({n + "_low": (-48, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        return {**legs, **low, "body": (4, 0, 0, -3.5 + 0.15 * S(t)), "neck": (18, 0, 0, 0), "head": (-16, 4 * S(t), 0, 0), "jaw": (2, 0, 0, 0),
                "tail1": (-20, 8 * S(t), 0, 0), "snake_head": (10 * S(2 * t), 20 * S(t), 0, 0)}
    def rest(t):
        d = {n: (-70, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}; d.update({n: (65, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        d.update({n + "_low": (20, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}); d.update({n + "_low": (-115, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        return {**d, "body": (0, 0, 0, -9 + 0.2 * S(t)), "neck": (14, 0, 0, 0), "head": (6, 18, 0, 0), "tail1": (-30, 25, 0, 0), "tail2": (0, 30, 0, 0)}
    def eat(t):
        return {"neck": (38, 0, 0, 0), "head": (20 + 7 * S(3 * t), 6 * S(t), 0, 0), "jaw": (16 * abs(S(3 * t)), 0, 0, 0), **tail(t, 10, GT)}
    def alert(t):
        return {"neck": (-14, 0, 0, 0), "head": (-4, 14 * S(t), 0, 0), "jaw": (20 * ramp(t), 0, 0, 0), "ear_r": (0, 0, -12, 0), "ear_l": (0, 0, 12, 0), **tail(t, 24, GT)}
    def attack(t):
        k = bump(t); j = bump(t, 0.0, 0.7)
        return {"body": (-16 * bump(t, 0, .5) + 10 * bump(t, .4, 1), 0, 0, 3 * k), "neck": (14 * k, 0, 0, 0), "head": (-12 * bump(t, 0, .5), 0, 0, 0),
                "jaw": (46 * j, 0, 0, 0), "leg_f_r": (-70 * k, 0, 0, 0), "leg_f_l": (-70 * k, 0, 0, 0), "leg_f_r_low": (40 * k, 0, 0, 0), "leg_f_l_low": (40 * k, 0, 0, 0),
                "tail1": (-30 * k, 0, 0, 0), "tail2": (-24 * k, 0, 0, 0), "snake_head": (25 * k, 0, 0, 0)}
    def hurt(t):
        k = bump(t)
        return {"body": (-6 * k, 0, 6 * k, 0), "head": (-18 * k, 10 * k, 0, 0), "jaw": (24 * k, 0, 0, 0)}
    def death(t):
        k = ramp(t, .6)
        return {"body": (0, 0, 0, -8 * k), "neck": (30 * k, 0, 0, 0), "head": (22 * k, 0, 14 * k, 0), "jaw": (24 * k, 0, 0, 0),
                "leg_f_r": (-60 * k, 0, 0, 0), "leg_f_l": (-45 * k, 0, 0, 0), "leg_b_r": (60 * k, 0, 0, 0), "leg_b_l": (48 * k, 0, 0, 0), "tail1": (-35 * k, 30 * k, 0, 0)}
    return {"idle": (4.0, True, idle), "walk": (1.3, True, walk), "run": (0.6, True, run), "stalk": (3.0, True, stalk), "rest": (5.0, True, rest),
            "eat": (2.4, True, eat), "alert": (2.0, True, alert), "attack": (0.7, False, attack), "hurt": (0.35, False, hurt), "death": (1.0, "hold_on_last_frame", death)}

def a_orthrus():
    def idle(t):                              # each head watches on its own
        return {"body": (0, 0, 0, 0.35 * S(t)), "head_r": (3 * S(t), 16 * S(t), 0, 0), "head_l": (4 * S(t + .4), -14 * S(2 * t + .2), 0, 0),
                "jaw_r": (4 + 3 * S(3 * t), 0, 0, 0), "jaw_l": (4 + 3 * S(3 * t + .5), 0, 0, 0), **tail(t, 12, OT)}
    def walk(t):
        return {**quad(t, 22, 24), "body": (0, 0, 1.5 * S(t), 0.5 * abs(CO(t))), "head_r": (4 * S(2 * t), 0, 0, 0), "head_l": (4 * S(2 * t + .5), 0, 0, 0), **tail(t, 9, OT)}
    def run(t):
        return {**gallop(t, 42, 36), "body": (6 * S(t), 0, 0, 2 * max(0.0, S(t))), "neck_r": (8 - 6 * S(t), 0, 0, 0), "neck_l": (8 - 6 * S(t + .1), 0, 0, 0),
                "jaw_r": (16 + 8 * S(t), 0, 0, 0), "jaw_l": (16 + 8 * S(t + .5), 0, 0, 0), **tail(t, 7, OT)}
    def rest(t):
        d = {n: (-72, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}; d.update({n: (65, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        d.update({n + "_low": (15, 0, 0, 0) for n in ("leg_f_r", "leg_f_l")}); d.update({n + "_low": (-115, 0, 0, 0) for n in ("leg_b_r", "leg_b_l")})
        return {**d, "body": (0, 0, 0, -13 + 0.3 * S(t)), "neck_r": (30, 0, 0, 0), "head_r": (8, -10, 0, 0), "head_l": (-4, 8 * S(t), 0, 0), "tail": (-20, 30, 0, 0)}
    def eat(t):
        return {"neck_r": (42, 0, 0, 0), "neck_l": (42, 0, 0, 0), "head_r": (18 + 8 * S(3 * t), 0, 6 * S(t), 0), "head_l": (18 + 8 * S(3 * t + .5), 0, -6 * S(t), 0),
                "jaw_r": (18 * abs(S(3 * t)), 0, 0, 0), "jaw_l": (18 * abs(CO(3 * t)), 0, 0, 0), **tail(t, 8, OT)}
    def alert(t):                             # howl: both heads up, one after the other
        a = ramp(t, .2); b = ramp(max(0.0, t - .15), .2)
        return {"neck_r": (-22 * a, 0, 0, 0), "head_r": (-28 * a, 0, 0, 0), "jaw_r": (38 * a + 3 * S(8 * t), 0, 0, 0),
                "neck_l": (-22 * b, 0, 0, 0), "head_l": (-28 * b, 0, 0, 0), "jaw_l": (38 * b + 3 * S(9 * t), 0, 0, 0), "body": (-5 * a, 0, 0, 0)}
    def bite(side, other):
        def f(t):
            k = bump(t)
            return {"neck" + side: (22 * k, 0, 0, 0), "head" + side: (-18 * bump(t, 0, .45) + 14 * bump(t, .45, 1), 0, 0, 0), "jaw" + side: (50 * bump(t, 0, .65), 0, 0, 0),
                    "neck" + other: (-10 * k, 0, 0, 0), "jaw" + other: (18 * k, 0, 0, 0), "body": (6 * k, 0, 0, -k)}
        return f
    def claw(t):
        k = bump(t)
        return {"body": (-12 * k, 0, 0, 2 * k), "leg_f_r": (-78 * bump(t, 0, .7), 0, 0, 0), "leg_f_r_low": (52 * bump(t, 0, .5), 0, 0, 0),
                "head_r": (10 * k, 0, 0, 0), "head_l": (10 * k, 0, 0, 0), "jaw_r": (30 * k, 0, 0, 0), "jaw_l": (30 * k, 0, 0, 0)}
    def hurt(t):
        k = bump(t)
        return {"body": (-5 * k, 0, 5 * k, 0), "head_r": (-20 * k, 14 * k, 0, 0), "head_l": (-14 * k, -18 * k, 0, 0), "jaw_r": (26 * k, 0, 0, 0), "jaw_l": (26 * k, 0, 0, 0)}
    def death(t):
        k = ramp(t, .7); j = ramp(max(0.0, t - .25), .6)
        return {"body": (0, 0, 0, -12 * k), "neck_r": (45 * k, 0, 0, 0), "head_r": (18 * k, 0, -18 * k, 0), "jaw_r": (22 * k, 0, 0, 0),
                "neck_l": (45 * j, 0, 0, 0), "head_l": (18 * j, 0, 18 * j, 0), "jaw_l": (22 * j, 0, 0, 0),
                "leg_f_r": (-65 * k, 0, 0, 0), "leg_f_l": (-50 * k, 0, 0, 0), "leg_b_r": (62 * k, 0, 0, 0), "leg_b_l": (50 * k, 0, 0, 0), "tail": (-30 * k, 25 * k, 0, 0)}
    return {"idle": (5.0, True, idle), "walk": (1.6, True, walk), "run": (0.7, True, run), "rest": (6.0, True, rest), "eat": (2.6, True, eat),
            "alert": (2.0, True, alert), "attack": (0.7, False, bite("_r", "_l")), "attack2": (0.7, False, bite("_l", "_r")), "attack3": (0.9, False, claw),
            "hurt": (0.35, False, hurt), "death": (1.0, "hold_on_last_frame", death)}

def a_snow_blight():
    def idle(t):
        return {"chest": (1.5 * S(t), 0, 0, 0.3 * S(t)), "head": (2 * S(t + .2), 9 * S(t), 0, 0), "arm_r": (0, 0, 1.5 * S(t), 0), "arm_l": (0, 0, -1.5 * S(t), 0)}
    def knuckle(t, arm, leg, bob):
        return {"arm_r": (arm * S(t), 0, 0, 0), "arm_l": (arm * S(t + .5), 0, 0, 0), "forearm_r": (-arm * .6 * max(0.0, CO(t)), 0, 0, 0),
                "forearm_l": (-arm * .6 * max(0.0, CO(t + .5)), 0, 0, 0), "leg_r": (leg * S(t + .5), 0, 0, 0), "leg_l": (leg * S(t), 0, 0, 0),
                "leg_r_low": (leg * max(0.0, CO(t + .5)), 0, 0, 0), "leg_l_low": (leg * max(0.0, CO(t)), 0, 0, 0),
                "chest": (3 * S(2 * t), 4 * S(t), 3 * S(t), bob * abs(CO(t))), "body": (0, -3 * S(t), 0, bob * .5 * abs(CO(t)))}
    def walk(t):
        return knuckle(t, 22, 20, 0.7)
    def run(t):
        d = knuckle(t, 42, 36, 1.8); d["chest"] = (10 + 8 * S(2 * t), 0, 0, 2 * abs(S(t))); d["head"] = (-8, 0, 0, 0); d["jaw"] = (14, 0, 0, 0); return d
    def rest(t):
        return {"body": (-18, 0, 0, -7), "chest": (16 + S(t), 0, 0, 0), "head": (20, 6 * S(t), 0, 0), "leg_r": (-55, 0, 0, 0), "leg_l": (-55, 0, 0, 0),
                "leg_r_low": (70, 0, 0, 0), "leg_l_low": (70, 0, 0, 0), "arm_r": (10, 0, 6, 0), "arm_l": (10, 0, -6, 0), "forearm_r": (-30, 0, 0, 0), "forearm_l": (-30, 0, 0, 0)}
    def eat(t):
        return {"chest": (14, 0, 0, 0), "head": (16 + 5 * S(3 * t), 0, 0, 0), "jaw": (18 * abs(S(3 * t)), 0, 0, 0),
                "arm_r": (-28 - 8 * S(t), 0, 14, 0), "forearm_r": (-70 - 12 * S(3 * t), 0, 0, 0)}
    def alert(t):                             # chest beating
        a = ramp(t, .15) * ramp(1 - t, .15); l = max(0.0, S(5 * t)); r = max(0.0, -S(5 * t))
        return {"body": (-20 * a, 0, 0, 0), "chest": (-16 * a, 0, 0, 0), "head": (-10 * a, 8 * S(2 * t), 0, 0), "jaw": (32 * a, 0, 0, 0),
                "arm_r": (-30 * a, 0, (20 - 34 * r) * a, 0), "forearm_r": ((-80 - 25 * r) * a, 0, 0, 0),
                "arm_l": (-30 * a, 0, (-20 + 34 * l) * a, 0), "forearm_l": ((-80 - 25 * l) * a, 0, 0, 0)}
    def attack(t):                            # two-fisted slam
        up = bump(t, 0, .65); down = bump(t, .5, 1)
        return {"body": (-14 * up + 10 * down, 0, 0, 0), "chest": (-14 * up + 14 * down, 0, 0, 0), "jaw": (30 * up, 0, 0, 0),
                "arm_r": (-140 * up - 25 * down, 0, 8 * up, 0), "arm_l": (-140 * up - 25 * down, 0, -8 * up, 0), "forearm_r": (-35 * up, 0, 0, 0), "forearm_l": (-35 * up, 0, 0, 0)}
    def throw(t):                             # scoop snow, wind up, throw
        scoop = bump(t, 0, .35); wind = bump(t, .25, .75); fling = bump(t, .65, 1)
        return {"chest": (22 * scoop - 8 * wind + 14 * fling, -28 * wind + 16 * fling, 0, 0), "head": (-10 * scoop, 16 * wind, 0, 0), "jaw": (26 * fling, 0, 0, 0),
                "arm_r": (10 * scoop - 160 * wind - 70 * fling, 0, 10 * wind, 0), "forearm_r": (-20 * scoop - 60 * wind, 0, 0, 0), "arm_l": (-35 * wind, 0, -12 * wind, 0)}
    def hurt(t):
        k = bump(t)
        return {"chest": (-9 * k, 6 * k, 0, 0), "head": (-16 * k, 12 * k, 0, 0), "jaw": (28 * k, 0, 0, 0), "arm_r": (0, 0, 10 * k, 0), "arm_l": (0, 0, -10 * k, 0)}
    def death(t):
        k = ramp(t, .7)
        return {"body": (30 * k, 0, 0, -8 * k), "chest": (28 * k, 0, 0, 0), "head": (16 * k, 24 * k, 0, 0), "jaw": (26 * k, 0, 0, 0),
                "arm_r": (-60 * k, 0, 24 * k, 0), "arm_l": (-60 * k, 0, -24 * k, 0), "leg_r": (40 * k, 0, 0, 0), "leg_l": (50 * k, 0, 0, 0)}
    return {"idle": (4.5, True, idle), "walk": (1.5, True, walk), "run": (0.75, True, run), "rest": (6.0, True, rest), "eat": (2.4, True, eat),
            "alert": (2.4, True, alert), "attack": (0.9, False, attack), "throw": (1.2, False, throw), "hurt": (0.35, False, hurt), "death": (1.1, "hold_on_last_frame", death)}

def write_anims(name, table, bones):
    known = {b["name"] for b in bones}; out = {}
    for state, (length, loop, fn) in table.items():
        n = max(10, int(length * 14)); tracks = {}
        for i in range(n + 1):
            t = i / n; time = f"{round(t * length, 4)}"
            for bone, (rx, ry, rz, dy) in fn(t).items():
                assert bone in known, f"{name}.{state}: hueso {bone}"
                e = tracks.setdefault(bone, {"rotation": {}, "position": {}})
                e["rotation"][time] = [round(rx, 2) + 0.0, round(ry, 2) + 0.0, round(rz, 2) + 0.0]
                e["position"][time] = [0, round(dy, 2) + 0.0, 0]
        for bone, e in tracks.items():
            for ch in ("rotation", "position"):
                if all(v == [0, 0, 0] for v in e[ch].values()):
                    del e[ch]
                else:
                    e[ch] = {k: {"vector": v, "easing": "catmullrom"} for k, v in e[ch].items()}
        out[f"animation.{name}.{state}"] = {"loop": loop, "animation_length": length, "bones": {b: e for b, e in tracks.items() if e}}
    json.dump({"format_version": "1.8.0", "animations": out}, open(f"{A}/geckolib/animations/entity/{name}.animation.json", "w"), separators=(",", ":"))

if __name__ == "__main__":
    for name, model, anims in (("guiltylowe", guiltylowe, a_guiltylowe), ("orthrus", orthrus, a_orthrus), ("snow_blight", snow_blight, a_snow_blight)):
        bones, pal, glows = model()
        th, n = build(name, bones, pal, glows)
        write_anims(name, anims(), bones)
        print(name, "cubos", n, "huesos", len(bones), "textura", TW, th, "animaciones", len(anims()))
