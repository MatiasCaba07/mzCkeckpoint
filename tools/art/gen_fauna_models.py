#!/usr/bin/env python3
"""Fauna models: writes FaunaLayout.java (cube geometry + UV + rest rotations) and one texture per species (2 px per unit, 64 wide).
Conventions as gen_mabeast_models.py: y down, ground y=24, front = -z, part offsets RELATIVE to the parent pivot. P() takes absolute pivots (valid under
unrotated parents), R() takes relative ones. A cube is (mat, x, y, z, w, h, d), sizes multiples of 0.5. Run from the project root.
Textures are procedural (palette + noise + per-species markings); nothing is copied from any other work."""
import math, numpy as np
from PIL import Image
S = 2; W = 64; WID = {"land_dragon": 128, "water_dragon": 128, "diana_black": 128, "diana_scarlet": 128, "diana_desert": 128}
DRAGONS = ("land_dragon", "water_dragon")
DIANAS = ("diana_black", "diana_scarlet", "diana_desert")
J = "src/main/java/com/mzcheckpoint/fauna"; A = "src/main/resources/assets/mzcheckpoint/textures/entity"
ABS = {}
def P(name, parent, p, cubes, rot=(0, 0, 0)):
    ab = ABS.get(parent, (0, 0, 0)); ABS[name] = p
    return (name, parent, tuple(p[i] - ab[i] for i in range(3)), rot, cubes)
def R(name, parent, rel, cubes, rot=(0, 0, 0)): return (name, parent, rel, rot, cubes)
M = {}; PAL = {}; GLOW = {}   # GLOW[species] = set of materials drawn into the emissive overlay

# ------------------------------------------------------------------ FOREST DEER (long legs, neck, small antlers, white spots on the back)
ABS.clear()
def dleg(n, x, z, w, y=13):
    return [P(n, "", (x, y, z), [("fur", -w / 2, 0, -w / 2, w, 5.5, w)]), R(n + "_low", n, (0, 5.5, 0), [("leg", -1, 0, -1, 2, 4.5, 2), ("hoof", -1.25, 4.5, -1.25, 2.5, 1, 2.5)])]
M["forest_deer"] = [
    P("body", "", (0, 10, 0), [("fur", -3, -3, -6, 6, 6, 12), ("belly", -2.5, 2.5, -5.5, 5, 1, 11)]),
    R("tail", "body", (0, -2.5, 6), [("tailtip", -1, 0, 0, 2, 3, 1.5)], (0.3, 0, 0)),
    R("neck", "body", (0, -2, -5.5), [("fur", -1.5, -7, -1.5, 3, 7, 3)], (0.55, 0, 0)),
    R("head", "neck", (0, -7, 0), [("fur", -2, -2.5, -2.5, 4, 4, 4), ("snout", -1.5, -0.5, -6, 3, 2.5, 3.5), ("nose", -1, -0.5, -6.5, 2, 1.5, 0.5)]),
    R("ear_r", "head", (-2, -2, 0), [("ear", -1, -2.5, -0.5, 2, 2.5, 1)], (0, 0, -0.6)), R("ear_l", "head", (2, -2, 0), [("ear", -1, -2.5, -0.5, 2, 2.5, 1)], (0, 0, 0.6)),
    R("antler_r", "head", (-1.2, -2.5, 0.5), [("antler", -0.5, -4, -0.5, 1, 4, 1)], (-0.2, 0, -0.25)), R("antler_r2", "antler_r", (0, -4, 0), [("antler", -0.5, -3, -0.5, 1, 3, 1)], (-0.5, 0, -0.5)),
    R("antler_l", "head", (1.2, -2.5, 0.5), [("antler", -0.5, -4, -0.5, 1, 4, 1)], (-0.2, 0, 0.25)), R("antler_l2", "antler_l", (0, -4, 0), [("antler", -0.5, -3, -0.5, 1, 3, 1)], (-0.5, 0, 0.5)),
] + dleg("leg_fl", -2, -4.5, 2.5) + dleg("leg_fr", 2, -4.5, 2.5) + dleg("leg_bl", -2, 4.5, 3) + dleg("leg_br", 2, 4.5, 3)
PAL["forest_deer"] = {"fur": (142, 98, 62), "belly": (216, 192, 152), "tailtip": (236, 226, 204), "ear": (150, 106, 72), "snout": (176, 134, 96), "nose": (36, 26, 26), "antler": (198, 178, 134), "leg": (112, 78, 52), "hoof": (40, 34, 32)}

# ------------------------------------------------------------------ MOSS HARE (long ears, big hind legs, moss patch on the back)
ABS.clear()
M["moss_hare"] = [
    P("body", "", (0, 19, 0), [("fur", -2, -2, -3.5, 4, 4, 7), ("moss", -1.5, -2.5, -1.5, 3, 0.5, 4), ("belly", -1.5, 1.5, -3, 3, 1, 6)]),
    R("tail", "body", (0, -1, 3.5), [("tailtip", -1, -1, 0, 2, 2, 1.5)]),
    R("head", "body", (0, -0.5, -3.5), [("fur", -1.75, -1.75, -3, 3.5, 3.5, 3.5), ("snout", -1, 0, -4, 2, 1.5, 1.5), ("nose", -0.5, 0.25, -4.5, 1, 0.5, 0.5)]),
    R("ear_r", "head", (-1, -1.75, -1.5), [("ear", -0.75, -5.5, -0.5, 1.5, 5.5, 1)], (-0.15, 0, -0.2)), R("ear_l", "head", (1, -1.75, -1.5), [("ear", -0.75, -5.5, -0.5, 1.5, 5.5, 1)], (-0.15, 0, 0.2)),
    P("leg_fl", "", (-1.25, 20, -2.5), [("fur", -0.75, 0, -0.75, 1.5, 4, 1.5)]), P("leg_fr", "", (1.25, 20, -2.5), [("fur", -0.75, 0, -0.75, 1.5, 4, 1.5)]),
    P("leg_bl", "", (-2.25, 19, 2), [("fur", -1, -1, -1.5, 2, 3.5, 3.5)]), R("leg_bl_low", "leg_bl", (0, 2.5, 0.5), [("leg", -0.75, 0, -0.75, 1.5, 2.5, 1.5), ("paw", -1, 2, -2.5, 2, 0.5, 3)]),
    P("leg_br", "", (2.25, 19, 2), [("fur", -1, -1, -1.5, 2, 3.5, 3.5)]), R("leg_br_low", "leg_br", (0, 2.5, 0.5), [("leg", -0.75, 0, -0.75, 1.5, 2.5, 1.5), ("paw", -1, 2, -2.5, 2, 0.5, 3)]),
]
PAL["moss_hare"] = {"fur": (150, 140, 120), "moss": (74, 112, 60), "belly": (222, 214, 196), "tailtip": (240, 236, 224), "snout": (190, 176, 160), "nose": (196, 120, 130), "ear": (118, 104, 92), "leg": (126, 114, 98), "paw": (96, 86, 76)}

# ------------------------------------------------------------------ STRIPED PARTRIDGE (plump ground bird, striped back, fan tail)
ABS.clear()
M["striped_partridge"] = [
    P("body", "", (0, 16, 0), [("plume", -2.5, -2.5, -3.5, 5, 5, 7), ("belly", -2, 1.5, -3, 4, 1.5, 6)]),
    R("tail", "body", (0, -1, 3.5), [("tailfan", -2, -1, 0, 4, 1, 4)], (0.35, 0, 0)),
    R("neck", "body", (0, -1.5, -3), [("plume", -1, -3, -1, 2, 3, 2)]),
    R("head", "neck", (0, -3, 0), [("plume", -1.5, -3, -1.5, 3, 3, 3), ("beak", -0.5, -1.5, -3, 1, 1, 1.5)]),
    R("wing_r", "body", (-2.5, -1.5, -1), [("wing", -0.5, 0, 0, 1, 3, 5)]), R("wing_l", "body", (2.5, -1.5, -1), [("wing", -0.5, 0, 0, 1, 3, 5)]),
    P("leg_l", "", (-1.5, 19, 0), [("leg", -0.5, 0, -0.5, 1, 4.5, 1), ("foot", -1, 4, -2, 2, 0.5, 2.5)]), P("leg_r", "", (1.5, 19, 0), [("leg", -0.5, 0, -0.5, 1, 4.5, 1), ("foot", -1, 4, -2, 2, 0.5, 2.5)]),
]
PAL["striped_partridge"] = {"plume": (150, 112, 78), "belly": (212, 196, 168), "tailfan": (122, 82, 56), "beak": (210, 150, 60), "wing": (110, 78, 56), "leg": (206, 150, 70), "foot": (206, 150, 70)}

# ------------------------------------------------------------------ ASH FOX (slender, big ears, bushy ash-white tipped tail)
ABS.clear()
def fleg(n, x, z):
    return [P(n, "", (x, 18, z), [("fur", -1, 0, -1, 2, 3, 2)]), R(n + "_low", n, (0, 3, 0), [("sock", -0.75, 0, -0.75, 1.5, 2, 1.5), ("paw", -1, 1.5, -1.5, 2, 0.5, 2.5)])]
M["ash_fox"] = [
    P("body", "", (0, 16.5, 0), [("fur", -2, -2, -5, 4, 4, 9), ("belly", -1.5, 1.5, -4.5, 3, 0.5, 8)]),
    R("tail", "body", (0, -0.5, 4), [("fur", -1.5, -1.5, 0, 3, 3, 5), ("tailtip", -1.25, -1.25, 5, 2.5, 2.5, 2.5)], (0.6, 0, 0)),
    R("head", "body", (0, -0.5, -5), [("fur", -2, -2, -3, 4, 3.5, 3.5), ("snout", -1, 0, -5.5, 2, 1.5, 2.5), ("nose", -0.5, 0, -6, 1, 1, 0.5)]),
    R("ear_r", "head", (-1.5, -2, -0.5), [("ear", -1, -3, -0.5, 2, 3, 1)], (0, 0, -0.2)), R("ear_l", "head", (1.5, -2, -0.5), [("ear", -1, -3, -0.5, 2, 3, 1)], (0, 0, 0.2)),
] + fleg("leg_fl", -1.5, -3.5) + fleg("leg_fr", 1.5, -3.5) + fleg("leg_bl", -1.5, 3) + fleg("leg_br", 1.5, 3)
PAL["ash_fox"] = {"fur": (122, 120, 126), "belly": (214, 210, 206), "tailtip": (232, 230, 228), "snout": (170, 166, 168), "nose": (20, 20, 24), "ear": (70, 68, 74), "sock": (58, 56, 62), "paw": (34, 32, 36)}

# ------------------------------------------------------------------ LAND DRAGON (bipedal feathered runner: digitigrade legs, small clawed arms, long S-neck, beaked head, feather crest and tail plume; leather harness always on, saddle on its own bone)
# The saddle bone ("saddle") is hidden by the renderer when the dragon is not saddled (BoneSnapshot#skipRender). Rest-pose rotations build the digitigrade legs:
# thigh -0.55 (knee forward), shin +1.05 (net +0.5, back), metatarsus -0.9 (net -0.4, forward), foot +0.4 (net 0, flat). Hip pivot y=8 puts the toes on the ground (y=24).
ABS.clear()
def F(x, y, z, w, h, d, tip="+z", col="dark", n=1, rot=None):
    """A feather tuft: a zero-thickness plane (one of w/h/d is 0) with a cut-out outline. tip = where the points go; n = feathers side by side."""
    c = (f"~{col}|{tip}|{n}", x, y, z, w, h, d)
    return c + (rot, (0, 0, 0)) if rot else c
def leaves(x, y, z, specs, length, width=3):
    """A compact cluster: specs = (pitch, yaw, colour, length factor). Flat and upright leaves alternate so the tuft has volume from any side."""
    out = []
    for i, (pitch, yaw, col, k) in enumerate(specs):
        ln = round(length * k * 2) / 2
        if i % 2: out.append(F(x, y - width / 2, z, 0, width, ln, "+z", col, 1, (pitch, yaw, 0)))
        else: out.append(F(x - width / 2, y, z, width, 0, ln, "+z", col, 1, (pitch, yaw, 0)))
    return out
