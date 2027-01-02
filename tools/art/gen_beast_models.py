#!/usr/bin/env python3
"""Large Mabeasts (GeckoLib): geo, animations, texture and glowmask for guiltylowe, orthrus and snow_blight. Own geometry and procedural
textures; nothing is copied. Bedrock space: y up (feet at 0), front = -z, pivots and cube corners absolute, box UV (integer cube sizes).
Rotations in degrees: x+ pitches the front down (a hanging leg swings back). Run from the project root; needs numpy and Pillow."""
import json, math, os, random, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import beast_detail
import beast_alex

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
    return beast_detail.build(name, bones, pal, glows, A)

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
            for bone, val in fn(t).items():
                rx, ry, rz, dy = val[:4]; sc_ = val[4] if len(val) > 4 else 1.0
                if bone not in known:
                    continue
                e = tracks.setdefault(bone, {"rotation": {}, "position": {}, "scale": {}})
                e["scale"][time] = [round(sc_, 3)] * 3
                e["rotation"][time] = [round(rx, 2) + 0.0, round(ry, 2) + 0.0, round(rz, 2) + 0.0]
                e["position"][time] = [0, round(dy, 2) + 0.0, 0]
        for bone, e in tracks.items():
            for ch in ("rotation", "position", "scale"):
                if all(v == ([1, 1, 1] if ch == "scale" else [0, 0, 0]) for v in e[ch].values()):
                    del e[ch]
                else:
                    e[ch] = {k: {"vector": v, "easing": "catmullrom"} for k, v in e[ch].items()}
        out[f"animation.{name}.{state}"] = {"loop": loop, "animation_length": length, "bones": {b: e for b, e in tracks.items() if e}}
    json.dump({"format_version": "1.8.0", "animations": out}, open(f"{A}/geckolib/animations/entity/{name}.animation.json", "w"), separators=(",", ":"))