def dleg_biped(n, x):
    s = 1 if x > 0 else -1
    return [P(n, "", (x, 8, 4), [("scale", -1.75, -1.5, -2.5, 3.5, 5, 5.5), ("scale", -1.5, 2, -2, 3, 5, 4), ("scale", s * 0.5 - 1.25, -2.5, -2, 2.5, 5, 4.5)], (-0.55, 0, 0)),
            R(n + "_low", n, (0, 6, 0), [("scale", -1, 0, -1.25, 2, 7, 2.5), ("scale", -1.25, -0.5, -1.5, 2.5, 2.5, 3)], (1.05, 0, 0)),
            R(n + "_meta", n + "_low", (0, 7, 0), [("leg", -0.75, 0, -0.75, 1.5, 5, 1.5), ("leather", -1.25, 1, -1.25, 2.5, 3, 2.5), ("brass", -1.5, 1.5, -1.5, 3, 0.5, 3), ("brass", -1.5, 3, -1.5, 3, 0.5, 3)], (-0.9, 0, 0)),
            R(n + "_foot", n + "_meta", (0, 5, 0), [("leg", -1.25, -1.5, -1.5, 2.5, 1.5, 2.5), ("leg", -2.25, -1, -4.5, 1, 1, 4), ("leg", -0.5, -1.5, -5, 1, 1.5, 4), ("leg", 1.25, -1, -4.5, 1, 1, 4),
                                                  ("claw", -2.25, -0.5, -5.5, 1, 0.5, 1), ("claw", -0.5, -0.5, -6, 1, 0.5, 1), ("claw", 1.25, -0.5, -5.5, 1, 0.5, 1), ("claw", -0.25, -2.5, 0.5, 0.5, 1.5, 1.5)], (0.4, 0, 0))]
def darm(n, x, rz):
    return [R(n, "body", (x, -1.5, -7), [("scale", -1.25, -1, -1.25, 2.5, 3, 2.5), ("scale", -0.75, 1, -0.75, 1.5, 3.5, 1.5)], (0.25, 0, rz)),
            R(n + "_low", n, (0, 4, 0), [("scale", -0.75, -0.5, -0.75, 1.5, 4.5, 1.5), ("scale", -1, 3.5, -1, 2, 1.5, 2),
                                         ("claw", -1.25, 4.5, -1.25, 0.5, 2, 0.5), ("claw", -0.25, 5, -1.25, 0.5, 2, 0.5), ("claw", 0.75, 4.5, -1.25, 0.5, 2, 0.5),
                                         ("claw", -1.25, 6, -0.75, 0.5, 0.5, 1), ("claw", -0.25, 6.5, -0.75, 0.5, 0.5, 1), ("claw", 0.75, 6, -0.75, 0.5, 0.5, 1)], (-1.55, 0, 0))]
M["land_dragon"] = [
    P("body", "", (0, 6.5, 0), [
        # deep chest, narrower waist, round hips: a runner's silhouette instead of one block
        ("scale", -3.5, -4, -9, 7, 8, 8), ("scale", -3, -4.5, -8, 6, 9, 6), ("scale", -3, -3.5, -1, 6, 6, 6), ("scale", -3.5, -4, 4, 7, 7.5, 6), ("scale", -2.5, -3, -10.5, 5, 6, 1.5),
        ("belly", -3, 3, -8.5, 6, 1.5, 7.5), ("belly", -2.5, 2, -1, 5, 1, 6), ("belly", -2.5, 3, 4.5, 5, 1, 5), ("belly", -2, -1.5, -11, 4, 5.5, 0.5),
        ("leather", -3.75, -2, -9.25, 7.5, 1, 0.5), ("leather", -3.75, -2, -9, 0.5, 1, 6), ("leather", 3.25, -2, -9, 0.5, 1, 6), ("brass", -0.75, -2.25, -11.5, 1.5, 1.5, 0.5),
        ("belly", -4, 0, -8.5, 0.5, 4, 7), ("belly", 3.5, 0, -8.5, 0.5, 4, 7), ("belly", -3.5, 0.5, -1, 0.5, 2.5, 5.5), ("belly", 3, 0.5, -1, 0.5, 2.5, 5.5), ("belly", -4, 1.5, 4.5, 0.5, 2, 5), ("belly", 3.5, 1.5, 4.5, 0.5, 2, 5)]),
    R("mane", "body", (0, -4.5, 5), leaves(0, -0.5, -1, [(30, 0, "brown", 1.0), (42, -10, "smoke", 0.85), (16, 14, "smoke", 0.9), (16, -22, "dark", 0.8), (6, 24, "dark", 0.75), (55, 8, "dark", 0.7)], 7), (-0.1, 0, 0)),
    R("neck", "body", (0, -2.5, -8), [("scale", -1.75, -7, -1.5, 3.5, 7.5, 3.5), ("scale", -2.25, -3, -2, 4.5, 4, 4.5), ("belly", -1.25, -6.5, -2, 2.5, 6.5, 0.5), ("belly", -1.5, -2.5, -2.5, 3, 3.5, 0.5), ("belly", -2, -6, -1.75, 0.5, 6, 1.5), ("belly", 1.5, -6, -1.75, 0.5, 6, 1.5),
                                      ("leather", -2, -6, -1.5, 0.5, 5.5, 1), ("leather", 1.5, -6, -1.5, 0.5, 5.5, 1)], (0.5, 0, 0)),
    R("neck2", "neck", (0, -7, 0), [("scale", -1.5, -6.5, -1.25, 3, 7, 3), ("belly", -1, -6, -1.75, 2, 6, 0.5)], (-0.35, 0, 0)),
    R("head", "neck2", (0, -6, 0), [("scale", -2, -2.5, -3, 4, 4.5, 6), ("scale", -1.5, -1, -7.5, 3, 2.5, 4.5), ("scale", -1, -0.5, -10, 2, 1.5, 2.5), ("beak", -0.5, 0, -11, 1, 2, 1.5),
                                    # leather headgear with brow guard and gold ring for the reins
                                    ("leather", -2, -3, -3, 4, 1, 4), ("leather", -1.5, -2, -5.5, 3, 1, 2.5), ("leather", -0.75, -1.5, -7.5, 1.5, 0.5, 2), ("leather", -2.25, -1.5, -1, 0.5, 3, 1.5), ("leather", 1.75, -1.5, -1, 0.5, 3, 1.5),
                                    ("leather", -1.75, -1, -5.5, 3.5, 2.5, 0.5), ("brass", -2, 0.5, -5.75, 0.5, 2, 1.5), ("brass", 1.5, 0.5, -5.75, 0.5, 2, 1.5), ("leather", -2, 2, -5.25, 0.5, 5, 0.5), ("leather", 1.5, 2, -5.25, 0.5, 5, 0.5)], (0.65, 0, 0)),
    R("jaw", "head", (0, 1.5, -3), [("snout", -1.25, 0, -4.5, 2.5, 1, 4.5), ("snout", -1.5, -0.5, -1, 3, 2, 2)]),
    R("crest", "head", (0, -2, 1.5), leaves(0, -0.5, 0, [(40, 0, "brown", 1.0), (52, -8, "smoke", 0.8), (22, 10, "brown", 1.0), (22, -16, "smoke", 0.95), (4, 6, "smoke", 0.9), (66, 6, "dark", 0.65), (-12, -6, "dark", 0.75)], 7), (-0.1, 0, 0)),
    R("crest_r", "head", (-2, 0, 0.5), leaves(0, 0, 0, [(14, -24, "smoke", 1.0), (-6, -18, "dark", 0.85), (32, -18, "brown", 0.8)], 5.5, 2.5), (-0.1, 0, 0)),
    R("crest_l", "head", (2, 0, 0.5), leaves(0, 0, 0, [(14, 24, "smoke", 1.0), (-6, 18, "dark", 0.85), (32, 18, "brown", 0.8)], 5.5, 2.5), (-0.1, 0, 0)),
    R("saddle", "body", (0, -4.5, 0), [("leather", -4, -0.5, -4, 8, 1, 8), ("saddle", -3.5, -1.5, -3.5, 7, 1, 7), ("saddle", -2, -3, -4, 4, 1.5, 1.5), ("saddle", -3, -3, 2.5, 6, 1.5, 1.5), ("saddle", -2.5, -3.5, 3, 5, 0.5, 1),
                                       ("leather", -3.75, 0.5, -1.5, 0.5, 8, 2), ("leather", 3.25, 0.5, -1.5, 0.5, 8, 2), ("leather", -3.75, 8.5, -1.5, 7.5, 0.5, 2), ("brass", -4.25, 3, -1.25, 0.5, 1.5, 1.5), ("brass", 3.75, 3, -1.25, 0.5, 1.5, 1.5)]),
    # tail raised in a curve: thick at the root, banded with leather, ending in an upright tuft
    R("tail", "body", (0, -1, 9), [("scale", -2.5, -2.5, -0.5, 5, 5, 5), ("scale", -2, -2, 3.5, 4, 4.5, 5), ("belly", -2, 1.5, 0, 4, 1.5, 4.5), ("belly", -1.5, 1.75, 4.5, 3, 1, 4), ("belly", -2.75, 0.5, 0, 0.5, 2, 4), ("belly", 2.25, 0.5, 0, 0.5, 2, 4), ("belly", -2.25, 1, 4, 0.5, 1.5, 4.5), ("belly", 1.75, 1, 4, 0.5, 1.5, 4.5)], (0.22, 0, 0)),
    R("tail2", "tail", (0, 0, 8), [("scale", -1.5, -1.5, -0.5, 3, 3.5, 9), ("belly", -1.25, 1.25, 0, 2.5, 1, 8), ("belly", -1.75, 0.5, 0, 0.5, 1.5, 6), ("belly", 1.25, 0.5, 0, 0.5, 1.5, 6), ("leather", -2, -2, 2.5, 4, 4.5, 2)], (0.28, 0, 0)),
    R("tail3", "tail2", (0, 0, 8), [("scale", -1, -1, -0.5, 2, 2.5, 7.5), ("belly", -0.75, 0.75, 0, 1.5, 1, 6.5), ("leather", -1.5, -1.5, 1.5, 3, 3.5, 1.5), ("leather", -1.5, -1.5, 4.5, 3, 3.5, 1.5)], (0.32, 0, 0)),
    R("plume", "tail3", (0, 0, 6.5), leaves(0, 0, -0.5, [(34, 0, "smoke", 1.0), (52, 0, "smoke", 0.85), (12, 0, "dark", 1.0), (24, -20, "smoke", 0.9), (24, 20, "smoke", 0.9), (70, 6, "dark", 0.7), (-10, -6, "dark", 0.75),
                                                       (44, -18, "brown", 0.7), (4, 18, "dark", 0.8), (44, 18, "brown", 0.7)], 10, 3.5), (0.2, 0, 0)),
] + darm("arm_l", -3, 0.12) + darm("arm_r", 3, -0.12) + dleg_biped("leg_l", -3) + dleg_biped("leg_r", 3)
PAL["land_dragon"] = {"scale": (74, 69, 72), "belly": (196, 156, 116), "leg": (64, 59, 64), "claw": (40, 36, 38), "snout": (168, 132, 100), "beak": (40, 34, 34),
                      "leather": (126, 76, 58), "saddle": (142, 90, 68), "brass": (208, 166, 68)}

# ------------------------------------------------------------------ WATER DRAGON (same skeleton and proportions as the land dragon so saddle, seat and animations carry over; finned instead of feathered, paddle feet, vertical tail fin)
ABS.clear()
def wleg(n, x):
    return [P(n, "", (x, 8, 4), [("scale", -1.75, -1, -2, 3.5, 7, 4), ("scale", -2.5, -1.5, -2.75, 5, 5, 5.5), ("fin", -0.5, -1.5, 2.75, 1, 3, 1.5)], (-0.55, 0, 0)),
            R(n + "_low", n, (0, 6, 0), [("scale", -1.25, 0, -1.25, 2.5, 7, 2.5), ("fin", -0.25, 0.5, 1.25, 0.5, 4, 1.5)], (1.05, 0, 0)),
            R(n + "_meta", n + "_low", (0, 7, 0), [("leg", -1, 0, -1, 2, 5, 2)], (-0.9, 0, 0)),
            R(n + "_foot", n + "_meta", (0, 5, 0), [("leg", -2.25, -1.5, -4.5, 1.5, 1.5, 4.5), ("leg", -0.75, -1.5, -4.5, 1.5, 1.5, 4.5), ("leg", 0.75, -1.5, -4.5, 1.5, 1.5, 4.5),
                                                  ("fin", -3, -0.5, -7, 6, 0.5, 6.5), ("claw", -2.25, -1, -5.5, 1.5, 1, 1), ("claw", -0.75, -1, -5.5, 1.5, 1, 1), ("claw", 0.75, -1, -5.5, 1.5, 1, 1)], (0.4, 0, 0))]
def warm(n, x, rz):
    return [R(n, "body", (x, -3.5, -6.5), [("scale", -1, 0, -1, 2, 4, 2), ("fin", -0.5, 0.5, 1, 1, 3.5, 3.5)], (-0.7, 0, rz)),
            R(n + "_low", n, (0, 4, 0), [("scale", -0.75, 0, -0.75, 1.5, 4, 1.5), ("fin", -0.25, 0.5, 0.75, 0.5, 3, 2.5), ("claw", -1.25, 3.5, -1.25, 0.5, 2.5, 0.5), ("claw", -0.25, 3.5, -1.25, 0.5, 2.5, 0.5), ("claw", 0.75, 3.5, -1.25, 0.5, 2.5, 0.5)], (-1.0, 0, 0))]
M["water_dragon"] = [
    P("body", "", (0, 6.5, 0), [("scale", -4, -4.5, -9, 8, 9, 18), ("belly", -3.5, 3.5, -8.5, 7, 1.5, 17), ("belly", -2.5, -1, -9.5, 5, 5.5, 0.5), ("scale", -3.5, -2.5, -10.5, 7, 6, 1.5), ("scale", -4.5, -5, -5, 9, 1.5, 11), ("scale", -3, -3, -11.5, 6, 5, 2.5), ("scale", -3.5, -4.5, 8.5, 7, 7, 2)]),
    R("mane", "body", (0, -4.5, 5), [("fin", -0.5, -4, -1, 1, 4, 7)], (-0.1, 0, 0)),
    R("neck", "body", (0, -2.5, -8), [("scale", -1.75, -7, -1.75, 3.5, 7, 3.5), ("belly", -1, -6.5, -2.25, 2, 6.5, 0.5), ("scale", -2.5, -4, -2.5, 5, 3, 5), ("fin", -2.5, -1.5, -2.75, 5, 1.5, 5.5)], (0.5, 0, 0)),
    R("neck2", "neck", (0, -7, 0), [("scale", -1.5, -6, -1.5, 3, 6, 3), ("belly", -0.75, -5.5, -2, 1.5, 5.5, 0.5)], (-0.35, 0, 0)),
    R("head", "neck2", (0, -6, 0), [("scale", -2.5, -2.5, -3, 5, 5, 6), ("scale", -2, -0.5, -8, 4, 2.5, 5), ("scale", -1.5, -0.5, -11, 3, 2, 3), ("snout", -1.25, 0.5, -11.5, 2.5, 1, 1),
                                    ("fin", -3.25, -1.5, -1.5, 0.5, 2.5, 3), ("fin", 2.75, -1.5, -1.5, 0.5, 2.5, 3)], (0.7, 0, 0)),
    R("jaw", "head", (0, 1.5, -3), [("snout", -1.75, 0, -5, 3.5, 1.5, 5)]),
    R("crest", "head", (0, -2.5, 2.5), [("fin", -0.5, -1.5, -1, 1, 2, 6.5)], (-0.9, 0, 0)),
    R("crest_r", "head", (-2.5, -0.5, 1.5), [("fin", -0.5, 0, 0, 0.5, 2.5, 4)], (-0.35, -0.5, 0)), R("crest_l", "head", (2.5, -0.5, 1.5), [("fin", 0, 0, 0, 0.5, 2.5, 4)], (-0.35, 0.5, 0)),
    R("saddle", "body", (0, -4.5, 0), [("leather", -4.5, -1, -4, 9, 1.5, 8), ("saddle", -3.5, -2, -3.5, 7, 1, 7), ("saddle", -1.5, -3.5, -4, 3, 1.5, 1.5), ("saddle", -3, -3.5, 2.5, 6, 1.5, 1.5),
                                       ("leather", -4.5, 0, -1.5, 0.5, 9.5, 2), ("leather", 4, 0, -1.5, 0.5, 9.5, 2), ("leather", -4.5, 9, -1.5, 9, 0.5, 2), ("brass", -5, 3, -1, 0.5, 1.5, 1.5), ("brass", 4.5, 3, -1, 0.5, 1.5, 1.5)]),
    R("tail", "body", (0, -1.5, 9), [("scale", -2.5, -2.5, 0, 5, 5, 8), ("belly", -2, 1.5, 0.5, 4, 1.5, 7.5), ("fin", -0.5, -5, 1, 1, 2.5, 7)], (-0.04, 0, 0)),
    R("tail2", "tail", (0, 0, 8), [("scale", -1.75, -1.75, 0, 3.5, 3.5, 8), ("belly", -1.25, 1, 0.5, 2.5, 1, 7.5), ("fin", -0.5, -4.25, 0.5, 1, 2.5, 7.5)], (0.0, 0, 0)),
    R("tail3", "tail2", (0, 0, 8), [("scale", -1.25, -1.25, 0, 2.5, 2.5, 7), ("fin", -0.5, -3.25, 0.5, 1, 2, 6.5)], (0.0, 0, 0)),
    R("plume", "tail3", (0, 0, 6.5), [("fin", -0.5, -5, 0, 1, 10, 9), ("fin", -0.5, -3.5, 8.5, 1, 7, 2)], (0.0, 0, 0)),
] + warm("arm_l", -3.5, 0.15) + warm("arm_r", 3.5, -0.15) + wleg("leg_l", -3) + wleg("leg_r", 3)
PAL["water_dragon"] = {"scale": (44, 108, 124), "belly": (208, 224, 204), "leg": (34, 72, 88), "claw": (224, 228, 216), "snout": (198, 218, 202), "fin": (74, 166, 178),
                       "leather": (148, 84, 60), "saddle": (176, 112, 74), "brass": (206, 164, 66)}

# ------------------------------------------------------------------ DIANA (canon quadruped land dragon: racing / pack / carriage animal. One anatomy, three canon breeds: black, scarlet, desert)
ABS.clear()
def dfront(n, x):
    return [P(n, "", (x, 9, -7.5), [("scale", -2.25, 0, -2.25, 4.5, 6, 4.5), ("ridge", -0.5, 1, -2.75, 1, 3, 0.5)]),
            R(n + "_low", n, (0, 6, 0), [("leg", -1.75, 0, -1.75, 3.5, 6, 3.5)]),
            R(n + "_foot", n + "_low", (0, 6, 0), [("leg", -2.25, 0, -4.5, 4.5, 3, 6.5), ("leg", -1.75, -0.5, -1.75, 3.5, 1, 3.5), ("claw", -1.75, 1, -5.5, 1.5, 2, 1), ("claw", 0.25, 1, -5.5, 1.5, 2, 1)])]
def dhind(n, x):
    return [P(n, "", (x, 10, 7.5), [("scale", -3, -2, -3, 6, 8.5, 6), ("ridge", -0.5, 0, 3, 1, 3, 0.5)], (-0.4, 0, 0)),
            R(n + "_low", n, (0, 6, 0), [("leg", -1.75, 0, -1.75, 3.5, 6, 3.5)], (0.8, 0, 0)),
            R(n + "_foot", n + "_low", (0, 6, 0), [("leg", -2.25, 0, -4.5, 4.5, 3, 6.5), ("leg", -1.75, -0.5, -1.75, 3.5, 1, 3.5), ("claw", -1.75, 1, -5.5, 1.5, 2, 1), ("claw", 0.25, 1, -5.5, 1.5, 2, 1)], (-0.4, 0, 0))]
DIANA = [
    P("body", "", (0, 9, 0), [("scale", -5, -6, -11, 10, 12, 22), ("belly", -4.5, 5, -10.5, 9, 1.5, 21), ("scale", -4.5, -5, -13, 9, 10, 2), ("scale", -4.5, -5.5, 10.5, 9, 10, 2), ("ridge", -0.5, -7, -9, 1, 1, 3), ("ridge", -0.5, -7, 6, 1, 1, 4)]),
    R("neck", "body", (0, -4.5, -11), [("scale", -3, -6.5, -3, 6, 6.5, 6), ("belly", -2, -6, -3.5, 4, 6, 0.5), ("ridge", -0.5, -6.5, 3, 1, 6, 1)], (0.95, 0, 0)),
    R("neck2", "neck", (0, -6.5, 0), [("scale", -2.5, -5.5, -2.5, 5, 5.5, 5), ("belly", -1.5, -5, -3, 3, 5, 0.5), ("ridge", -0.5, -5.5, 2.5, 1, 5, 1)], (-0.65, 0, 0)),
    R("head", "neck2", (0, -5.5, 0), [("scale", -2.5, -2.5, -3, 5, 5, 6), ("scale", -2, 0, -8.5, 4, 2.5, 5.5), ("ridge", -2.5, -3, -2.5, 5, 0.5, 3), ("ridge", -3.25, -1.5, -1.5, 0.5, 1.5, 2.5), ("ridge", 2.75, -1.5, -1.5, 0.5, 1.5, 2.5), ("claw", -1.5, 0.5, -9, 0.5, 0.5, 0.5), ("claw", 1, 0.5, -9, 0.5, 0.5, 0.5)], (0.15, 0, 0)),
    R("jaw", "head", (0, 1.5, -3), [("belly", -1.75, 0, -5.5, 3.5, 1, 5.5)]),
    R("frill", "head", (0, -2, 2.5), [("ridge", -2, -1.5, 0, 4, 3, 0.5)], (-0.3, 0, 0)),
    R("saddle", "body", (0, -6, 0), [("leather", -5.5, -1, -5, 11, 1.5, 10), ("saddle", -4, -2, -4, 8, 1, 8), ("saddle", -2, -3.5, -5, 4, 1.5, 1.5), ("saddle", -3.5, -3.5, 3, 7, 1.5, 1.5),
                                    ("leather", -5.5, 0, -2, 0.5, 8, 2.5), ("leather", 5, 0, -2, 0.5, 8, 2.5), ("leather", -5.5, 8, -2, 11, 0.5, 2.5), ("brass", -6, 4, -1.5, 0.5, 1.5, 1.5), ("brass", 5.5, 4, -1.5, 0.5, 1.5, 1.5)]),
    R("tail", "body", (0, -3, 11), [("scale", -3.5, -3.5, 0, 7, 7, 8), ("belly", -3, 2.5, 0.5, 6, 1, 7.5), ("ridge", -0.5, -4.5, 1, 1, 1, 6)], (-0.05, 0, 0)),
    R("tail2", "tail", (0, 0, 8), [("scale", -2.5, -2.5, 0, 5, 5, 8), ("belly", -2, 1.5, 0.5, 4, 1, 7.5), ("ridge", -0.5, -3.5, 1, 1, 1, 6)], (0.0, 0, 0)),
    R("tail3", "tail2", (0, 0, 8), [("scale", -1.5, -1.5, 0, 3, 3, 8), ("ridge", -0.5, -2.5, 1, 1, 1, 6)], (0.0, 0, 0)),
    R("tip", "tail3", (0, 0, 8), [("ridge", -1, -1.5, 0, 2, 3, 3)]),
] + dfront("leg_fl", -3.5) + dfront("leg_fr", 3.5) + dhind("leg_bl", -3.5) + dhind("leg_br", 3.5)
M["diana_black"] = M["diana_scarlet"] = M["diana_desert"] = DIANA
PAL["diana_black"] = {"scale": (38, 38, 50), "belly": (86, 82, 92), "leg": (28, 28, 36), "claw": (190, 184, 170), "ridge": (74, 72, 90), "leather": (148, 84, 60), "saddle": (176, 112, 74), "brass": (206, 164, 66)}
PAL["diana_scarlet"] = {"scale": (156, 44, 38), "belly": (206, 128, 98), "leg": (108, 30, 30), "claw": (232, 216, 192), "ridge": (226, 176, 112), "leather": (112, 70, 50), "saddle": (140, 96, 64), "brass": (206, 164, 66)}
PAL["diana_desert"] = {"scale": (188, 150, 98), "belly": (226, 206, 162), "leg": (142, 108, 70), "claw": (216, 202, 172), "ridge": (112, 84, 56), "leather": (126, 78, 54), "saddle": (160, 104, 68), "brass": (206, 164, 66)}