# ------------------------------------------------------------------ small and forest Mabeasts
def quad_model(body, head, legs, extra=(), pivot_y=6, neck_z=-4, leg_x=3, leg_z=(-3, 4), leg_h=4, leg_w=2, mat="leg", paw="paw"):
    """Generic four-legged frame with its own cubes: bones body, head, jaw and leg_(f|b)_(r|l)(_low)."""
    bones = [B("root", None, (0, 0, 0)), B("body", "root", (0, pivot_y, 0), body), B("head", "body", (0, pivot_y + 1, neck_z), head)]
    for z, f in ((leg_z[0], "f"), (leg_z[1], "b")):
        for side, sf in ((-1, "_r"), (1, "_l")):
            n = "leg_" + f + sf; half = leg_h // 2
            x0 = leg_x * side - leg_w // 2
            bones.append(B(n, "body", (leg_x * side, leg_h, z), [C(mat, x0, half, z - leg_w // 2, leg_w, leg_h - half, leg_w)]))
            bones.append(B(n + "_low", n, (leg_x * side, half, z), [C(mat, x0, 1, z - leg_w // 2, leg_w, half - 1 if half > 1 else 1, leg_w), C(paw, x0, 0, z - leg_w // 2 - 1, leg_w, 1, leg_w + 1)]))
    return bones + list(extra)

def horned_mouse():
    bones = quad_model([C("fur", -3, 2, -3, 6, 5, 7), C("belly", -2, 1, -2, 4, 1, 5)],
        [C("fur", -2, 4, -7, 4, 4, 4), C("snout", -1, 4, -9, 2, 2, 2), C("nose", 0, 5, -10, 1, 1, 1), C("eye", -3, 6, -6, 1, 1, 1), C("eye", 2, 6, -6, 1, 1, 1),
         C("horn", 0, 8, -6, 1, 3, 1), C("ear", -4, 7, -5, 2, 3, 1), C("ear", 2, 7, -5, 2, 3, 1)], None, leg_x=2, leg_z=(-2, 3), leg_h=2, leg_w=1,
        extra=[B("tail1", "body", (0, 4, 4), [C("tail", 0, 3, 4, 1, 1, 4)], (15, 0, 0)), B("tail2", "tail1", (0, 4, 8), [C("tail", 0, 3, 8, 1, 1, 4)], (10, 0, 0))])
    pal = {"fur": (132, 104, 82), "belly": (206, 188, 164), "snout": (170, 140, 116), "nose": (210, 110, 110), "eye": (230, 40, 40), "horn": (222, 196, 100),
           "ear": (196, 140, 130), "leg": (112, 86, 68), "paw": (204, 150, 140), "tail": (190, 138, 126)}
    return bones, pal, {"eye"}

def possum():
    bones = quad_model([C("fur", -4, 3, -4, 8, 7, 9), C("belly", -3, 2, -3, 6, 1, 7), C("stripe", -1, 10, -4, 2, 1, 9)],
        [C("face", -3, 4, -9, 6, 5, 5), C("snout", -1, 4, -11, 2, 2, 2), C("nose", -1, 5, -12, 2, 1, 1), C("eye", -3, 7, -10, 2, 1, 1), C("eye", 1, 7, -10, 2, 1, 1),
         C("horn", 0, 9, -8, 1, 3, 1), C("stripe", -4, 9, -7, 2, 3, 1), C("stripe", 2, 9, -7, 2, 3, 1)], None, leg_x=3, leg_z=(-3, 4), leg_h=3,
        extra=[B("tail1", "body", (0, 5, 5), [C("tail", -1, 4, 5, 2, 2, 5)], (30, 0, 0)), B("tail2", "tail1", (0, 5, 10), [C("tail", 0, 4, 10, 1, 1, 5)], (25, 0, 0))])
    pal = {"fur": (150, 146, 150), "belly": (224, 218, 208), "stripe": (60, 56, 64), "face": (222, 218, 214), "snout": (232, 224, 218), "nose": (216, 120, 130),
           "eye": (255, 80, 60), "horn": (216, 190, 120), "leg": (74, 70, 78), "paw": (214, 160, 150), "tail": (200, 150, 144)}
    return bones, pal, {"eye"}

def benescy():
    bones = [B("root", None, (0, 0, 0)), B("body", "root", (0, 6, 0), [C("hide", -5, 3, -5, 10, 8, 10), C("hide", -4, 11, -4, 8, 2, 8), C("glow", -6, 5, -2, 1, 2, 2),
             C("glow", 5, 7, 1, 1, 2, 2), C("glow", -2, 7, 5, 2, 2, 1), C("glow", 1, 13, -1, 2, 1, 2), C("spine", -3, 13, 2, 1, 3, 1), C("spine", 2, 13, -3, 1, 3, 1), C("spine", 0, 13, 1, 1, 4, 1)]),
             B("head", "body", (0, 7, -5), [C("face", -3, 4, -8, 6, 5, 3), C("eye", -3, 7, -9, 1, 1, 1), C("eye", 2, 7, -9, 1, 1, 1), C("horn", -1, 9, -8, 2, 3, 2), C("tooth", -2, 4, -9, 1, 1, 1), C("tooth", 1, 4, -9, 1, 1, 1)])]
    for z, f in ((-3, "f"), (3, "b")):
        for side, sf in ((-1, "_r"), (1, "_l")):
            n = "leg_" + f + sf
            bones.append(B(n, "body", (4 * side, 3, z), [C("face", 4 * side - 1, 1, z - 1, 2, 3, 2)]))
            bones.append(B(n + "_low", n, (4 * side, 1, z), [C("tooth", 4 * side - 1, 0, z - 2, 2, 1, 3)]))
    pal = {"hide": (112, 66, 62), "face": (72, 44, 46), "glow": (255, 150, 40), "spine": (54, 34, 36), "eye": (255, 220, 70), "horn": (208, 184, 130), "tooth": (226, 214, 190)}
    return bones, pal, {"eye", "glow"}

def courtesan_bear():
    flowers = []
    rnd = random.Random(5)
    for x, y, z in ((-6, 16, -5), (2, 16, -2), (-3, 16, 3), (4, 16, 5), (-7, 13, 1), (6, 12, -3), (-2, 17, -1), (1, 16, 7), (-6, 14, 6), (5, 14, 2)):
        flowers += [C(rnd.choice(("petal", "petal2")), x, y, z, 3, 1, 3), C("pollen", x + 1, y + 1, z + 1, 1, 1, 1)]
    bones = quad_model([C("fur", -6, 7, -7, 12, 9, 15), C("fur", -5, 16, -6, 10, 1, 8), C("vine", -7, 12, -4, 1, 1, 9), C("vine", 6, 10, -2, 1, 1, 8)] + flowers,
        [C("fur", -4, 8, -13, 8, 7, 6), C("muzzle", -2, 8, -16, 4, 3, 3), C("nose", -1, 10, -17, 2, 1, 1), C("eye", -3, 12, -14, 1, 1, 1), C("eye", 2, 12, -14, 1, 1, 1),
         C("horn", 0, 15, -11, 1, 2, 1), C("fur", -5, 14, -10, 2, 3, 2), C("fur", 3, 14, -10, 2, 3, 2), C("petal", 1, 15, -9, 3, 1, 3), C("pollen", 2, 16, -8, 1, 1, 1),
         C("tooth", -2, 7, -16, 1, 1, 1), C("tooth", 1, 7, -16, 1, 1, 1)], None, pivot_y=11, neck_z=-7, leg_x=5, leg_z=(-4, 5), leg_h=8, leg_w=4, mat="fur", paw="claw")
    for b in bones:      # mace-like claws
        if b["name"].endswith("_low") and b["name"].startswith("leg_f"):
            x = -7 if "_r" in b["name"] else 3
            b["cubes"].append(C("claw", x, 0, -8, 4, 3, 3))
    pal = {"fur": (34, 30, 34), "muzzle": (86, 70, 66), "nose": (16, 12, 14), "eye": (255, 70, 60), "horn": (214, 190, 120), "petal": (232, 108, 162), "petal2": (240, 226, 240),
           "pollen": (250, 204, 60), "vine": (72, 118, 54), "claw": (168, 158, 140), "tooth": (232, 224, 200)}
    return bones, pal, {"eye"}

def abonsconda():
    bones = [B("root", None, (0, 0, 0)), B("body", "root", (0, 3, 0), [C("scale", -3, 0, -3, 6, 5, 6), C("belly", -2, 0, -3, 4, 1, 6), C("band", -3, 5, -1, 6, 1, 2)])]
    prev = "body"; z = 3
    for i in range(1, 6):
        w = 6 - i; bones.append(B(f"tail{i}", prev, (0, 2, z), [C("scale", -(w // 2), 0, z, w, max(1, w - 1), 5), C("band", -(w // 2), max(1, w - 1), z + 1, w, 1, 1)])); prev = f"tail{i}"; z += 5
    for side, sf in ((-1, "_r"), (1, "_l")):
        def c(mat, x, y, z_, w, h, d):
            return sc(side, C(mat, x, y, z_, w, h, d))
        bones += [B("neck" + sf, "body", (2 * side, 4, -3), [c("scale", -4, 2, -8, 3, 4, 5)], (-22, -16 * side, 0)),
                  B("neck2" + sf, "neck" + sf, (2.5 * side, 4, -8), [c("scale", -4, 2, -13, 3, 3, 5), c("belly", -4, 1, -13, 3, 1, 5)], (-16, 0, 0)),
                  B("head" + sf, "neck2" + sf, (2.5 * side, 4, -13), [c("scale", -5, 3, -19, 5, 3, 6), c("eye", -5, 5, -18, 1, 1, 1), c("eye", -1, 5, -18, 1, 1, 1),
                    c("horn", -3, 6, -16, 1, 2, 1), c("tooth", -4, 1, -19, 1, 2, 1), c("tooth", -2, 1, -19, 1, 2, 1)], (34, 0, 0)),
                  B("jaw" + sf, "head" + sf, (2.5 * side, 3, -14), [c("belly", -4, 2, -18, 3, 1, 5), c("tongue", -3, 2, -21, 1, 1, 3)])]
    pal = {"scale": (58, 84, 76), "belly": (172, 164, 120), "band": (30, 40, 44), "eye": (255, 196, 30), "horn": (200, 180, 120), "tooth": (232, 226, 204), "tongue": (180, 36, 60)}
    return bones, pal, {"eye"}

def misfortune_bird():
    bones = [B("root", None, (0, 0, 0)), B("body", "root", (0, 8, 0), [C("feather", -3, 5, -3, 6, 6, 8), C("breast", -2, 4, -3, 4, 2, 5)]),
             B("head", "body", (0, 11, -3), [C("feather", -2, 10, -6, 4, 4, 4), C("beak", -1, 10, -10, 2, 2, 4), C("eye", -3, 12, -5, 1, 1, 1), C("eye", 2, 12, -5, 1, 1, 1),
               C("crest", 0, 14, -5, 1, 3, 1), C("crest", 0, 14, -3, 1, 2, 2)]),
             B("tail1", "body", (0, 8, 5), [C("dark", -2, 7, 5, 4, 1, 6), C("eyespot", -1, 8, 8, 2, 1, 2)], (12, 0, 0))]
    for side, sf in ((-1, "_r"), (1, "_l")):
        bones += [B("wing" + sf, "body", (3 * side, 10, -1), [sc(side, C("feather", -9, 9, -3, 6, 1, 7))], (0, 0, -62 * -side)),
                  B("wing2" + sf, "wing" + sf, (9 * side, 10, -1), [sc(side, C("dark", -16, 9, -2, 7, 1, 6))], (0, 0, 8 * -side)),
                  B("leg" + sf, "body", (2 * side, 5, 1), [sc(side, C("beak", -2, 1, 0, 1, 4, 1))]),
                  B("foot" + sf, "leg" + sf, (2 * side, 1, 1), [sc(side, C("beak", -3, 0, -2, 3, 1, 3))])]
    pal = {"feather": (50, 40, 66), "breast": (108, 92, 124), "dark": (24, 18, 34), "beak": (196, 170, 88), "eye": (255, 60, 50), "crest": (146, 46, 70), "eyespot": (214, 214, 224)}
    return bones, pal, {"eye"}

# ------------------------------------------------------------------ generic animations by anatomy
def a_quad(tails=(), heavy=False, puff=False):
    T = lambda t, amp: tail(t, amp, list(tails))
    def table():
        def idle(t):
            return {"body": (0, 0, 0, 0.2 * S(t)), "head": (3 * S(t), 10 * S(t + .3), 0, 0), **T(t, 14)}
        def walk(t):
            return {**quad(t, 26, 26), "body": (0, 0, 2 * S(t) if heavy else 0, 0.3 * abs(CO(t))), "head": (3 * S(2 * t), 0, 0, 0), **T(t, 12)}
        def run(t):
            return {**gallop(t, 44, 38), "body": (7 * S(t), 0, 0, 1.2 * max(0.0, S(t))), "head": (-6 * S(t), 0, 0, 0), **T(t, 8)}
        def stalk(t):                               # perfectly still, curled: only breathing
            return {"body": (0, 0, 0, -2.5 + 0.1 * S(t)), "head": (24, 0, 0, 0), "leg_f_r": (-55, 0, 0, 0), "leg_f_l": (-55, 0, 0, 0), "leg_b_r": (55, 0, 0, 0), "leg_b_l": (55, 0, 0, 0)}
        def rest(t):
            return {"body": (0, 0, 0, -2 + 0.25 * S(t)), "head": (18, 20, 0, 0), "leg_f_r": (-70, 0, 0, 0), "leg_f_l": (-70, 0, 0, 0), "leg_b_r": (70, 0, 0, 0), "leg_b_l": (70, 0, 0, 0), **T(t, 4)}
        def eat(t):
            return {"head": (30 + 9 * S(4 * t), 6 * S(t), 0, 0), "body": (6, 0, 0, 0), **T(t, 10)}
        def alert(t):
            if puff:                                # inflates, trembling: the warning before the burst
                k = 1 + 0.55 * ramp(t, .8) + 0.04 * S(10 * t)
                return {"body": (0, 0, 0, 0.6 * ramp(t), k), "head": (-8, 0, 3 * S(9 * t), 0, 1 / (1 + 0.2 * ramp(t))), **T(t, 25)}
            return {"body": (-10, 0, 0, 0), "head": (-14, 14 * S(t), 0, 0), **T(t, 24)}
        def attack(t):
            k = bump(t)
            return {"body": (-14 * bump(t, 0, .5) + 9 * bump(t, .4, 1), 0, 0, 2 * k), "head": (-18 * bump(t, 0, .5) + 20 * bump(t, .45, 1), 0, 0, 0),
                    "leg_f_r": (-65 * k, 0, 0, 0), "leg_f_l": (-40 * k, 0, 0, 0)}
        def hurt(t):
            k = bump(t); return {"body": (-7 * k, 0, 8 * k, 0), "head": (-18 * k, 12 * k, 0, 0)}
        def death(t):
            k = ramp(t, .6)
            return {"body": (0, 0, 22 * k, -2 * k), "head": (24 * k, 0, 14 * k, 0), "leg_f_r": (-55 * k, 0, 0, 0), "leg_f_l": (-40 * k, 0, 0, 0), "leg_b_r": (55 * k, 0, 0, 0), "leg_b_l": (42 * k, 0, 0, 0)}
        return {"idle": (3.5, True, idle), "walk": (1.0, True, walk), "run": (0.5, True, run), "stalk": (4.0, True, stalk), "rest": (5.0, True, rest), "eat": (1.8, True, eat),
                "alert": (1.6, True, alert), "attack": (0.6, False, attack), "hurt": (0.3, False, hurt), "death": (0.9, "hold_on_last_frame", death)}
    return table

def a_serpent(names, heads=("_r", "_l"), neck="neck", segs=5):
    """Slithering chain tail1..tailN with one or two necks."""
    TL = [f"tail{i}" for i in range(1, segs + 1)]
    def table():
        def wave(t, amp):
            return {n: (0, amp * S(t - i * 0.17), 0, 0) for i, n in enumerate(TL)}
        def head(fn):
            out = {}
            for i, h in enumerate(heads):
                out.update(fn(h, i * 0.37))
            return out
        def idle(t):
            return {**wave(t, 7), **head(lambda h, p: {neck + h: (3 * S(t + p), 8 * S(t + p), 0, 0), "head" + h: (0, 10 * S(2 * t + p), 0, 0), "jaw" + h: (8 * max(0, S(3 * t + p)), 0, 0, 0)})}
        def walk(t):
            return {**wave(t, 22), "body": (0, 10 * S(t + .2), 0, 0), **head(lambda h, p: {neck + h: (0, -9 * S(t + p), 0, 0)})}
        def run(t):
            return {**wave(t, 34), "body": (0, 14 * S(t + .2), 0, 0), **head(lambda h, p: {neck + h: (10, -12 * S(t + p), 0, 0), "jaw" + h: (14, 0, 0, 0)})}
        def stalk(t):
            return {**wave(t, 3), **head(lambda h, p: {neck + h: (30, 0, 0, 0), "head" + h: (-24, 8 * S(t + p), 0, 0)})}
        def rest(t):
            out = {n: (0, 42, 0, 0) for n in TL}
            out.update(head(lambda h, p: {neck + h: (26 + S(t), 0, 0, 0), "head" + h: (-22, 0, 0, 0)})); return out
        def alert(t):
            return {**wave(t, 12), **head(lambda h, p: {neck + h: (-18 * ramp(t), 6 * S(3 * t + p), 0, 0), "jaw" + h: (30 * ramp(t), 0, 0, 0)})}
        def strike(t):
            k = bump(t)
            return head(lambda h, p: {neck + h: (30 * k, 0, 0, 0), "head" + h: (-24 * bump(t, 0, .5) + 12 * bump(t, .5, 1), 0, 0, 0), "jaw" + h: (48 * bump(t, 0, .7), 0, 0, 0)})
        def hurt(t):
            return {**wave(t, 20 * bump(t)), "body": (0, 0, 12 * bump(t), 0)}
        def death(t):
            k = ramp(t, .7); out = {n: (0, 30 * k * (1 if i % 2 else -1), 0, 0) for i, n in enumerate(TL)}
            out["body"] = (0, 0, 60 * k, 0); out.update(head(lambda h, p: {neck + h: (34 * k, 0, 0, 0), "jaw" + h: (24 * k, 0, 0, 0)})); return out
        return {"idle": (4.0, True, idle), "walk": (1.2, True, walk), "run": (0.6, True, run), "stalk": (3.0, True, stalk), "rest": (5.0, True, rest), "eat": (2.0, True, idle),
                "alert": (1.6, True, alert), "attack": (0.6, False, strike), "hurt": (0.35, False, hurt), "death": (1.0, "hold_on_last_frame", death)}
    return table

def a_bird():
    def wings(a, b):
        return {"wing_r": (0, 0, -a, 0), "wing_l": (0, 0, a, 0), "wing2_r": (0, 0, -b, 0), "wing2_l": (0, 0, b, 0)}
    def table():
        def idle(t):
            return {"head": (6 * S(2 * t), 30 * S(t), 0, 0), "body": (0, 0, 0, 0.2 * S(t)), "tail1": (5 * S(t), 0, 0, 0)}
        def walk(t):
            return {"leg_r": (30 * S(t), 0, 0, 0), "leg_l": (-30 * S(t), 0, 0, 0), "head": (10 * S(2 * t), 0, 0, 0), "body": (0, 0, 4 * S(t), 0.4 * abs(CO(t)))}
        def run(t):                                  # flight: wings open and flap, legs tucked
            return {**wings(-60 + 45 * S(t), -8 + 35 * S(t - .15)), "leg_r": (60, 0, 0, 0), "leg_l": (60, 0, 0, 0), "body": (8, 0, 0, 1.2 * S(t)), "head": (-8, 0, 0, 0), "tail1": (-10, 0, 0, 0)}
        def rest(t):
            return {"body": (0, 0, 0, -3 + 0.2 * S(t)), "head": (22, 100, 0, 0), "leg_r": (-70, 0, 0, 0), "leg_l": (-70, 0, 0, 0)}
        def eat(t):
            return {"body": (20, 0, 0, 0), "head": (28 + 18 * abs(S(3 * t)), 0, 0, 0)}
        def alert(t):
            return {**wings(-30 * ramp(t) + 10 * S(6 * t), 0), "head": (-18 + 10 * S(5 * t), 0, 0, 0), "tail1": (-24, 0, 0, 0)}
        def attack(t):
            k = bump(t); return {**wings(-55 * k, -20 * k), "head": (36 * k, 0, 0, 0), "body": (12 * k, 0, 0, 2 * k)}
        def hurt(t):
            k = bump(t); return {**wings(-35 * k, 0), "body": (-10 * k, 0, 10 * k, 0)}
        def death(t):
            k = ramp(t, .6); return {**wings(-20 * k, 20 * k), "body": (0, 0, 75 * k, -3 * k), "head": (30 * k, 0, 0, 0)}
        return {"idle": (4.0, True, idle), "walk": (0.7, True, walk), "run": (0.45, True, run), "rest": (5.0, True, rest), "eat": (1.6, True, eat),
                "alert": (1.4, True, alert), "attack": (0.5, False, attack), "hurt": (0.3, False, hurt), "death": (0.8, "hold_on_last_frame", death)}
    return table

LOT2 = [("horned_mouse", horned_mouse, a_quad(("tail1", "tail2"))), ("possum", possum, a_quad(("tail1", "tail2"), puff=True)),
        ("benescy", benescy, a_quad(puff=True)), ("courtesan_bear", courtesan_bear, a_quad(heavy=True)),
        ("abonsconda", abonsconda, a_serpent(None)), ("misfortune_bird", misfortune_bird, a_bird())]
MODELS = [("guiltylowe", guiltylowe, a_guiltylowe), ("orthrus", orthrus, a_orthrus), ("snow_blight", snow_blight, a_snow_blight)] + LOT2

import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import beast_originals
import types
MODELS += beast_originals.build_all(types.SimpleNamespace(**globals()))

# ------------------------------------------------------------------ Augria
def a_worm():
    """The sandworm is a huge arch: small angles move the mouth by blocks. "rise" is it coming out of the sand."""
    SEG = ["seg1", "seg2", "seg3", "seg4"]
    def jaws(a):
        return {"jaw_n": (-a, 0, 0, 0), "jaw_s": (a, 0, 0, 0), "jaw_w": (0, 0, a, 0), "jaw_e": (0, 0, -a, 0)}
    def sway(t, x, z):
        return {n: (x * S(t - i * .16), 0, z * CO(t - i * .16), 0) for i, n in enumerate(SEG)}
    def bend(a, b, c, d):
        return {"seg1": (a, 0, 0, 0), "seg2": (b, 0, 0, 0), "seg3": (c, 0, 0, 0), "seg4": (d, 0, 0, 0)}
    def table():
        def idle(t):
            return {**sway(t, 1.2, 1.6), "maw": (3 * S(t), 0, 0, 0), **jaws(8 * S(2 * t))}
        def walk(t):
            return {**sway(t, 3, 2.5), **jaws(6)}
        def run(t):
            return {**sway(t, 5, 3), **jaws(12)}
        def rest(t):
            return {**bend(-6, 12 + S(t), 20, 16), **jaws(-16)}
        def eat(t):
            return {**bend(0, 10, 16, 14), **jaws(-10 + 18 * abs(S(3 * t)))}
        def alert(t):
            return {**sway(t, 2, 1), "maw": (-14 * ramp(t), 0, 4 * S(9 * t), 0), **jaws(28 * ramp(t))}
        def rise(t):
            k = ramp(t, .9); return {"body": (0, 0, 0, 0), "seg1": (-18 * (1 - k), 0, 0, -230 * (1 - k)), **jaws(30 * k)}
        def attack(t):
            up, hit = bump(t, 0, .45), bump(t, .35, 1)
            return {"seg1": (-6 * up + 6 * hit, 0, 0, 0), "seg2": (-8 * up + 12 * hit, 0, 0, 0), "seg3": (-8 * up + 16 * hit, 0, 0, 0), "seg4": (14 * hit, 0, 0, 0), "maw": (10 * hit, 0, 0, 0), **jaws(40 * up - 16 * hit)}
        def hurt(t):
            k = bump(t); return {"seg2": (-4 * k, 0, 3 * k, 0), "seg4": (-5 * k, 0, -3 * k, 0), **jaws(22 * k)}
        def death(t):
            k = ramp(t, .8); return {**bend(8 * k, 22 * k, 30 * k, 26 * k), "body": (0, 0, 0, 0), **jaws(-16 * k)}
        return {"idle": (6.0, True, idle), "walk": (2.4, True, walk), "run": (1.4, True, run), "rest": (7.0, True, rest), "eat": (2.4, True, eat), "alert": (1.8, True, alert),
                "rise": (1.6, False, rise), "attack": (1.4, False, attack), "hurt": (0.4, False, hurt), "death": (2.4, "hold_on_last_frame", death)}
    return table

def a_extra(base, extra):
    """A quadruped set plus the motion of the bones that set does not know (wings, arms)."""
    def table():
        out = {}
        for state, (length, loop, fn) in base().items():
            out[state] = (length, loop, lambda t, fn=fn, state=state: {**fn(t), **extra(state, t)})
        return out
    return table

def mole_wings(state, t):
    amp, speed, lift = {"run": (26, 1, 10), "walk": (10, 1, 0), "alert": (8, 6, 26), "attack": (30, 1, 20), "death": (0, 0, -30), "rest": (2, 1, -24)}.get(state, (6, 1, 0))
    k = bump(t) if state == "attack" else ramp(t, .6) if state == "death" else 1.0
    return {f"wing{i}{s}": (0, 0, (lift * k + amp * S(speed * t - i * .15)) * sg, 0) for i in (1, 2, 3) for s, sg in (("_r", -1), ("_l", 1))}

def king_arms(state, t):
    if state == "attack":
        k, hit = bump(t, 0, .55), bump(t, .45, 1)
        x = -70 * k + 16 * hit
        return {"arm_r": (x, 0, 0, 0), "arm_l": (x, 0, 0, 0), "arm_r_low": (-20 * k, 0, 0, 0), "arm_l_low": (-20 * k, 0, 0, 0), "torso": (-10 * k + 22 * hit, 0, 0, 0), "jaw": (26 * bump(t), 0, 0, 0)}
    if state == "death":
        k = ramp(t, .7); return {"arm_r": (-30 * k, 0, 0, 0), "arm_l": (20 * k, 0, 0, 0), "torso": (26 * k, 0, 10 * k, 0), "jaw": (20 * k, 0, 0, 0)}
    swing = {"walk": 22, "run": 38}.get(state, 4)
    mouth = 20 * abs(S(3 * t)) if state == "eat" else 22 * ramp(t, .4) if state == "alert" else 5 * max(0.0, S(t))
    return {"arm_r": (swing * S(t), 0, 0, 0), "arm_l": (-swing * S(t), 0, 0, 0), "torso": (2 * S(t), 0, 0, 0), "jaw": (mouth, 0, 0, 0)}

def a_bear():
    """The Courtesan Bear stands on two legs; "stalk" is it crouched among its own flowers."""
    def pose(arm, leg, low=0.0, fore=0.0):
        arm, fore = arm * 0.6, fore * 0.6          # the forearms are enormous: they move less
        return {"arm_r": (arm, 0, 0, 0), "arm_l": (arm, 0, 0, 0), "arm_r_low": (fore, 0, 0, 0), "arm_l_low": (fore, 0, 0, 0),
                "leg_r": (leg, 0, 0, 0), "leg_l": (leg, 0, 0, 0), "leg_r_low": (low, 0, 0, 0), "leg_l_low": (low, 0, 0, 0)}
    def steps(t, sw, knee, arm):
        return {"leg_r": (sw * S(t), 0, 0, 0), "leg_l": (-sw * S(t), 0, 0, 0), "leg_r_low": (knee * max(0.0, CO(t)), 0, 0, 0), "leg_l_low": (knee * max(0.0, -CO(t)), 0, 0, 0),
                "arm_r": (-arm * S(t), 0, 0, 0), "arm_l": (arm * S(t), 0, 0, 0)}
    def table():
        def idle(t):
            return {**pose(2 * S(t), 0), "body": (0, 0, 0, 0.35 * S(t)), "head": (3 * S(t), 12 * S(t + .3), 0, 0)}
        def walk(t):
            return {**steps(t, 26, 30, 18), "body": (3, 0, 4 * S(t), 0.6 * abs(CO(t))), "head": (3 * S(2 * t), 0, -3 * S(t), 0)}
        def run(t):
            return {**steps(t, 42, 44, 40), "body": (18 + 3 * S(2 * t), 0, 3 * S(t), 1.4 * abs(S(t))), "head": (-14, 0, 0, 0)}
        def stalk(t):
            return {**pose(-42, -70, 100, -34), "body": (34, 0, 0, -12 + 0.15 * S(t)), "head": (30, 0, 0, 0)}
        def rest(t):
            return {**pose(-30, -82, 6), "body": (10, 0, 0, -9 + 0.3 * S(t)), "head": (16, 14, 0, 0)}
        def eat(t):
            return {**pose(-62 + 7 * S(4 * t), 0, 0, -50), "head": (20 + 8 * S(4 * t), 0, 0, 0), "body": (10, 0, 0, 0)}
        def alert(t):
            k = ramp(t, .4)
            return {**pose(-125 * k, 0, 0, -20 * k), "body": (-8 * k, 0, 0, 0), "head": (-22 * k, 8 * S(7 * t), 0, 0)}
        def attack(t):
            up, hit = bump(t, 0, .55), bump(t, .45, 1)
            return {**pose(-140 * up + 10 * hit, 0, 0, -24 * up), "body": (-12 * up + 26 * hit, 0, 0, 0), "head": (-12 * up + 18 * hit, 0, 0, 0)}
        def hurt(t):
            k = bump(t); return {"body": (-9 * k, 0, 7 * k, 0), "head": (-16 * k, 12 * k, 0, 0), **pose(14 * k, 0)}
        def death(t):
            k = ramp(t, .7); return {**pose(-30 * k, -40 * k, 50 * k), "body": (80 * k, 0, 8 * k, -10 * k), "head": (16 * k, 0, 12 * k, 0)}
        return {"idle": (4.0, True, idle), "walk": (1.3, True, walk), "run": (0.7, True, run), "stalk": (4.0, True, stalk), "rest": (5.0, True, rest), "eat": (1.8, True, eat),
                "alert": (1.6, True, alert), "attack": (0.8, False, attack), "hurt": (0.3, False, hurt), "death": (1.0, "hold_on_last_frame", death)}
    return table

MODELS = [(n, m, a_bear()) if n == "courtesan_bear" else (n, m, a) for n, m, a in MODELS]
MODELS += [("sandworm", None, a_worm()), ("feathered_mole", None, a_extra(a_quad(("tail1",), heavy=True), mole_wings)), ("hungry_horse_king", None, a_extra(a_quad(("tail1",), heavy=True), king_arms))]

# ------------------------------------------------------------------ special Mabeasts
def a_legs(pairs, extra):
    """Alternating gait for leg{i}_r/_l plus whatever else the creature moves (extra)."""
    legs = [(f"leg{i + 1}{sf}", (i + (sf == "_l")) % 2 * 0.5, -1 if sf == "_r" else 1) for i in range(pairs) for sf in ("_r", "_l")]
    def table():
        def state(name, sweep, lift, speed=1.0):
            def f(t):
                out = {n: (0, sweep * S(speed * t + ph) * side, lift * max(0.0, CO(speed * t + ph)) * -side, 0) for n, ph, side in legs} if sweep else {}
                return {**out, **extra(name, t)}
            return f
        return {"idle": (3.0, True, state("idle", 0, 0)), "walk": (1.0, True, state("walk", 14, 10)), "run": (0.6, True, state("run", 22, 16)), "rest": (5.0, True, state("rest", 0, 0)),
                "eat": (1.8, True, state("eat", 0, 0)), "alert": (1.4, True, state("alert", 0, 0)), "attack": (0.9, False, state("attack", 0, 0)), "hurt": (0.3, False, state("hurt", 0, 0)),
                "death": (1.2, "hold_on_last_frame", state("death", 0, 0))}
    return table

def scorpion_parts(state, t):
    T = [f"tail{i}" for i in range(1, 7)]
    sway = {n: (1.5 * S(t - i * .1), 3 * S(t - i * .15), 0, 0) for i, n in enumerate(T)}
    snap = 7 * max(0.0, S(3 * t))
    out = {**sway, "claw_r": (0, snap, 0, 0), "claw_l": (0, -snap, 0, 0)}
    if state == "alert":
        k = ramp(t, .4); out.update({"pincer_r": (-18 * k, 12 * k, 0, 0), "pincer_l": (-18 * k, -12 * k, 0, 0), "body": (-8 * k, 0, 0, 2 * k), "stinger": (12 * S(8 * t), 0, 0, 0)})
    if state == "attack":
        up, hit = bump(t, 0, .45), bump(t, .35, 1)
        out.update({n: (-6 * up + 11 * hit, 0, 0, 0) for n in T}); out.update({"pincer_r": (0, 26 * hit, 0, 0), "pincer_l": (0, -26 * hit, 0, 0), "body": (6 * hit, 0, 0, 0), "stinger": (30 * hit, 0, 0, 0)})
    if state == "rest":
        out["body"] = (0, 0, 0, -4)
    if state == "death":
        k = ramp(t, .7); out.update({n: (14 * k, 0, 0, 0) for n in T}); out["body"] = (0, 0, 14 * k, -7 * k)
    return out

def centipede_parts(state, t):
    sway = {f"seg{i}": (0, 3 * S(t - i * .14) if state in ("walk", "run") else 0.8 * S(t - i * .14), 0, 0) for i in range(1, 7)}
    out = {**sway, "head": (3 * S(2 * t), 8 * S(t), 0, 0), "tail1": (0, 10 * S(t - .9), 0, 0), "body": (0, 0, 0, 0.5 * abs(S(2 * t)) if state in ("walk", "run") else 0.3 * S(t))}
    if state == "attack":
        out["head"] = (-24 * bump(t, 0, .5) + 30 * bump(t, .45, 1), 0, 0, 0)
    if state == "rest":
        out["body"] = (0, 0, 0, -5)
    if state == "death":
        k = ramp(t, .7); out["body"] = (0, 0, 30 * k, -7 * k)
    return out

MODELS += [("great_rabbit", None, a_quad()), ("crimson_scorpion", None, a_legs(4, scorpion_parts)), ("coffin_centipede", None, a_legs(6, centipede_parts)),
           ("black_serpent", None, a_serpent(None, heads=("",), segs=8))]

if __name__ == "__main__":
    for name, model, anims in MODELS:
        if name in beast_alex.MODELS:                      # hand-built in the approved style
            bones, th, n = beast_alex.build(name, A)
        else:
            bones, pal, glows = model()
            th, n = build(name, bones, pal, glows)
        write_anims(name, anims(), bones)
        print(name, "cubos", n, "huesos", len(bones), "textura", TW, th, "animaciones", len(anims()))