# ------------------------------------------------------------------ GLINT FROG (tiny, bulging eyes, glowing spots; the glow goes to an emissive overlay)
ABS.clear()
M["glint_frog"] = [
    P("body", "", (0, 21, 0), [("skin", -2, -1.5, -2.5, 4, 3, 5), ("belly", -1.5, 1, -2, 3, 0.5, 4), ("glow", -1, -2, -1, 2, 0.5, 2)]),
    R("head", "body", (0, -0.5, -2.5), [("skin", -2, -1, -2.5, 4, 2.5, 2.5), ("eye", -2, -2, -2, 1.5, 1.5, 1.5), ("eye", 0.5, -2, -2, 1.5, 1.5, 1.5)]),
    P("leg_fl", "", (-2, 22, -1.5), [("skin", -0.5, 0, -0.5, 1, 2, 1)]), P("leg_fr", "", (2, 22, -1.5), [("skin", -0.5, 0, -0.5, 1, 2, 1)]),
    P("leg_bl", "", (-2, 21.5, 2), [("skin", -1, 0, -1, 2, 1.5, 3.5)], (0, 0, 0)), R("leg_bl_low", "leg_bl", (0, 1.5, 0), [("leg", -0.75, 0, -0.75, 1.5, 1, 1.5), ("foot", -1.25, 0.5, -2.5, 2.5, 0.5, 3)]),
    P("leg_br", "", (2, 21.5, 2), [("skin", -1, 0, -1, 2, 1.5, 3.5)], (0, 0, 0)), R("leg_br_low", "leg_br", (0, 1.5, 0), [("leg", -0.75, 0, -0.75, 1.5, 1, 1.5), ("foot", -1.25, 0.5, -2.5, 2.5, 0.5, 3)]),
]
PAL["glint_frog"] = {"skin": (52, 82, 84), "belly": (170, 200, 190), "glow": (120, 255, 226), "eye": (150, 255, 236), "leg": (46, 72, 76), "foot": (70, 110, 108)}
GLOW["glint_frog"] = {"glow", "eye"}

# ------------------------------------------------------------------ DRAGON CARRIAGE (own design: enclosed cabin on four spoked-style wheels, coachman's box in front, pole to the dragon; lamps glow)
ABS.clear()
def wheel(n, x, y, z, r_big, r_small):
    a, b = r_big, r_small
    return P(n, "", (x, y, z), [("wood", -1, -a, -b, 2, 2 * a, 2 * b), ("wood", -1, -b, -a, 2, 2 * b, 2 * a), ("metal", -1.5, -1.5, -1.5, 3, 3, 3),
                               ("metal", -1.25, -a - 0.5, -b, 2.5, 0.5, 2 * b), ("metal", -1.25, a, -b, 2.5, 0.5, 2 * b), ("metal", -1.25, -b, -a - 0.5, 2.5, 2 * b, 0.5), ("metal", -1.25, -b, a, 2.5, 2 * b, 0.5)])
def side(sx):
    # lower door panel (height 11..19), trim strips, handle, upper beam and window pillar; the window itself is OPEN so the passengers show
    x = -10 if sx < 0 else 9.5
    xo = -10.5 if sx < 0 else 10
    return [("cabin", x, 5, -4, 0.5, 8, 28), ("cabin_dk", x, -11, -4, 0.5, 3, 28), ("cabin_dk", x, -8, 10, 0.5, 13, 1),
            ("gold", xo, 5, 6, 0.5, 8, 0.5), ("gold", xo, 5, 16, 0.5, 8, 0.5), ("gold", xo, 4.5, 6, 0.5, 0.5, 10.5), ("gold", -11 if sx < 0 else 10.5, 8, 14.5, 0.5, 1, 1)]
def lamp(sx):
    x = -11.5 if sx < 0 else 9.5
    return [("gold", x, 3, -15.5, 2, 1, 2), ("lamp", x, 0.5, -15.5, 2, 2.5, 2), ("gold", x - 0.5, -0.5, -16, 3, 1, 3)]
M["dragon_carriage"] = [
    P("body", "", (0, 0, 0), [("wood_dk", -10, 13, -18, 20, 2, 44), ("wood_dk", -1.5, 15, -14, 3, 2, 28),
        # cabin: floor above, four corner pillars, solid front and rear walls, open windows (see side()), two benches with backrests
        ("cabin", -10, -11, -4, 1.5, 24, 1.5), ("cabin", 8.5, -11, -4, 1.5, 24, 1.5), ("cabin", -10, -11, 22.5, 1.5, 24, 1.5), ("cabin", 8.5, -11, 22.5, 1.5, 24, 1.5),
        ("cabin", -10, -11, -4, 20, 24, 1), ("cabin", -10, -11, 23, 20, 24, 1), ("trim", -10.5, 12, -4.5, 21, 1.5, 29),
        ("cloth", -9, 10, 0, 18, 3, 8), ("cloth", -9, 3, 8, 18, 7, 1.5), ("cloth", -9, 10, 13, 18, 3, 8), ("cloth", -9, 3, 21, 18, 7, 1.5),
        ("roof", -11.5, -14, -5, 23, 3, 33), ("roof", -9, -16, -3, 18, 2, 29), ("gold", -1.5, -18.5, 10, 3, 2.5, 3), ("gold", -11.5, -11.25, -5, 23, 0.5, 33),
        ("wood", -8, 6, -14, 16, 7, 10), ("cloth", -6.5, 4, -13, 13, 2, 6), ("wood_dk", -7, -1, -7, 14, 5, 1), ("wood", -8, 6, -15, 16, 7, 1.5), ("wood_dk", -6, 11, -18, 12, 1, 3),
        ("wood", -9, 6, 24, 18, 7, 3), ("wood_dk", -12, 13, 2, 2, 1, 8), ("wood_dk", 10, 13, 2, 2, 1, 8),
        ("metal", -12.5, 15, 7, 25, 2, 2), ("metal", -11.5, 17, -11, 23, 2, 2), ("wood_dk", -1, 15.5, -43, 2, 2, 25), ("wood_dk", -6, 15.5, -44, 12, 1.5, 1.5), ("leather", -0.5, 15, -42, 1, 3, 1)]
        + side(-1) + side(1) + lamp(-1) + lamp(1)),
    wheel("wheel_rl", -13, 16, 8, 8, 5), wheel("wheel_rr", 13, 16, 8, 8, 5), wheel("wheel_fl", -12, 18, -10, 6, 4), wheel("wheel_fr", 12, 18, -10, 6, 4),
]
PAL["dragon_carriage"] = {"wood": (128, 90, 58), "wood_dk": (84, 58, 40), "cabin": (112, 40, 44), "cabin_dk": (82, 30, 34), "trim": (176, 140, 64), "gold": (206, 164, 66), "roof": (44, 40, 44), "glass": (150, 192, 208),
                         "cloth": (150, 62, 54), "metal": (58, 58, 64), "lamp": (255, 226, 140), "leather": (148, 84, 60)}
GLOW["dragon_carriage"] = {"lamp"}
WID["dragon_carriage"] = 128

NOISY = {"wood", "wood_dk", "cabin", "cabin_dk", "roof", "cloth", "metal", "feather", "leather", "saddle", "fur", "scale", "plume", "skin", "tailfan", "wing", "sock", "leg", "tailtip", "belly", "ear", "snout", "antler", "plate", "horn", "moss", "tail", "feather2", "fin"} - {"scale"}
def mix(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)

def paint(img, glow, rnd, sp, mat, x, y, w, h, face):
    w = max(1, int(round(w * S))); h = max(1, int(round(h * S))); x *= S; y *= S      # at least one texel: zero-width faces (see build) still need their texel
    base = np.array(PAL[sp][mat], float); shade = {"top": 1.15, "bot": .65, "front": 1.0, "back": .9, "r": .88, "l": .88}[face]
    px = np.zeros((h, w, 3)); gl = np.zeros((h, w), bool)
    for j in range(h):
        for i in range(w):
            if (sp in DRAGONS or sp in DIANAS) and mat in ("scale", "leg", "belly", "snout", "leather", "saddle"):   # smooth hide: soft top-to-bottom shading, no grid
                v = (j + .5) / h
                g = 1.14 - 0.3 * v if face not in ("top", "bot") else 1.04 - 0.08 * abs((i + .5) / w - .5) * 2
                g *= 1 + 0.022 * math.sin(i * 0.9 + j * 0.35) + rnd.uniform(-.018, .018)
                if mat == "belly" and j % 5 == 4: g *= .87
                if mat in ("leather", "saddle") and (j == 0 or i == 0): g *= 1.16
                elif mat in ("leather", "saddle") and (j == h - 1 or i == w - 1): g *= .8
                px[j, i] = np.clip(base * g * shade, 0, 255); continue
            t = rnd.uniform(.9, 1.1) if mat in NOISY else 1.0
            if mat in ("horn", "antler") and (j // 2) % 3 == 0: t *= .72                        # growth rings
            if mat in ("wood", "wood_dk", "cabin", "cabin_dk") and j % 4 == 0: t *= .8                                      # planks
            if mat == "metal" and (i * 3 + j) % 7 == 0: t *= 1.3                                                            # rivets
            if mat == "scale" and sp != "land_dragon": t *= 1.0 + (.12 if ((i // 3 + j // 3) % 2 == 0) else -.1)         # scales
            tint = 0.0
            if sp == "water_dragon" and mat in ("scale", "tail"):                                                         # fish-like scales: staggered rounded plates, light rim, cool/warm variation
                cw, ch = 4, 3; row = j // ch; sh = cw // 2 if row % 2 else 0; col = (i + sh) // cw; ci = (i + sh) % cw; cj = j % ch
                h1 = ((row * 73856093) ^ (col * 19349663)) % 1000 / 1000.0
                c = base * (0.84 + 0.32 * h1) + (np.array((30, 40, 8), float) if h1 > .7 else np.array((0, 0, 0), float))
                rim = cj + abs(ci - (cw - 1) / 2.0) * 0.8
                if rim > ch - 0.3: c = c * .7
                elif rim < 0.9: c = c * 1.22 + np.array((10, 16, 14), float)
                px[j, i] = np.clip(c * shade, 0, 255); continue
            if sp in DIANAS and mat == "scale":                                                                            # small overlapping scales: staggered, darker seam, lit upper edge, a faint sheen per scale
                cw, ch = 3, 3; row = j // ch; sh = 1 if row % 2 else 0; col = (i + sh) // cw; ci = (i + sh) % cw; cj = j % ch
                h1 = ((row * 73856093) ^ (col * 19349663)) % 1000 / 1000.0
                c = base * (0.86 + 0.28 * h1)
                if cj == ch - 1 or ci == 0: c = c * .72
                elif cj == 0: c = c * 1.18 + np.array((10, 12, 18), float)
                px[j, i] = np.clip(c * shade, 0, 255); continue
            if sp == "water_dragon" and mat == "fin":                                                                      # membrane: soft gradient, lighter rim, no grid
                v = (j + .5) / h; g = (1.22 - 0.4 * v) * (1.18 if j == 0 else 1.0) * (1 + 0.04 * math.sin(i * 1.1))
                px[j, i] = np.clip(base * g * shade, 0, 255); continue
            if sp == "land_dragon" and mat in ("scale", "tail"):                                                          # plumage: staggered rounded feathers with a light central shaft, warm/cold variation per feather
                cw, ch = 6, 4; row = j // ch; sh = cw // 2 if row % 2 else 0; col = (i + sh) // cw; ci = (i + sh) % cw; cj = j % ch
                h1 = ((row * 73856093) ^ (col * 19349663)) % 1000 / 1000.0; h2 = ((row * 83492791) ^ (col * 2654435761)) % 1000 / 1000.0
                c = base * (0.82 + 0.34 * h1)
                c = c * (1 - 0.34 * h2) + np.array((104, 80, 66), float) * (0.34 * h2) if h2 > .55 else c * (1 - 0.18) + np.array((58, 92, 104), float) * 0.18
                rim = cj + abs(ci - (cw - 1) / 2.0) * 0.9                                                              # distance from the feather tip curve
                if rim > ch - 0.4: c = c * .66                                                                          # shadow under the overlapping feather
                elif rim > ch - 1.5: c = c * 1.3 + np.array((26, 20, 12), float) * (1.0 if h1 > .45 else .4)             # light feather tip
                elif ci in (2, 3) and cj == 0: c = c * 1.15                                                        # shaft highlight
                elif cj == 0: c = c * 1.08
                px[j, i] = np.clip(c * shade, 0, 255); continue
            if (sp in DRAGONS or sp in DIANAS) and mat == "leg":
                u = 2; row = j // u; hsh = ((row * 73856093) ^ ((i // u) * 19349663)) % 1000 / 1000.0
                t *= 0.88 + 0.22 * hsh
                if j % u == u - 1: t *= .78
            if (sp in DRAGONS or sp in DIANAS) and mat == "belly":                                                                      # ventral plates
                t *= 0.9 + 0.18 * (((j // 4) * 2654435761) % 1000 / 1000.0)
                if j % 4 == 3: t *= .72
                elif j % 4 == 0: t *= 1.07
            if mat in ("feather", "feather2") and (j // 2) % 2 == 0: t *= .78                                                            # feather barbs
            if mat in ("leather", "saddle") and (i % 5 == 0 or j % 5 == 0): t *= .86                                        # stitched panels
            if mat == "plate" and (i + j) % 4 == 0: t *= .8
            if mat == "tailfan" and (j // 2) % 2 == 0: t *= .8
            px[j, i] = base * t * shade + (np.array((46, 92, 104), float) - base * .4) * tint * 0.45
    # ---- markings
    if sp == "forest_deer" and mat == "fur" and face == "top":
        for _ in range(max(2, w * h // 14)): px[rnd.randint(h), rnd.randint(w)] = (238, 226, 200)   # white spots on the back
    if sp == "striped_partridge" and mat == "plume" and face in ("top", "r", "l", "back"):
        for j in range(h):
            if (j // 2) % 3 == 0: px[j, :] *= .62                                                    # dark stripes
    if sp == "ash_fox" and mat == "fur" and face in ("front",): px[:, :] *= 1.0
    if sp == "moss_hare" and mat == "fur" and face == "top":
        for _ in range(max(2, w * h // 10)): px[rnd.randint(h), rnd.randint(w)] *= .72
    if sp == "glint_frog" and mat == "skin" and face == "top":
        for _ in range(max(1, w * h // 18)):
            jj, ii = rnd.randint(h), rnd.randint(w); px[jj, ii] = (110, 240, 214); gl[jj, ii] = True   # small glowing freckles
    if mat in GLOW.get(sp, set()): gl[:] = True; px[:] = np.array(PAL[sp][mat], float)
    # ---- eyes on the head (front/side faces of the skull cube; the cube is the one whose mat is the head base and sits in part "head")
    return px, gl

def eyes(px, sp, face, w, h):
    if sp in ("forest_deer", "ash_fox") and face == "front":
        c = (24, 20, 20)
        for ex in (max(0, w // 5), min(w - 2, w - w // 5 - 1)): px[h // 3:h // 3 + 2, ex:ex + 2] = c
    if sp in ("moss_hare", "striped_partridge") and face in ("r", "l"):
        ex = w - 3 if face == "r" else 1; px[h // 3:h // 3 + 2, ex:ex + 2] = (20, 14, 14)
    if sp == "moss_hare" and face == "front": pass
    if sp == "land_dragon" and face in ("r", "l"):
        ex = w - 3 if face == "r" else 1; px[h // 3:h // 3 + 2, ex:ex + 2] = (236, 190, 40)
    if sp in DIANAS and face in ("r", "l"):
        ex = w - 3 if face == "r" else 1; px[h // 3:h // 3 + 2, ex:ex + 2] = (238, 176, 36)
    if sp == "water_dragon" and face in ("r", "l"):
        ex = w - 3 if face == "r" else 1; px[h // 3:h // 3 + 2, ex:ex + 2] = (120, 240, 226)

FEATHER = {"land_dragon": {"smoke": ((62, 58, 60), (142, 108, 88)), "dark": ((48, 45, 49), (96, 76, 68)), "brown": ((92, 68, 58), (178, 138, 110))}}
def per_face(x, y, z, w, h, d):   # face -> (origin, u edge end, v edge end, width, height), Bedrock per-face convention
    V = lambda a, b, c: (x + a * w, y + b * h, z + c * d)
    if h == 0: return {"up": (V(0, 0, 0), V(1, 0, 0), V(0, 0, 1), w, d), "down": (V(0, 0, 1), V(1, 0, 1), V(0, 0, 0), w, d)}
    if w == 0: return {"east": (V(0, 1, 1), V(0, 1, 0), V(0, 0, 1), d, h), "west": (V(0, 1, 0), V(0, 1, 1), V(0, 0, 0), d, h)}
    return {"north": (V(1, 1, 0), V(0, 1, 0), V(1, 0, 0), w, h), "south": (V(0, 1, 0), V(1, 1, 0), V(0, 0, 0), w, h)}

def feather(sp, mat, size, face):
    """Pixel art for one face of a tuft. Coordinates are model space (y up), so every face of the plane gets the same outline."""
    col, tip, n = mat[1:].split("|"); n = int(n); c0, c1 = (np.array(v, float) for v in FEATHER[sp][col])
    o, u, v, fw, fh = per_face(0, 0, 0, *size)[face]; pw, ph = max(1, round(fw * S)), max(1, round(fh * S))
    axis = "xyz".index(tip[1]); other = next(k for k in range(3) if k != axis and size[k] > 0); long, wide = size[axis], size[other]
    out = np.zeros((ph, pw, 4), np.uint8)
    for j in range(ph):
        for i in range(pw):
            p = [o[k] + (i + .5) / pw * (u[k] - o[k]) + (j + .5) / ph * (v[k] - o[k]) for k in range(3)]
            t = p[axis] / long; t = t if tip[0] == "+" else 1 - t
            q = p[other] / wide * n; f = min(n - 1, int(q)); side = (q - f) * 2 - 1
            reach = 1.0 if n == 1 else (0.78, 1.0, 0.86, 0.94)[f % 4]
            r = t / reach
            if r > 1: continue
            hw = 0.45 + 0.55 * math.sin(math.pi / 2 * min(1, r / 0.45)) if r < 0.45 else max(0, 1 - ((r - 0.45) / 0.55) ** 1.7)    # pointed leaf
            along, across = int(t * long * S), int(abs(side) * wide * S / n / 2)
            if abs(side) > hw: continue
            k = min(1, max(0, (r - 0.3) / 0.6)); k = round(k * 4) / 4
            c = c0 * (1 - k) + c1 * k
            if abs(side) * wide * S / n < 1.1 and r < 0.8: c = c * 1.14                                          # shaft
            elif abs(side) > hw * 0.6: c = c * 0.68
            elif (along - across) % 5 == 1: c = c * 0.9
            out[j, i] = (*np.clip(c, 0, 255).astype(int), 255)
    return Image.fromarray(out, "RGBA")

def build(sp):
    W = WID.get(sp, 64); parts = M[sp]; cubes = []
    for pn, par, ofs, rot, cs in parts:
        for c in cs:
            assert all((v * 2) % 1 == 0 for v in c[4:7]), (sp, pn, c)
            cubes.append((pn, c))
    x = y = rowh = 0; pos = []
    def place(cw, ch):
        nonlocal x, y, rowh
        if x + cw > W: x = 0; y += rowh; rowh = 0
        at = (x, y); x += cw; rowh = max(rowh, ch); return at
    for pn, c in cubes:
        if c[0].startswith("~"):
            pos.append({f: {"uv": list(place(round(q[3]) + 1, round(q[4]) + 1)), "uv_size": [round(q[3]), round(q[4])]} for f, q in per_face(0, 0, 0, *c[4:7]).items()}); continue
        w, h, d = math.floor(c[4]), math.floor(c[5]), math.floor(c[6])     # GeckoLib floors the box-UV sizes (BakedModelFactory#buildQuad)
        pos.append(place(2 * (d + w) + 1, d + h + 1))
    H = max(32, (y + rowh + 7) // 8 * 8)
    img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0)); gimg = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0)); rnd = np.random.RandomState(sum(map(ord, sp)) * 7919 % 100000)
    for (pn, c), at in zip(cubes, pos):
        if c[0].startswith("~"):
            for f, q in at.items(): img.paste(feather(sp, c[0], c[4:7], f), (q["uv"][0] * S, q["uv"][1] * S))
            continue
        u, v = at; mat, w, h, d = c[0], math.floor(c[4]), math.floor(c[5]), math.floor(c[6])      # same floored sizes the engine uses to locate each face
        faces = {"top": (u + d, v, w, d), "bot": (u + d + w, v, w, d), "r": (u, v + d, d, h), "front": (u + d, v + d, w, h), "l": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for f, (a, b, cw, ch) in faces.items():
            px, gl = paint(img, gimg, rnd, sp, mat, 0, 0, cw, ch, f)
            if pn == "head" and mat in ("fur", "scale", "plume", "skin") and ((sp not in DRAGONS and sp not in DIANAS) or c[6] == 6): eyes(px, sp, f, px.shape[1], px.shape[0])
            ox, oy = int(a) * S, int(b) * S
            for j in range(px.shape[0]):
                for i in range(px.shape[1]):
                    col = tuple(int(max(0, min(255, q))) for q in px[j, i]) + (255,)
                    img.putpixel((ox + i, oy + j), col)
                    if gl[j, i]: gimg.putpixel((ox + i, oy + j), col)
    img.save(f"{A}/{sp}.png")
    if sp in GLOW: gimg.save(f"{A}/{sp}_glowmask.png")
    return pos, H, cubes

# ------------------------------------------------------------------ GeckoLib output: geometry + animations (Bedrock format, as Blockbench's GeckoLib plugin writes them)
import json, os
GEO = "src/main/resources/assets/mzcheckpoint/geckolib/models/entity"; ANI = "src/main/resources/assets/mzcheckpoint/geckolib/animations/entity"
os.makedirs(GEO, exist_ok=True); os.makedirs(ANI, exist_ok=True)
D = 180.0 / math.pi

def write_geo(sp, pos, H):
    tw = WID.get(sp, 64); absp = {}; bones = []; i = 0
    for pn, par, ofs, rot, cs in M[sp]:
        a = ofs if not par else tuple(absp[par][k] + ofs[k] for k in range(3)); absp[pn] = a
        b = {"name": pn, "pivot": [round(a[0], 3), round(24 - a[1], 3), round(a[2], 3)]}      # Bedrock: y up, feet at 0 (same mapping as import_hakugei.py, inverted)
        if par: b["parent"] = par
        if any(rot): b["rotation"] = [round(r * D, 3) for r in rot]
        cl = []
        for c in cs:
            uv = pos[i]; i += 1
            q = {"origin": [round(a[0] + c[1], 3), round(24 - (a[1] + c[2] + c[5]), 3), round(a[2] + c[3], 3)], "size": [c[4], c[5], c[6]], "uv": uv if isinstance(uv, dict) else list(uv)}
            if len(c) > 7:     # a tuft turned about a point: degrees as in the file; by default the root of the feathers
                tip = c[0].split("|")[1]; mid = [q["origin"][k] + q["size"][k] / 2 for k in range(3)]; ax = "xyz".index(tip[1])
                mid[ax] = q["origin"][ax] + (0 if tip[0] == "+" else q["size"][ax])
                q["rotation"] = [float(v) for v in c[7]]; q["pivot"] = [round(v, 3) for v in mid]
            cl.append(q)
        b["cubes"] = cl; bones.append(b)
    g = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{sp}", "texture_width": tw, "texture_height": H, "visible_bounds_width": 6, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": bones}]}
    json.dump(g, open(f"{GEO}/{sp}.geo.json", "w"), indent=1)

# Animations are the keyframed counterpart of the old procedural routines: one loop per state, sampled from the same formulas.
# Each state returns {bone: (rx, ry, rz, dy)} as functions of the phase t in [0,1): rotations in radians ADDED to the rest pose (sign convention unchanged from the
# Java model, as in import_hakugei.py), dy = vertical offset in model units (y down in the Java model, so it is negated for Bedrock).
TAU = 2 * math.pi
def s_(x): return math.sin(x)
def c_(x): return math.cos(x)
LEGS = ("leg_fl", "leg_fr", "leg_bl", "leg_br")
def quad(t, amp, k=1.0):
    a = c_(TAU * t * k) * amp; b = -a
    return {"leg_fl": a, "leg_br": a, "leg_fr": b, "leg_bl": b}
def knees(d, low_of=LEGS):
    return {n + "_low": max(0.0, -d.get(n, 0.0)) * 0.9 for n in low_of}
def lie(drop, f, fl, h, hl):
    return {"leg_fl": f, "leg_fr": f, "leg_fl_low": fl, "leg_fr_low": fl, "leg_bl": h, "leg_br": h, "leg_bl_low": hl, "leg_br_low": hl}, drop

def anim_table(sp):
    """Returns {state: (length_seconds, fn(t) -> {bone: [rx, ry, rz, dy]})}."""
    T = {}
    def mk(length, fn): return (length, fn)
    if sp == "forest_deer":
        def walk(t):
            q = quad(t, 0.95); r = {k: [v, 0, 0, 0] for k, v in q.items()}
            for k, v in knees(q).items(): r[k] = [v, 0, 0, 0]
            r["tail"] = [0.5, 0, 0, 0]; r["ear_r"] = [0, 0, s_(TAU * t * 2) * 0.1, 0]; r["head"] = [-0.0, s_(TAU * t) * 0.05, 0, 0]; return r
        def idle(t):
            return {"neck": [s_(TAU * t) * 0.05, 0, 0, 0], "ear_r": [0, 0, s_(TAU * t * 2) * 0.12, 0], "ear_l": [0, 0, s_(TAU * t * 2 + 1.3) * 0.12, 0], "tail": [s_(TAU * t * 3) * 0.08, 0, 0, 0], "body": [s_(TAU * t) * 0.012, 0, 0, 0]}
        def graze(t): return {"neck": [0.8, 0, 0, 0], "head": [-0.4 + s_(TAU * t * 3) * 0.06, 0, 0, 0], "ear_r": [0, 0, s_(TAU * t * 2) * 0.12, 0], "tail": [s_(TAU * t * 2) * 0.1, 0, 0, 0]}
        def alert(t): return {"neck": [-0.43, 0, 0, 0], "head": [0.1, s_(TAU * t) * 0.35, 0, 0], "ear_r": [-0.3, 0, 0.35, 0], "ear_l": [-0.3, 0, -0.35, 0], "leg_fr": [-0.8, 0, 0, 0], "leg_fr_low": [1.2, 0, 0, 0]}
        def rest(t):
            l, d = lie(5.5, -1.25, 2.3, 1.3, -2.2); r = {k: [v, 0, 0, d] for k, v in l.items()}; r["body"] = [s_(TAU * t) * 0.01, 0, 0, d]
            r["neck"] = [0.4 + s_(TAU * t) * 0.02, 0, 0, 0]; r["head"] = [-0.25, 0.7, 0, 0]; r["ear_r"] = [0, 0, -0.5, 0]; r["ear_l"] = [0, 0, 0.5, 0]; return r
        def attack(t): k = s_(t * math.pi); return {"neck": [0.5 * k, 0, 0, 0], "leg_fl": [-0.8 * k, 0, 0, 0], "leg_fr": [-0.8 * k, 0, 0, 0]}
        T = {"walk": mk(1.0, walk), "idle": mk(4.0, idle), "graze": mk(1.5, graze), "alert": mk(3.0, alert), "rest": mk(4.0, rest), "attack": mk(0.5, attack)}
    elif sp == "moss_hare":
        def walk(t):
            sn = s_(TAU * t); r = {"leg_bl": [-sn * 1.1, 0, 0, 0], "leg_br": [-sn * 1.1, 0, 0, 0], "leg_bl_low": [max(0, sn), 0, 0, 0], "leg_br_low": [max(0, sn), 0, 0, 0],
                                   "leg_fl": [sn * 0.8, 0, 0, 0], "leg_fr": [sn * 0.8, 0, 0, 0], "body": [-sn * 0.22, 0, 0, -abs(sn) * 2.2], "head": [sn * 0.2, 0, 0, 0]}; return r
        def idle(t): return {"head": [s_(TAU * t * 3) * 0.05, 0, 0, 0], "ear_r": [0, 0, s_(TAU * t) * 0.1, 0], "ear_l": [0, 0, s_(TAU * t + 1) * 0.1, 0]}
        def graze(t): return {"head": [0.5 + s_(TAU * t * 3) * 0.12, 0, 0, 0], "ear_r": [0, 0, s_(TAU * t * 2) * 0.1, 0]}
        def alert(t): return {"body": [-0.85, 0, 0, -2.5], "leg_bl": [-1.3, 0, 0, 0], "leg_br": [-1.3, 0, 0, 0], "leg_bl_low": [1.2, 0, 0, 0], "leg_br_low": [1.2, 0, 0, 0], "head": [0.5, s_(TAU * t) * 0.3, 0, 0], "ear_r": [0.1, 0, 0.1, 0], "ear_l": [0.1, 0, -0.1, 0]}
        def rest(t): return {"body": [0, 0, 0, 1.5 + s_(TAU * t) * 0.1], "leg_bl": [-1.1, 0, 0, 0], "leg_br": [-1.1, 0, 0, 0], "leg_bl_low": [1.9, 0, 0, 0], "leg_br_low": [1.9, 0, 0, 0], "ear_r": [-1.3, 0, 0, 0], "ear_l": [-1.3, 0, 0, 0], "head": [0.5, 0, 0, 0]}
        def attack(t): k = s_(t * math.pi); return {"body": [-0.4 * k, 0, 0, -k], "leg_bl": [-0.8 * k, 0, 0, 0], "leg_br": [-0.8 * k, 0, 0, 0]}
        T = {"walk": mk(0.8, walk), "idle": mk(3.0, idle), "graze": mk(1.2, graze), "alert": mk(2.5, alert), "rest": mk(4.0, rest), "attack": mk(0.4, attack)}
    elif sp == "striped_partridge":
        def walk(t):
            a = c_(TAU * t * 2) * 1.1; return {"leg_l": [a, 0, 0, 0], "leg_r": [-a, 0, 0, 0], "neck": [s_(TAU * t * 2) * 0.28, 0, 0, 0], "head": [-s_(TAU * t * 2) * 0.28, 0, 0, 0]}
        def run(t):
            a = c_(TAU * t * 3) * 1.2; f = s_(TAU * t * 2) * 0.5; return {"leg_l": [a, 0, 0, 0], "leg_r": [-a, 0, 0, 0], "wing_r": [0, 0, -(0.9 + f), 0], "wing_l": [0, 0, 0.9 + f, 0], "body": [-0.2, 0, 0, 0]}
        def idle(t): return {"tail": [s_(TAU * t * 2) * 0.05, 0, 0, 0], "head": [0, s_(TAU * t) * 0.25, 0, 0]}
        def graze(t): return {"neck": [1.0 + s_(TAU * t * 3) * 0.3, 0, 0, 0], "head": [0.2 - 0.3 * (1.0 + s_(TAU * t * 3) * 0.3), 0, 0, 0]}
        def alert(t): return {"neck": [-0.2, 0, 0, 0], "head": [0, s_(TAU * t) * 0.9, 0, 0]}
        def rest(t): return {"body": [0, 0, 0, 3 + s_(TAU * t) * 0.08], "neck": [0.5, 0, 0, 0], "head": [0.1, 2.6, 0, 0], "leg_l": [0, 0, 0, 40], "leg_r": [0, 0, 0, 40]}   # legs sunk out of sight
        def attack(t): k = s_(t * math.pi); return {"neck": [0.8 * k, 0, 0, 0], "wing_r": [0, 0, -0.9 * k, 0], "wing_l": [0, 0, 0.9 * k, 0]}
        T = {"walk": mk(1.0, walk), "run": mk(0.6, run), "idle": mk(3.0, idle), "graze": mk(0.9, graze), "alert": mk(2.5, alert), "rest": mk(4.0, rest), "attack": mk(0.4, attack)}
    elif sp == "ash_fox":
        def walk(t):
            q = quad(t, 1.05); r = {k: [v, 0, 0, 0] for k, v in q.items()}
            for k, v in knees(q).items(): r[k] = [v, 0, 0, 0]
            r["tail"] = [0, s_(TAU * t) * 0.18, 0, 0]; r["body"] = [0, 0, 0, -abs(s_(TAU * t * 2)) * 0.4]; return r
        def idle(t): return {"tail": [0, s_(TAU * t) * 0.3, 0, 0], "ear_r": [0, 0, s_(TAU * t * 2) * 0.06, 0], "ear_l": [0, 0, s_(TAU * t * 2 + 1) * 0.06, 0], "head": [0, s_(TAU * t) * 0.15, 0, 0]}
        def graze(t): return {"head": [0.65 + s_(TAU * t * 3) * 0.14, 0, 0, 0], "body": [0.1, 0, 0, 0], "tail": [0, s_(TAU * t * 2) * 0.3, 0, 0]}   # sniffing
        def alert(t): return {"leg_fr": [-1.0, 0, 0, 0], "leg_fr_low": [1.5, 0, 0, 0], "head": [-0.15, s_(TAU * t) * 0.3, 0, 0], "ear_r": [-0.3, 0, 0, 0], "ear_l": [-0.3, 0, 0, 0]}
        def rest(t):
            l, d = lie(4.5, -1.3, 2.4, 1.3, -2.4); r = {k: [v, 0, 0, d] for k, v in l.items()}; r["body"] = [0, 0, 0, d + s_(TAU * t) * 0.08]
            r["head"] = [0.35, 1.7, 0, 0]; r["tail"] = [0.3, 2.0, 0, 0]; r["ear_r"] = [0, 0, -1.1, 0]; r["ear_l"] = [0, 0, 1.1, 0]; return r
        def attack(t): k = s_(t * math.pi); return {"body": [-0.5 * k, 0, 0, 0], "head": [0.4 * k, 0, 0, 0], "leg_fl": [-0.8 * k, 0, 0, 0], "leg_fr": [-0.8 * k, 0, 0, 0]}   # pounce
        T = {"walk": mk(0.8, walk), "idle": mk(3.0, idle), "graze": mk(1.2, graze), "alert": mk(2.5, alert), "rest": mk(4.0, rest), "attack": mk(0.5, attack)}
    elif sp in DIANAS:
        def feet(r, q):                                                                  # keep the feet flat: they counter-rotate against upper leg + lower leg
            for n in LEGS: r[n + "_foot"] = [-(q.get(n, 0.0) + r.get(n + "_low", [0])[0]) * 0.7, 0, 0, 0]
            return r
        def walk(t):
            q = quad(t, 0.62); r = {k: [v, 0, 0, 0] for k, v in q.items()}
            for k, v in knees(q).items(): r[k] = [v * 1.3, 0, 0, 0]
            feet(r, q)
            r["body"] = [0, s_(TAU * t) * 0.025, 0, abs(s_(TAU * t)) * 0.5]; r["neck"] = [s_(TAU * t * 2) * 0.05, 0, 0, 0]; r["head"] = [-s_(TAU * t * 2) * 0.05, 0, 0, 0]
            r["tail"] = [0, s_(TAU * t) * 0.18, 0, 0]; r["tail2"] = [0, s_(TAU * t - 0.7) * 0.2, 0, 0]; r["tail3"] = [0, s_(TAU * t - 1.4) * 0.24, 0, 0]; return r
        def idle(t):
            return {"body": [s_(TAU * t) * 0.012, 0, 0, 0], "neck": [s_(TAU * t) * 0.04, 0, 0, 0], "head": [s_(TAU * t + 1) * 0.04, s_(TAU * t * 0.5) * 0.12, 0, 0],
                    "tail": [0, s_(TAU * t) * 0.1, 0, 0], "tail2": [0, s_(TAU * t - 0.8) * 0.14, 0, 0], "tail3": [0, s_(TAU * t - 1.6) * 0.18, 0, 0], "jaw": [max(0.0, s_(TAU * t * 2)) * 0.06, 0, 0, 0]}
        def graze(t):
            return {"neck": [0.7, 0, 0, 0], "neck2": [0.55, 0, 0, 0], "head": [0.35 + s_(TAU * t * 3) * 0.05, 0, 0, 0], "jaw": [max(0.0, s_(TAU * t * 3)) * 0.1, 0, 0, 0],
                    "leg_fl": [0.2, 0, 0, 0], "leg_fl_low": [0.3, 0, 0, 0], "tail": [0, s_(TAU * t) * 0.14, 0, 0]}
        def alert(t):
            return {"neck": [-0.25, 0, 0, 0], "neck2": [-0.1, 0, 0, 0], "head": [-0.1, s_(TAU * t) * 0.4, 0, 0], "frill": [-0.3, 0, 0, 0], "tail": [0.1, s_(TAU * t * 2) * 0.12, 0, 0],
                    "leg_fr": [-0.7, 0, 0, 0], "leg_fr_low": [1.1, 0, 0, 0], "leg_fr_foot": [-0.4, 0, 0, 0]}
        def rest(t):
            l, d = lie(6.0, -1.3, 2.4, 0.7, -1.2); r = {k: [v, 0, 0, d] for k, v in l.items()}; r["body"] = [s_(TAU * t) * 0.012, 0, 0, d]
            for n in LEGS: r[n + "_foot"] = [0.5, 0, 0, d]
            r["neck"] = [0.55 + s_(TAU * t) * 0.02, 0, 0, 0]; r["neck2"] = [0.35, 0, 0, 0]; r["head"] = [0.25, 0.6, 0, 0]; r["tail"] = [0, 0.5, 0, 0]; r["tail2"] = [0, 0.4, 0, 0]; return r
        def sit(t):
            r = {"body": [-0.45, 0, 0, 3.0], "leg_bl": [-0.9, 0, 0, 0], "leg_br": [-0.9, 0, 0, 0], "leg_bl_low": [1.0, 0, 0, 0], "leg_br_low": [1.0, 0, 0, 0],
                 "leg_fl": [0.4, 0, 0, 0], "leg_fr": [0.4, 0, 0, 0], "neck": [-0.35, 0, 0, 0], "head": [0.3 + s_(TAU * t * 2) * 0.03, s_(TAU * t) * 0.2, 0, 0], "tail": [0.25, s_(TAU * t) * 0.1, 0, 0]}
            return r
        def attack(t):
            k = s_(t * math.pi); return {"neck": [-0.5 * k, 0, 0, 0], "neck2": [0.8 * k, 0, 0, 0], "head": [0.4 * k, 0, 0, 0], "jaw": [0.7 * k, 0, 0, 0], "leg_fl": [-0.9 * k, 0, 0, 0], "leg_fr": [-0.9 * k, 0, 0, 0], "body": [-0.08 * k, 0, 0, 0]}
        T = {"walk": mk(1.1, walk), "idle": mk(5.0, idle), "graze": mk(2.0, graze), "alert": mk(2.5, alert), "rest": mk(6.0, rest), "sit": mk(5.0, sit), "attack": mk(0.7, attack)}
        def run(t):
            r = gallop(t, 1.0, 1.15, 2.0, 0.08, True); q = {n: r[n][0] for n in LEGS}; r["tail"] = [0.1, s_(TAU * t) * 0.1, 0, 0]; r["tail2"] = [0, s_(TAU * t - 0.8) * 0.15, 0, 0]
            return feet(r, q)
        T["run"] = mk(0.6, run)
    elif sp in DRAGONS:
        def legs(ph, amp, lift_k):
            """Digitigrade biped gait: thigh swings, the shin folds while the foot swings forward, the foot is kept flat (its delta cancels the chain)."""
            r = {}
            for side, off in (("l", 0.0), ("r", math.pi)):
                d = c_(ph + off) * amp; lift = max(0.0, s_(ph + off)) * lift_k
                sh = lift * 0.9 + max(0.0, -d) * 0.25; mt = -lift * 0.6
                r[f"leg_{side}"] = [d, 0, 0, 0]; r[f"leg_{side}_low"] = [sh, 0, 0, 0]; r[f"leg_{side}_meta"] = [mt, 0, 0, 0]; r[f"leg_{side}_foot"] = [-(d + sh + mt), 0, 0, 0]
            return r
        def walk(t):
            ph = TAU * t; r = legs(ph, 0.45, 0.55)
            r["body"] = [0.03, s_(ph) * 0.03, s_(ph) * 0.05, -abs(c_(ph)) * 0.5]; r["mane"] = [s_(ph * 2) * 0.05, 0, 0, 0]
            r["tail"] = [0, s_(ph + math.pi) * 0.22, 0, 0]; r["tail2"] = [0, s_(ph + math.pi - 0.7) * 0.22, 0, 0]; r["tail3"] = [0, s_(ph + math.pi - 1.4) * 0.22, 0, 0]; r["plume"] = [s_(ph * 2) * 0.08, s_(ph - 2.0) * 0.1, 0, 0]
            r["neck"] = [s_(ph * 2) * 0.07, s_(ph) * 0.04, 0, 0]; r["neck2"] = [-s_(ph * 2) * 0.05, 0, 0, 0]; r["head"] = [-s_(ph * 2) * 0.05, 0, 0, 0]
            r["arm_l"] = [s_(ph) * 0.12, 0, 0, 0]; r["arm_r"] = [-s_(ph) * 0.12, 0, 0, 0]; r["crest"] = [s_(ph * 2) * 0.06, 0, 0, 0]
            return r
        def run(t):
            ph = TAU * t; r = legs(ph, 0.85, 1.05)
            r["body"] = [0.2, s_(ph) * 0.04, s_(ph) * 0.05, -abs(s_(ph)) * 1.6]; r["neck"] = [-0.25, 0, 0, 0]; r["neck2"] = [-0.1, 0, 0, 0]; r["head"] = [-0.2, 0, 0, 0]
            r["tail"] = [0.25, s_(ph + math.pi) * 0.12, 0, 0]; r["tail2"] = [0.15, s_(ph + math.pi - 0.7) * 0.12, 0, 0]; r["tail3"] = [0.1, 0, 0, 0]; r["plume"] = [0.2 + s_(ph * 2) * 0.1, 0, 0, 0]
            r["arm_l"] = [-0.55, 0, 0, 0]; r["arm_r"] = [-0.55, 0, 0, 0]; r["arm_l_low"] = [-0.5, 0, 0, 0]; r["arm_r_low"] = [-0.5, 0, 0, 0]; r["crest"] = [0.5, 0, 0, 0]; r["mane"] = [0.4 + s_(ph * 2) * 0.1, 0, 0, 0]
            return r
        def idle(t):
            ph = TAU * t; return {"body": [0, 0, 0, s_(ph) * 0.3], "neck": [s_(ph) * 0.03, s_(ph * 0.5) * 0.12, 0, 0], "neck2": [0, s_(ph * 0.5 - 0.5) * 0.14, 0, 0], "head": [s_(ph * 2) * 0.03, s_(ph * 0.5 - 1) * 0.2, 0, 0],
                    "jaw": [0.04 + s_(ph * 2) * 0.03, 0, 0, 0], "tail": [0, s_(ph) * 0.1, 0, 0], "tail2": [0, s_(ph - 0.6) * 0.12, 0, 0], "tail3": [0, s_(ph - 1.2) * 0.14, 0, 0], "plume": [s_(ph * 2) * 0.06, s_(ph - 1.8) * 0.1, 0, 0],
                    "crest": [s_(ph * 3) * 0.05, 0, 0, 0], "crest_r": [0, 0, s_(ph * 3) * 0.06, 0], "crest_l": [0, 0, -s_(ph * 3) * 0.06, 0], "arm_l": [s_(ph) * 0.05, 0, 0, 0], "arm_r": [-s_(ph) * 0.05, 0, 0, 0], "mane": [s_(ph * 3) * 0.04, 0, 0, 0]}
        def graze(t):
            ph = TAU * t; peck = abs(s_(ph * 3)); return {"body": [0.12, 0, 0, 0], "neck": [0.95, 0, 0, 0], "neck2": [0.45, 0, 0, 0], "head": [0.1 + peck * 0.5, 0, 0, 0], "jaw": [0.08 + peck * 0.25, 0, 0, 0], "tail": [0.15, s_(ph) * 0.12, 0, 0],
                    "plume": [0.1, s_(ph) * 0.1, 0, 0], "arm_l": [-0.2, 0, 0, 0], "arm_r": [-0.2, 0, 0, 0], "leg_l": [-0.1, 0, 0, 0], "leg_r": [-0.1, 0, 0, 0], "leg_l_low": [0.1, 0, 0, 0], "leg_r_low": [0.1, 0, 0, 0],
                    "leg_l_foot": [0, 0, 0, 0], "crest": [0.3, 0, 0, 0]}
        def alert(t):
            ph = TAU * t; sc = s_(ph * 4) * 0.02
            return {"body": [-0.05, 0, 0, -0.5 + sc * 5], "neck": [-0.5, s_(ph) * 0.25, 0, 0], "neck2": [-0.2, 0, 0, 0], "head": [-0.5, s_(ph * 0.5) * 0.35, 0, 0], "jaw": [0.5 + abs(s_(ph * 2)) * 0.2, 0, 0, 0], "crest": [-0.5, 0, 0, 0],
                    "crest_r": [0, 0, -0.5, 0], "crest_l": [0, 0, 0.5, 0], "mane": [-0.4, 0, 0, 0], "tail": [0.35, s_(ph) * 0.08, 0, 0], "tail2": [0.2, 0, 0, 0], "plume": [-0.3, s_(ph * 3) * 0.05, 0, 0],
                    "arm_l": [-0.5, 0, 0.3, 0], "arm_r": [-0.5, 0, -0.3, 0], "arm_l_low": [-0.3, 0, 0, 0], "arm_r_low": [-0.3, 0, 0, 0]}
        FOLD = {"leg_l": -0.9, "leg_r": -0.9, "leg_l_low": 1.7, "leg_r_low": 1.7, "leg_l_meta": -0.6, "leg_r_meta": -0.6, "leg_l_foot": -0.2, "leg_r_foot": -0.2}
        def rest(t):
            ph = TAU * t; d = 8.0; r = {k: [v, 0, 0, d if k in ("leg_l", "leg_r") else 0] for k, v in FOLD.items()}
            r["body"] = [0, 0, 0, d + s_(ph) * 0.35]; r["neck"] = [0.45, 0, 0, 0]; r["neck2"] = [0.8, 0, 0, 0]; r["head"] = [-0.3, 1.0, 0, 0]; r["jaw"] = [0, 0, 0, 0]; r["tail"] = [0, 0.6, 0, 0]; r["tail2"] = [0, 0.5, 0, 0]
            r["arm_l"] = [-0.2, 0, 0, d]; r["arm_r"] = [-0.2, 0, 0, d]; r["crest"] = [0.3, 0, 0, 0]; return r
        def attack(t):
            k = s_(t * math.pi); r = legs(0, 0, 0); r["leg_l"] = [-0.35 * k, 0, 0, 0]; r["leg_r"] = [0.15 * k, 0, 0, 0]
            r.update({"body": [0.2 * k, 0, 0, 0], "neck": [0.9 * k, 0, 0, 0], "neck2": [0.4 * k, 0, 0, 0], "head": [-0.2 * k, 0, 0, 0], "jaw": [0.95 * k, 0, 0, 0], "tail": [0, 0.7 * k, 0, 0], "plume": [0.3 * k, 0, 0, 0],
                      "arm_l": [-1.1 * k, 0, 0, 0], "arm_r": [-0.9 * k, 0, 0, 0], "arm_l_low": [0.9 * k, 0, 0, 0], "arm_r_low": [0.8 * k, 0, 0, 0], "crest": [-0.5 * k, 0, 0, 0]})
            return r
        def sit(t):
            ph = TAU * t; d = 6.5; r = {k: [v * 0.85, 0, 0, d if k in ("leg_l", "leg_r") else 0] for k, v in FOLD.items()}
            r["body"] = [-0.45, 0, 0, d]; r["neck"] = [-0.35, s_(ph) * 0.1, 0, 0]; r["neck2"] = [-0.1, 0, 0, 0]; r["head"] = [-0.2, s_(ph * 0.5) * 0.2, 0, 0]; r["tail"] = [0.1, s_(ph) * 0.05, 0, 0]
            r["arm_l"] = [-0.4, 0, 0, d]; r["arm_r"] = [-0.4, 0, 0, d]; r["plume"] = [0.1, s_(ph) * 0.08, 0, 0]; r["crest"] = [s_(ph * 3) * 0.05, 0, 0, 0]; return r
        T = {"walk": mk(1.2, walk), "run": mk(0.7, run), "idle": mk(5.0, idle), "graze": mk(2.0, graze), "alert": mk(2.0, alert), "rest": mk(6.0, rest), "sit": mk(5.0, sit), "attack": mk(0.7, attack)}
        if sp == "water_dragon":
            def swim(t):
                ph = TAU * t
                r = {"body": [0.06 + s_(ph * 2) * 0.02, s_(ph) * 0.05, 0, s_(ph * 2) * 0.25], "neck": [-0.1, s_(ph - 0.6) * 0.1, 0, 0], "neck2": [-0.05, s_(ph - 1.0) * 0.12, 0, 0], "head": [-0.1, s_(ph - 1.4) * 0.1, 0, 0],
                     "tail": [0, s_(ph + math.pi) * 0.3, 0, 0], "tail2": [0, s_(ph + math.pi - 0.8) * 0.38, 0, 0], "tail3": [0, s_(ph + math.pi - 1.6) * 0.45, 0, 0], "plume": [0, s_(ph + math.pi - 2.4) * 0.5, 0, 0],
                     "jaw": [0.03, 0, 0, 0], "crest": [0.25, 0, 0, 0], "crest_r": [0, 0, -0.3, 0], "crest_l": [0, 0, 0.3, 0], "mane": [0.15, 0, 0, 0],
                     "arm_l": [0.7, 0, 0.5, 0], "arm_r": [0.7, 0, -0.5, 0]}
                for side, off in (("l", 0.0), ("r", math.pi)):
                    p = s_(ph * 2 + off) * 0.3
                    r[f"leg_{side}"] = [0.5 + p, 0, 0, 0]; r[f"leg_{side}_low"] = [0.4 - p * 0.8, 0, 0, 0]; r[f"leg_{side}_meta"] = [0.0, 0, 0, 0]; r[f"leg_{side}_foot"] = [-0.9 - p * 0.4, 0, 0, 0]
                return r
            T["swim"] = mk(1.6, swim)
    elif sp == "dragon_carriage":
        def roll(t): return {"wheel_rl": [TAU * t * 3, 0, 0, 0], "wheel_rr": [TAU * t * 3, 0, 0, 0], "wheel_fl": [TAU * t * 4, 0, 0, 0], "wheel_fr": [TAU * t * 4, 0, 0, 0], "body": [0, 0, s_(TAU * t * 3) * 0.008, 0]}
        def idle(t): return {"body": [0, 0, 0, 0]}
        T = {"roll": mk(3.6, roll), "idle": mk(1.0, idle)}
    elif sp == "glint_frog":
        def walk(t):
            hp = abs(s_(TAU * t * 0.5)); return {"body": [0, 0, 0, -hp * 3], "leg_bl": [0.5 - hp * 1.3 - 0.5, 0, 0, 0], "leg_br": [0.5 - hp * 1.3 - 0.5, 0, 0, 0], "leg_bl_low": [-0.9 + hp * 1.2 + 0.9, 0, 0, 0], "leg_br_low": [-0.9 + hp * 1.2 + 0.9, 0, 0, 0], "leg_fl": [-hp * 0.7, 0, 0, 0], "leg_fr": [-hp * 0.7, 0, 0, 0]}
        def idle(t): return {"head": [s_(TAU * t * 3) * 0.05, 0, 0, 0], "body": [0, 0, 0, -abs(s_(TAU * t * 3)) * 0.15]}
        def graze(t): return {"head": [0.2 + s_(TAU * t * 2) * 0.1, 0, 0, 0]}
        def alert(t): return {"leg_fl": [-0.7, 0, 0, 0], "leg_fr": [-0.7, 0, 0, 0], "body": [-0.25, 0, 0, 0], "head": [0, s_(TAU * t) * 0.3, 0, 0]}
        def rest(t): return {"body": [0, 0, 0, 0.5 + s_(TAU * t * 2) * 0.1], "head": [0.15, 0, 0, 0]}
        def attack(t): k = s_(t * math.pi); return {"body": [-0.3 * k, 0, 0, -k * 2]}
        T = {"walk": mk(0.9, walk), "idle": mk(2.0, idle), "graze": mk(1.0, graze), "alert": mk(2.0, alert), "rest": mk(3.0, rest), "attack": mk(0.4, attack)}
    add_extras(sp, T, mk)
    return T

def gallop(t, fa, ha, bob, pitch, neck):
    """Bounding gait for the quadrupeds: front pair and hind pair move almost together (hind pair lagging), body rises and pitches, head and neck follow."""
    ph = TAU * t; fl = c_(ph) * fa; hl = c_(ph + 2.3) * ha
    d = {"leg_fl": fl, "leg_fr": fl * 0.92, "leg_bl": hl, "leg_br": hl * 0.92}
    r = {k: [v, 0, 0, 0] for k, v in d.items()}
    for k, v in knees(d).items(): r[k] = [v * 1.15, 0, 0, 0]
    r["body"] = [-s_(ph) * pitch, 0, 0, -abs(s_(ph)) * bob]; r["head"] = [s_(ph) * 0.14, 0, 0, 0]
    if neck: r["neck"] = [s_(ph) * 0.16 - 0.1, 0, 0, 0]
    return r
def scaled(fn, kr, kd):
    """The same gait, bigger: used for the hare's bound and the dragon's heavy trot."""
    def g(t): return {b: [v[0] * kr, v[1] * kr, v[2] * kr, v[3] * kd] for b, v in fn(t).items()}
    return g
def add_extras(sp, T, mk):
    walk = T.get("walk", (0, None))[1]
    if sp == "forest_deer":
        def run(t):
            r = gallop(t, 1.15, 1.3, 2.6, 0.1, True); r["tail"] = [0.9, 0, 0, 0]; r["ear_r"] = [-0.35, 0, 0.1, 0]; r["ear_l"] = [-0.35, 0, -0.1, 0]; return r
        T["run"] = mk(0.55, run)
    elif sp == "ash_fox":
        def run(t):
            r = gallop(t, 1.3, 1.45, 2.2, 0.12, False); r["tail"] = [0, s_(TAU * t) * 0.1, 0, 0]; r["ear_r"] = [-0.3, 0, 0, 0]; r["ear_l"] = [-0.3, 0, 0, 0]; return r
        def sit(t):
            r = {"body": [-0.5, 0, 0, 2.2], "leg_bl": [-1.4, 0, 0, 0], "leg_br": [-1.4, 0, 0, 0], "leg_bl_low": [1.35, 0, 0, 0], "leg_br_low": [1.35, 0, 0, 0],
                 "leg_fl": [0.3, 0, 0, 0], "leg_fr": [0.3, 0, 0, 0], "head": [0.5 + s_(TAU * t * 2) * 0.03, s_(TAU * t) * 0.2, 0, 0], "tail": [0.2, s_(TAU * t * 2) * 0.12, 0, 0]}
            r["ear_r"] = [0, 0, s_(TAU * t * 3) * 0.07, 0]; return r
        T["run"] = mk(0.5, run); T["sit"] = mk(4.0, sit)
    elif sp == "moss_hare":
        T["run"] = mk(0.5, scaled(walk, 1.2, 1.35))

def write_anims(sp):
    out = {}
    for state, (length, fn) in anim_table(sp).items():
        n = max(10, int(length * 16)); bones = {}
        for i in range(n + 1):
            t = i / n; tt = t % 1.0 if state not in ("attack",) else t; time = f"{round(t * length, 4)}"
            for b, (rx, ry, rz, dy) in fn(tt).items():
                e = bones.setdefault(b, {"rotation": {}, "position": {}})
                e["rotation"][time] = [round(rx * D, 3), round(ry * D, 3), round(rz * D, 3)]; e["position"][time] = [0, round(-dy, 3), 0]   # wrapped below
        for b, e in bones.items():                                  # drop channels that never move
            if all(v == [0, 0, 0] or v == [0, -0.0, 0] or v == [0, 0.0, 0] for v in e["position"].values()): del e["position"]
            if all(v == [0.0, 0.0, 0.0] for v in e["rotation"].values()): del e["rotation"]
        for b, e in bones.items():                                  # Catmull-Rom between keyframes (GeckoLib "easing"): round, not polygonal, motion
            for ch in ("rotation", "position"):
                if ch in e: e[ch] = {k: {"vector": v, "easing": "catmullrom"} for k, v in e[ch].items()}
        out[f"animation.{sp}.{state}"] = {"loop": False if state == "attack" else True, "animation_length": length, "bones": {b: e for b, e in bones.items() if e}}
    json.dump({"format_version": "1.8.0", "animations": out}, open(f"{ANI}/{sp}.animation.json", "w"), separators=(",", ":"))

for sp in M:
    if sp not in DRAGONS and sp not in DIANAS: pos, H, cubes = build(sp); write_geo(sp, pos, H)
    else: cubes = [c for part in M[sp] for c in part[4]]      # dragons: shape and texture come from beast_dragons.py (only the skeleton here)
    write_anims(sp)
    print(sp, "cubes", len(cubes), "bones", len(M[sp]), "anims", len(anim_table(sp)))
