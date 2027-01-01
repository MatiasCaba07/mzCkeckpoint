"""Hand-built Mabeasts in the approved style: few angled boxes, jagged flat planes for fur, 1 px per unit pixel art with short ramps.
Bones keep the names and pivots the animations use. Material "x^b/^t/^k" = plane with a jagged bottom / top / back edge."""
import json, random
from PIL import Image

def B(name, parent, pivot, cubes=(), rot=None):
    return {"name": name, "parent": parent, "pivot": list(pivot), "cubes": list(cubes), "rot": rot}

def C(mat, x, y, z, w, h, d, rot=None, piv=None):
    c = (mat, x, y, z, w, h, d)
    return c if rot is None else c + (rot, piv or (x + w / 2, y + h / 2, z + d / 2))

def flip(c):
    m, x, y, z, w, h, d = c[:7]
    out = (m, -x - w, y, z, w, h, d)
    if len(c) > 7:
        r, p = c[7], c[8]
        out += ((r[0], -r[1], -r[2]), (-p[0], p[1], p[2]))
    return out

def both(*cubes):
    return [x for c in cubes for x in (c, flip(c))]

def sides(fn):
    """fn(m) builds the right-hand bones (negative x written as positive offsets); m(cube) mirrors per side."""
    return fn("_r", lambda *c: [flip(x) for x in c]) + fn("_l", lambda *c: list(c))

def piv(s, x, y, z):
    return (x if s == "_l" else -x, y, z)

def rz(s, v):
    return v if s == "_l" else -v

# =================================================================== horned wolf
def horned_wolf():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 13, 0), [C("coat", -5, 11, -8, 10, 11, 9), C("coat", -4, 12, 0, 8, 8, 10, (-6, 0, 0), (0, 19, 0)), C("pale", -3, 10, -6, 6, 2, 7, (-8, 0, 0), (0, 11, -2)),
              C("dark^t", 0, 20, -9, 0, 6, 13, (-6, 0, 0), (0, 20, -3)), C("dark^t", 0, 17, 4, 0, 5, 9, (-8, 0, 0), (0, 19, 8))]
          + both(C("coat", 1.6, 12, 4, 4, 8, 6, (-12, 0, 0), (3, 19, 7)), C("coat^k", 5, 10, -9, 0, 11, 9, (0, 14, 0), (5, 16, -9)), C("pale^k", 3.5, 13, -11, 0, 9, 8, (0, 22, -10), (3.5, 18, -11)))
          + [C("pale^b", -5, 8, -8.2, 10, 8, 0, (12, 0, 0), (0, 16, -8.2)), C("coat", -3.5, 15, -13, 7, 8, 7, (-32, 0, 0), (0, 18, -8))]),
        B("head", "body", (0, 20, -12), [C("coat", -4, 18, -18, 8, 7, 6), C("pale", -2.5, 18.6, -23, 5, 3.4, 5), C("black", -1.5, 20.6, -23.6, 3, 1.8, 1), C("fang", -2.3, 17.2, -22.6, 4.6, 1.6, 0),
              ] + both(C("eye", 1.6, 21.4, -18.4, 2, 1.4, 1), C("black", 1, 23, -18.8, 3.4, 1.3, 1.6, (0, 0, 14), (1, 23, -18)), C("pale^k", 4, 16, -18, 0, 8, 7, (0, 24, 0), (4, 20, -18)),
                       C("dark", 2, 24.5, -14.5, 2.5, 4.5, 1, (-12, 0, 18), (3, 25, -14)),
                       C("horn", 3.6, 23, -16.5, 2.6, 2.6, 3, (30, 0, 0), (5, 24, -15)), C("horn", 4.4, 22.6, -14.4, 2.4, 2.4, 3.6, (-18, 8, 0), (5.4, 24, -14)),
                       C("horn", 4.9, 19.6, -12.4, 2.1, 4, 2.1, (12, 0, 0), (6, 22, -12)), C("horn", 5.2, 18.2, -14.6, 1.7, 1.7, 3.4, (-22, 0, 0), (6, 19, -12)), C("horntip", 5.5, 18.6, -17, 1.1, 1.1, 3, (8, -10, 0), (6, 19, -14.6)))),
        B("jaw", "head", (0, 18, -17), [C("pale", -2, 16.4, -22.4, 4, 1.6, 6, (9, 0, 0), (0, 18, -17))])]
    for f, z, paw_z in (("f", -5, -8.4), ("b", 6, 4.6)):
        def leg(s, m):
            n = f"leg_{f}{s}"
            if f == "f":
                up = m(C("leg", 2.6, 8, -7, 4, 8, 5, (8, 0, 0), (4.6, 15, -4.5)))
                low = m(C("leg", 3, 2, -6.6, 3, 7, 3.4, (-6, 0, 0), (4.5, 8, -5)), C("dark", 2.5, 0, -8.4, 4, 2, 5), *[C("claw", x, 0, -9.4, 0.8, 1, 1.2) for x in (2.8, 4.1, 5.4)])
            else:
                up = m(C("leg", 2.8, 7, 4.2, 3, 7, 4, (34, 0, 0), (4.3, 13, 6)))
                low = m(C("leg", 3, 1.5, 8, 2.6, 7, 2.8, (-18, 0, 0), (4.3, 8, 9.4)), C("dark", 2.6, 0, 4.6, 3.6, 2, 4.6), *[C("claw", x, 0, 3.7, 0.8, 1, 1.2) for x in (2.9, 4, 5.1)])
            return [B(n, "body", piv(s, 4.3, 14, z), up), B(n + "_low", n, piv(s, 4.3, 8, z), low)]
        bones += sides(leg)
    bones += [B("tail1", "body", (0, 17, 9), [C("coat", -2, 15, 9, 4, 4, 6, (22, 0, 0), (0, 17, 9))]),
              B("tail2", "tail1", (0, 15, 14), [C("coat", -3, 11.5, 13.5, 6, 6, 8, (-8, 0, 0), (0, 15, 14)), C("pale", -2, 11, 21, 4, 4, 5, (-24, 0, 0), (0, 13, 21))]
                + both(C("coat^k", 3, 10.5, 14, 0, 8, 11, (-10, 12, 0), (3, 15, 14))))]
    pal = {"coat": (92, 99, 118), "dark": (50, 53, 68), "pale": (180, 175, 164), "leg": (70, 74, 92), "black": (34, 34, 44), "eye": (255, 190, 40), "horn": (122, 94, 62), "horntip": (180, 150, 104), "claw": (208, 200, 180), "fang": (232, 228, 212)}
    return bones, pal

# =================================================================== Guiltylowe: lion head, goat body, snake tail
def guiltylowe():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 16, 0), [C("goat", -5, 13, -7, 10, 11, 9), C("goat", -4, 13, 1, 8, 9, 9, (-5, 0, 0), (0, 20, 1)), C("belly", -3, 12, -5, 6, 2, 11, (-5, 0, 0), (0, 13, 0)),
              C("mane^t", 0, 23, -6, 0, 4, 9, (-6, 0, 0), (0, 23, -1)), C("belly^b", -4, 9, -7.2, 8, 6, 0, (10, 0, 0), (0, 15, -7))]
          + both(C("goat", 1.6, 13, 4, 4, 9, 6, (-10, 0, 0), (3, 20, 7)), C("goat^b", 5.1, 9, -6, 0, 6, 10))),
        B("neck", "body", (0, 20, -5), [C("goat", -3, 17, -11, 6, 8, 7, (-18, 0, 0), (0, 20, -5)), C("mane", -6, 17, -11, 12, 11, 4), C("mane", -5, 15, -10, 10, 3, 4),
              C("mane^t", -7, 27, -9, 14, 5, 0, (-16, 0, 0), (0, 27, -9)), C("mane^b", -6, 10, -10.2, 12, 6, 0, (8, 0, 0), (0, 16, -10))]
          + both(C("mane^k", 6, 15, -11, 0, 13, 8, (0, 18, 0), (6, 21, -11)), C("mane^k", 4, 18, -8, 0, 11, 9, (0, 30, -8), (4, 24, -8)))),
        B("head", "neck", (0, 23, -10), [C("lion", -4, 19, -15, 8, 8, 5), C("mane", -3, 26.5, -13, 6, 2, 3), C("muzzle", -3, 20, -19, 6, 3.6, 4), C("lion", -2, 23.4, -17, 4, 1.6, 2),
              C("black", -1.4, 22.4, -19.6, 2.8, 1.6, 1), C("fang", -2.8, 18.4, -18.8, 5.6, 1.8, 0), C("horn", -1, 26.5, -15.6, 2, 3, 2, (18, 0, 0), (0, 27, -14)), C("horntip", -0.6, 29.2, -15, 1.2, 2.6, 1.2, (34, 0, 0), (0, 29, -14))]
          + both(C("eye", 1.4, 23.6, -15.4, 2.2, 1.4, 1), C("black", 0.8, 25, -15.8, 3.6, 1.2, 1.4, (0, 0, 16), (1, 25, -15)), C("lion", 2, 19, -16.5, 2.4, 3, 2), C("muzzle^k", 4.1, 18, -15, 0, 6, 5, (0, 20, 0), (4, 21, -15)))),
        B("jaw", "head", (0, 20, -14), [C("muzzle", -2.6, 17, -18.6, 5.2, 1.8, 5), C("fang", -2.4, 18.8, -18.4, 4.8, 1, 0), C("mane^b", -3, 13, -17, 6, 4, 0), C("black", -1.6, 18.8, -17.6, 3.2, 0.4, 3.6)]),
        B("ear_r", "head", (-4, 27, -12), [C("lion", -6, 26, -13, 2.4, 3.4, 1)], (0, 0, -20)),
        B("ear_l", "head", (4, 27, -12), [C("lion", 3.6, 26, -13, 2.4, 3.4, 1)], (0, 0, 20))]
    for f, z in (("f", -3), ("b", 7)):
        def leg(s, m):
            n = f"leg_{f}{s}"
            if f == "f":
                up = m(C("goat", 2.4, 9, -6, 4, 9, 5, (6, 0, 0), (4, 16, -3)), C("goat^b", 6.5, 8, -5.5, 0, 6, 4))
                low = m(C("shin", 3, 2, -4.4, 3, 7.6, 3, (-5, 0, 0), (4.5, 9, -3)), C("belly^b", 2.6, 2, -4.8, 3.8, 3, 0))
                hoof = m(C("hoof", 2.2, 0, -5.6, 2.2, 2.4, 4), C("hoof", 4.8, 0, -5.6, 2.2, 2.4, 4))
            else:
                up = m(C("goat", 2.4, 9, 4, 4, 9, 5, (28, 0, 0), (4, 15, 7)))
                low = m(C("shin", 3, 2.4, 8.2, 2.8, 7.6, 3, (-22, 0, 0), (4.4, 9, 9.6)))
                hoof = m(C("hoof", 2.2, 0, 4.8, 2.2, 2.6, 4), C("hoof", 4.8, 0, 4.8, 2.2, 2.6, 4))
            return [B(n, "body", piv(s, 3.5, 16, z), up), B(n + "_low", n, piv(s, 3.5, 9, z), low), B(n + "_hoof", n + "_low", piv(s, 3.5, 2, z), hoof)]
        bones += sides(leg)
    prev, z = "body", 9
    for i in range(1, 6):
        w = 3.6 - 0.35 * i
        bones.append(B(f"tail{i}", prev, (0, 20, z), [C("snake", -w / 2, 20 - w / 2, z - 0.4, w, w, 5.8), C("snakebelly", -w / 2 + 0.4, 20 - w / 2 - 0.6, z, w - 0.8, 0.8, 5)], (14 if i < 3 else -4, 0, 0)))
        prev, z = f"tail{i}", z + 5
    bones.append(B("snake_head", prev, (0, 20, z), [C("snake", -2.2, 18.8, z, 4.4, 2.8, 4), C("snake", -1.6, 19, z + 3.6, 3.2, 2, 2.6), C("snakebelly", -1.6, 17.4, z + 1, 3.2, 1.2, 5, (-12, 0, 0), (0, 18.6, z + 1)),
                   C("fang", -1.4, 17.8, z + 5.6, 2.8, 1.6, 0), C("tongue", -0.5, 18.4, z + 6, 1, 0, 4)] + both(C("eye", 1.6, 20.6, z + 2, 0.8, 1, 1.4), C("dark^t", 1.2, 21.4, z, 0, 2, 4, (0, 0, -20), (1.2, 21.4, z + 2))), (-20, 0, 0)))
    pal = {"goat": (88, 68, 56), "belly": (146, 124, 100), "mane": (62, 34, 28), "lion": (174, 122, 62), "muzzle": (210, 178, 128), "black": (36, 22, 20), "dark": (48, 40, 36), "eye": (255, 56, 30), "horn": (196, 162, 74), "horntip": (236, 212, 128),
           "fang": (236, 230, 208), "shin": (66, 50, 44), "hoof": (44, 36, 34), "snake": (66, 98, 58), "snakebelly": (184, 170, 106), "tongue": (188, 44, 62)}
    return bones, pal

# =================================================================== Orthrus: black two-headed demon hound
def orthrus():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 22, 0), [C("fur", -9, 20, -12, 18, 16, 12), C("fur", -6, 21, 0, 12, 12, 10, (-5, 0, 0), (0, 30, 0)), C("fur", -7, 19, 9, 14, 13, 8, (-8, 0, 0), (0, 28, 13)), C("chest", -7, 18, -11, 14, 3, 9),
              C("mane^t", 0, 35, -12, 0, 8, 14, (-7, 0, 0), (0, 35, -5)), C("mane^t", 0, 31, 2, 0, 6, 14, (-9, 0, 0), (0, 32, 9)), C("chest^b", -9, 13, -12.2, 18, 9, 0, (8, 0, 0), (0, 22, -12))]
          + both(C("fur", 5, 30, -11, 5, 7, 10, (0, 0, 8), (7, 33, -6)), C("mane^k", 9.2, 20, -12, 0, 17, 13, (0, 13, 0), (9, 28, -12)), C("mane^t", 4.5, 36, -11, 0, 6, 9, (0, 0, 22), (4.5, 36, -6)),
                 C("horn", 3, 35, -9, 2, 4, 2, (-26, 0, 18), (4, 36, -8)), C("horntip", 3.4, 38.4, -8, 1.2, 3, 1.2, (-40, 0, 18), (4, 38, -8))))]
    def head(s, m):
        return [
            B("neck" + s, "body", piv(s, 6, 30, -10), m(C("fur", 3, 26, -19, 7.4, 9.4, 11, (-14, 0, 0), (6, 30, -10)), C("mane^t", 6.5, 34, -18, 0, 6, 9, (-14, 0, 0), (6, 34, -13)), C("mane^k", 10.6, 24, -19, 0, 13, 9, (0, 16, 0), (10, 30, -19))), (0, rz(s, -18), 0)),
            B("head" + s, "neck" + s, piv(s, 6.5, 33, -17), m(C("fur", 2.5, 28, -25, 9, 9, 8), C("fur", 3.4, 36, -24, 7.2, 2, 5), C("muzzle", 4, 29.6, -32, 6, 4.4, 7.4), C("black", 5, 32.6, -33, 4, 2.2, 1.4), C("fang", 4.2, 27.4, -31.6, 5.6, 2.4, 0),
                C("eye", 3.2, 33.4, -25.4, 2.4, 1.6, 1), C("eye", 8.4, 33.4, -25.4, 2.4, 1.6, 1), C("black", 2.6, 35, -26, 3.6, 1.4, 2, (0, 0, -18), (4, 35, -25)), C("black", 7.8, 35, -26, 3.6, 1.4, 2, (0, 0, 18), (10, 35, -25)),
                C("horn", 5.6, 37, -24, 2.8, 4, 2.8, (-16, 0, 0), (7, 37, -23)), C("horn", 6, 40.4, -22.6, 2, 3.6, 2, (-36, 0, 0), (7, 41, -22)), C("horntip", 6.4, 43, -20, 1.2, 3, 1.2, (-58, 0, 0), (7, 43, -20)),
                C("horn", 11, 34, -22, 2, 2, 4.6, (-22, 14, 0), (11, 35, -22)), C("horntip", 12, 35.6, -18.6, 1.3, 1.3, 4, (-36, 14, 0), (12, 36, -18)), C("horn", 1.2, 34, -22, 2, 2, 4.6, (-22, -14, 0), (3, 35, -22)),
                C("mane", 8.6, 36, -20, 2.4, 5, 1.2, (-18, 0, 20), (9, 37, -20)), C("mane", 3, 36, -20, 2.4, 5, 1.2, (-18, 0, -20), (5, 37, -20)), C("mane^k", 11.6, 26, -25, 0, 10, 9, (0, 24, 0), (11, 31, -25)))),
            B("jaw" + s, "head" + s, piv(s, 6.5, 29, -25), m(C("muzzle", 4.4, 26, -31.4, 5.2, 2.2, 7.4, (7, 0, 0), (7, 29, -25)), C("tongue", 5.6, 28, -30, 2.8, 0.8, 5), C("fang", 4.6, 28, -31.2, 4.8, 1.6, 0), C("mane^b", 4, 21, -26, 6, 6, 0)))]
    bones += sides(head)
    for f, z in (("f", -7), ("b", 13)):
        def leg(s, m):
            n = f"leg_{f}{s}"
            if f == "f":
                up = m(C("fur", 5, 14, -12, 7, 13, 9, (7, 0, 0), (8, 24, -7)), C("mane^k", 12.2, 13, -10, 0, 10, 7))
                low = m(C("leg", 6, 3, -10, 5, 12, 5.4, (-6, 0, 0), (8, 13, -7)))
            else:
                up = m(C("fur", 5, 13, 9, 6, 13, 8, (26, 0, 0), (8, 22, 13)))
                low = m(C("leg", 6, 3, 14, 4.6, 12, 5, (-20, 0, 0), (8, 13, 16.5)))
            paw = m(C("leg", 4.8, 0, z - 5, 7.6, 3.4, 8.4), *[C("claw", x, 0, z - 8.6, 1.4, 2, 4) for x in (5.2, 7.9, 10.6)])
            return [B(n, "body", piv(s, 7, 24, z), up), B(n + "_low", n, piv(s, 8, 13, z), low), B(n + "_paw", n + "_low", piv(s, 8, 3, z), paw)]
        bones += sides(leg)
    bones += [B("tail", "body", (0, 29, 17), [C("fur", -2.4, 26.6, 16, 4.8, 4.8, 10)] + [C("mane^t", 0, 30.6, 17, 0, 5, 9)], (25, 0, 0)),
              B("tail2", "tail", (0, 29, 26), [C("fur", -3.2, 25.8, 25, 6.4, 6.4, 9)] + both(C("mane^k", 3.4, 24, 26, 0, 10, 11, (0, 12, 0), (3, 29, 26))), (12, 0, 0)),
              B("tail3", "tail2", (0, 29, 34), [C("mane", -2, 27, 33, 4, 4, 7), C("mane^k", 0, 23, 35, 0, 12, 10)], (8, 0, 0))]
    pal = {"fur": (52, 47, 64), "chest": (88, 78, 94), "mane": (32, 26, 42), "horn": (166, 148, 112), "horntip": (220, 204, 164), "muzzle": (76, 66, 80), "black": (20, 16, 26), "eye": (255, 66, 24), "fang": (232, 224, 200), "tongue": (160, 44, 60), "leg": (58, 50, 70), "claw": (196, 184, 160)}
    return bones, pal

# =================================================================== Snow Blight: white and brown demon ape
def snow_blight():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 15, 4), [C("white", -8, 14, -2, 16, 11, 9), C("skin", -6, 11, 0, 12, 4, 8), C("white^b", -8, 9, 7.2, 16, 7, 0)] + both(C("white^b", 8.2, 9, -1, 0, 9, 9)), (18, 0, 0)),
        B("chest", "body", (0, 23, 2), [C("white", -12, 23, -7, 24, 14, 13), C("white", -10, 21, -5, 20, 3, 11), C("chestskin", -8, 24, -8.2, 16, 10, 2), C("brown", -10, 36, -5, 20, 4, 12), C("brown", -7, 26, 5, 14, 11, 3),
              C("brown^t", 0, 39, -6, 0, 6, 14), C("white^b", -11, 17, -7.4, 22, 8, 0, (6, 0, 0), (0, 24, -7))]
          + both(C("white", 8, 33, -5, 7, 7, 10, (0, 0, -14), (11, 36, 0)), C("white^t", 5, 39, -4, 0, 6, 10, (0, 0, 20), (5, 39, 0)), C("white^k", 12.2, 22, -6, 0, 17, 16, (0, 10, 0), (12, 31, -6))), (14, 0, 0)),
        B("head", "chest", (0, 33, -7), [C("white", -6, 30, -15, 12, 11, 9), C("face", -5, 30.6, -17, 10, 7.6, 3), C("brown", -6.4, 38, -17.6, 12.8, 2.6, 4), C("face", -2.4, 32.6, -18.4, 4.8, 2.6, 2), C("black", -1.8, 33.4, -18.8, 1.2, 1, 0.6), C("black", 0.6, 33.4, -18.8, 1.2, 1, 0.6),
              C("horn", -2, 40, -16.6, 4, 3.6, 4, (10, 0, 0), (0, 41, -15)), C("horn", -1.3, 43.2, -16.6, 2.6, 3.6, 2.6, (-6, 0, 0), (0, 44, -15)), C("horntip", -0.7, 46.4, -16.2, 1.4, 3.2, 1.4, (-24, 0, 0), (0, 47, -15)), C("white^t", -7, 40.6, -11, 14, 5, 0, (-20, 0, 0), (0, 41, -11))]
          + both(C("eye", 1.4, 36, -17.6, 2.4, 1.4, 1), C("white^k", 6.2, 27, -15, 0, 14, 12, (0, 22, 0), (6, 34, -15))), (-24, 0, 0)),
        B("jaw", "head", (0, 31, -12), [C("face", -5.4, 27, -17.4, 10.8, 3.2, 6.4), C("fang", -4.6, 30.2, -17.2, 9.2, 1.4, 0), C("white^b", -6, 21, -15, 12, 7, 0)] + both(C("fang", 2.4, 30, -17.9, 1.8, 3.6, 1.2)))]
    def arm(s, m):
        return [B("arm" + s, "chest", piv(s, 13, 33, -1), m(C("white", 11, 29, -6, 9, 11, 11), C("white", 12, 18, -4.4, 7, 13, 8), C("white^b", 20.2, 18, -6, 0, 14, 11), C("white^b", 12, 15, 4, 8, 8, 0)), (-24, 0, rz(s, -4))),
                B("forearm" + s, "arm" + s, piv(s, 15, 19, -1), m(C("brown", 11, 5, -5, 8.4, 15, 9), C("brown", 10.4, 4, -5.6, 9.6, 6, 10.2), C("brown^b", 20.2, 7, -5, 0, 9, 9), C("white^b", 10.8, 15, -5.4, 9, 6, 0)), (-12, 0, 0)),
                B("fist" + s, "forearm" + s, piv(s, 15, 5, -1), m(C("skin", 11, -3, -7, 9.4, 8, 10), *[C("skin", x, -3.2, -9.6, 2.6, 3.4, 3) for x in (11, 14.4, 17.8)], *[C("claw", x + 0.4, -3.2, -11, 1.6, 1.8, 1.6) for x in (11, 14.4, 17.8)]), (4, 0, 0))]
    def leg(s, m):
        return [B("leg" + s, "root", piv(s, 6, 14, 6), m(C("white", 3, 6, 2, 7.4, 10, 8), C("white^b", 10.6, 5, 2, 0, 8, 8)), (-20, 0, 0)),
                B("leg" + s + "_low", "leg" + s, piv(s, 6.5, 7, 5), m(C("brown", 3.4, 0, 3, 6, 8, 6)), (30, 0, 0)),
                B("foot" + s, "leg" + s + "_low", piv(s, 6.5, 2, 6), m(C("skin", 3, 0, -1, 7.2, 3, 10), *[C("claw", x, 0, -2.4, 1.4, 1.4, 1.6) for x in (3.4, 5.9, 8.4)]), (-10, 0, 0))]
    bones += sides(arm) + sides(leg)
    pal = {"white": (212, 218, 226), "brown": (124, 98, 78), "skin": (88, 76, 88), "chestskin": (162, 136, 130), "face": (122, 100, 104), "black": (38, 28, 34), "eye": (255, 214, 36), "horn": (176, 204, 224), "horntip": (226, 240, 250), "fang": (238, 234, 216), "claw": (52, 44, 52)}
    return bones, pal

def legs4(x, hip, knee, zf, zb, upper, lower):
    """Right/left pairs of the four-legged frame; upper/lower(f, m) give the cubes of each segment."""
    out = []
    for f, z in (("f", zf), ("b", zb)):
        def leg(s, m):
            n = f"leg_{f}{s}"
            return [B(n, "body", piv(s, x, hip, z), m(*upper(f))), B(n + "_low", n, piv(s, x, knee, z), m(*lower(f)))]
        out += sides(leg)
    return out

# =================================================================== Courtesan Bear: black bear crowned with parasite flowers
def courtesan_bear():
    bloom = []
    for i, (x, y, z, t) in enumerate(((-4.5, 20.4, -6, 18), (2, 20.6, -3, -14), (-2, 20, 2, 8), (3.4, 18.6, 3, -22), (-6, 17.6, 3, 24))):
        petal = "petal" if i % 2 == 0 else "petal2"
        bloom += [C("vine", x - 0.5, y - 2, z - 0.5, 1, 2.4, 1, (0, 0, t), (x, y - 2, z)), C(petal, x - 2.5, y, z - 2.5, 5, 0.8, 5, (t * 0.5, 45 * (i % 2), t), (x, y, z)), C("pollen", x - 1, y + 0.6, z - 1, 2, 1.4, 2, (t * 0.5, 0, t), (x, y, z))]
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 11, 0), [C("fur", -6.5, 8, -7, 13, 11, 8), C("fur", -6, 7.5, 0, 12, 10, 8, (-5, 0, 0), (0, 15, 0)), C("belly", -4, 6.6, -5, 8, 2, 10),
              C("fur^t", 0, 18, -7, 0, 4, 9, (-8, 0, 0), (0, 18, -3)), C("vine", -6.8, 12, -4, 0.6, 1, 10, (14, 0, 0), (-6.5, 12, 0)), C("vine", 6.2, 15, -2, 0.6, 1, 8, (-18, 0, 0), (6.5, 15, 0))]
          + bloom + both(C("fur^b", 5.8, 4.5, -5, 0, 6, 9))),
        B("head", "body", (0, 12, -7), [C("fur", -5, 10, -13, 10, 9, 7), C("muzzle", -2.6, 10, -17, 5.2, 4, 4), C("black", -1.4, 12.6, -17.6, 2.8, 1.8, 1), C("fang", -2.2, 9.2, -16.6, 4.4, 1.4, 0), C("muzzle", -2, 8.2, -15.6, 4, 1.8, 4, (8, 0, 0), (0, 10, -12)),
              C("horn", -0.9, 18.5, -12, 1.8, 2.4, 1.8, (20, 0, 0), (0, 19, -11)), C("horntip", -0.5, 20.6, -11.4, 1, 1.8, 1, (38, 0, 0), (0, 21, -11)),
              C("petal", 0.5, 19, -10, 4.4, 0.8, 4.4, (-16, 30, 18), (2.5, 19, -8)), C("pollen", 1.9, 19.6, -8.6, 1.6, 1.2, 1.6, (-16, 0, 18), (2.5, 19, -8))]
          + both(C("eye", 1.6, 14.8, -13.4, 1.6, 1.2, 1), C("black", 1, 16, -13.6, 3, 1, 1.4, (0, 0, 16), (1.5, 16, -13)), C("fur", 3, 17.6, -11, 3, 3.4, 1.6, (0, 0, 22), (4, 18, -10)), C("fur^k", 5.1, 9, -12, 0, 9, 7, (0, 20, 0), (5, 14, -12))))]
    def up(f):
        if f == "f":
            return (C("fur", 2.6, 5, -6.6, 5, 10, 5.6, (6, 0, 0), (5, 11, -4)), C("fur^k", 7.7, 6, -5, 0, 7, 6))
        return (C("fur", 2.6, 4.6, 2.6, 5, 9, 6, (-8, 0, 0), (5, 11, 5)),)
    def low(f):
        z = -4 if f == "f" else 5
        out = (C("leg", 3, 1, z - 2.2, 4.2, 5, 4.4), C("leg", 2.6, 0, z - 4, 5, 2, 6))
        if f == "f":                                  # mace-like claws: a knot of bone spurs
            return out + (C("claw", 2.2, 0, z - 6, 5.8, 2.8, 2.4), C("claw", 3, 2.4, z - 5.6, 1.2, 1.6, 1.2, (24, 0, 0), (3, 3, z - 5)), C("claw", 6, 2.4, z - 5.6, 1.2, 1.6, 1.2, (24, 0, 0), (6, 3, z - 5)),
                          C("horntip", 2.6, 0, z - 7.6, 1.2, 1.2, 1.8), C("horntip", 4.5, 0, z - 7.6, 1.2, 1.2, 1.8), C("horntip", 6.4, 0, z - 7.6, 1.2, 1.2, 1.8))
        return out + tuple(C("claw", x, 0, z - 5, 0.9, 1, 1.2) for x in (3, 4.6, 6.2))
    bones += legs4(5, 11, 5, -4, 5, up, low)
    pal = {"fur": (44, 38, 46), "belly": (70, 58, 60), "leg": (34, 30, 38), "muzzle": (104, 82, 72), "black": (24, 18, 22), "eye": (255, 74, 58), "horn": (150, 122, 86), "horntip": (212, 196, 154),
           "claw": (172, 160, 140), "fang": (234, 226, 204), "petal": (224, 98, 156), "petal2": (236, 214, 232), "pollen": (240, 192, 56), "vine": (74, 112, 58)}
    return bones, pal

# =================================================================== thorn deer
def thorn_deer():
    plates = []
    for z, h in ((-5, 3), (-2, 4), (1, 3.4), (4, 2.6)):
        plates += [C("thorn", -0.6, 20.6, z, 1.2, h, 1.4, (-26, 0, 0), (0, 21, z + 0.7))]
    # two different antlers, each one rigid piece: the right one taller, the left one swept back
    R, Rp, L, Lp = (-12, 0, 22), (-2, 25.5, -12), (-32, 0, -26), (2, 25.5, -12)
    ant = [C(m, x, y, z, w, h, d, R, Rp) for m, x, y, z, w, h, d in (("antler", -2.7, 25.5, -12.7, 1.4, 6, 1.4), ("antler", -4.7, 30.3, -12.6, 2.2, 1.2, 1.2), ("antler", -4.9, 30.3, -12.6, 1.2, 5, 1.2),
           ("antlertip", -4.8, 35.3, -12.5, 1, 3, 1), ("antlertip", -2.5, 31.5, -12.5, 1, 4, 1), ("antlertip", -6.9, 32.8, -12.5, 2, 1, 1), ("antlertip", -6.9, 33.8, -12.5, 1, 2.6, 1))]
    ant += [C(m, x, y, z, w, h, d, L, Lp) for m, x, y, z, w, h, d in (("antler", 1.3, 25.5, -12.7, 1.4, 5, 1.4), ("antler", 2.5, 29.3, -12.6, 2.2, 1.2, 1.2), ("antler", 3.7, 29.3, -12.6, 1.2, 4.6, 1.2),
           ("antlertip", 3.8, 33.9, -12.5, 1, 2.6, 1), ("antlertip", 1.4, 30.5, -12.5, 1, 3, 1))]
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 16, 0), [C("hide", -4, 13, -7, 8, 8, 8), C("hide", -3.5, 13.6, 0, 7, 7, 7, (-5, 0, 0), (0, 20, 0)), C("pale", -2.6, 12.4, -5, 5.2, 1.6, 9), C("pale^b", -2.5, 9.6, -7.2, 5, 5, 0, (10, 0, 0), (0, 14, -7))]
          + plates + both(C("leaf^b", 4.1, 17, 0, 0, 3.4, 5, (0, 8, 0), (4, 19, 0)), C("leaf", 2.2, 19.8, 2, 2.4, 0.6, 2.6, (0, 30, 20), (3, 20, 3)))),
        B("head", "body", (0, 17, -7), [C("hide", -2, 15, -10.6, 4, 9, 4.4, (22, 0, 0), (0, 16, -8)), C("hide", -2.8, 21, -15, 5.6, 5, 5), C("muzzle", -1.8, 21, -19, 3.6, 3, 4.2), C("black", -1, 22.6, -19.6, 2, 1.4, 1), C("pale^b", -2, 12, -11, 4, 9, 0, (24, 0, 0), (0, 20, -10))]
          + both(C("eye", 1.5, 23.6, -15.4, 1.4, 1.2, 1), C("hide", 2.4, 24, -12, 4, 2, 1, (0, 0, 24), (2.4, 25, -12)))
          # two different antlers: the right one taller, the left one swept back
          + ant)]
    def up(f):
        if f == "f":
            return (C("hide", 1.6, 8, -5.6, 2.8, 8, 3.2, (6, 0, 0), (3, 15, -4)),)
        return (C("hide", 1.4, 9, 3.6, 3.2, 7.5, 4, (22, 0, 0), (3, 15, 5)),)
    def low(f):
        z = -4 if f == "f" else 6
        if f == "f":
            return (C("leg", 2.2, 1.5, -5, 1.8, 7.5, 2), C("black", 1.9, 0, -6, 2.4, 1.8, 3))
        return (C("leg", 2.2, 1.5, 6, 1.8, 8.5, 2, (-12, 0, 0), (3, 8, 7)), C("black", 1.9, 0, 4.6, 2.4, 1.8, 3))
    bones += legs4(3, 14, 8, -4, 6, up, low)
    bones += [B("tail1", "body", (0, 19, 7), [C("hide", -1.5, 17.6, 6.5, 3, 3, 3.4, (30, 0, 0), (0, 19, 7)), C("leaf^k", 0, 14, 8, 0, 6, 6, (26, 0, 0), (0, 19, 8))])]
    pal = {"hide": (122, 90, 62), "pale": (190, 170, 130), "muzzle": (150, 120, 92), "leg": (92, 68, 50), "black": (36, 28, 24), "eye": (130, 255, 120), "antler": (172, 148, 112), "antlertip": (222, 208, 170),
           "thorn": (80, 62, 46), "leaf": (86, 132, 58)}
    return bones, pal

# =================================================================== frost fox
def frost_fox():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 8, 0), [C("snow", -3, 5.6, -5, 6, 5.6, 6), C("snow", -2.5, 5.8, 1, 5, 4.6, 5), C("grey^t", 0, 10.6, -4, 0, 3, 10, (-3, 0, 0), (0, 11, 0)), C("pale^b", -3, 3, -5.2, 6, 5, 0, (10, 0, 0), (0, 8, -5))]
          + both(C("snow^b", 3.1, 3.4, -4, 0, 5, 9))),
        B("head", "body", (0, 9, -5), [C("snow", -3.4, 8.6, -10, 6.8, 5.6, 5.4), C("pale", -1.4, 8.6, -13.6, 2.8, 2.4, 3.8), C("black", -0.8, 10.2, -14.2, 1.6, 1.2, 1), C("horn", -0.6, 13.8, -9, 1.2, 2.4, 1.2, (22, 0, 0), (0, 14, -8)), C("horntip", -0.4, 15.9, -8.4, 0.8, 1.6, 0.8, (40, 0, 0), (0, 16, -8))]
          + both(C("eye", 1.2, 11.6, -10.4, 1.5, 1, 1), C("grey", 1.4, 13.4, -7.6, 2.6, 4.6, 1.2, (-6, 0, 18), (2.6, 14, -7)), C("black", 1.9, 16.6, -7.8, 1.6, 2, 1.2, (-6, 0, 18), (2.6, 14, -7)), C("pale^k", 3.5, 6.8, -9, 0, 6, 6, (0, 28, 0), (3.4, 10, -9))))]
    def up(f):
        if f == "f":
            return (C("snow", 0.8, 3, -4.2, 2.4, 5, 2.6),)
        return (C("snow", 0.7, 3.2, 2.4, 2.8, 5, 3.6, (24, 0, 0), (2, 7, 4)),)
    def low(f):
        z = -3 if f == "f" else 4
        return (C("grey", 1.1, 1, z - 0.9 + (0.8 if f == "b" else 0), 1.8, 3.4, 1.8), C("paw", 0.9, 0, z - 1.8, 2.2, 1.2, 2.8))
    bones += legs4(2, 6, 3, -3, 4, up, low)
    bones += [B("tail1", "body", (0, 9, 6), [C("snow", -2.4, 6.8, 4.5, 4.8, 4.6, 7, (6, 0, 0), (0, 9, 6))] + both(C("snow^k", 2.5, 6, 6, 0, 6, 6, (6, 8, 0), (0, 9, 6)))),
              B("tail2", "tail1", (0, 9, 11), [C("snow", -3.2, 7.4, 10, 6.4, 6, 7, (4, 0, 0), (0, 10, 11)), C("grey", -2.2, 8.6, 16.6, 4.4, 4, 3.4, (2, 0, 0), (0, 10, 11))]
                + both(C("pale^k", 3.3, 6.4, 11, 0, 8, 10, (12, 10, 0), (0, 10, 11))))]
    pal = {"snow": (222, 230, 242), "pale": (242, 244, 246), "grey": (142, 156, 180), "paw": (100, 112, 136), "black": (30, 32, 46), "eye": (110, 214, 255), "horn": (150, 200, 232), "horntip": (212, 240, 255)}
    return bones, pal

# =================================================================== plains runner: two-legged hunter with sickle claws
def plains_runner():
    bones = [B("root", None, (0, 0, 0)),
        B("body", "root", (0, 18, 0), [C("plume", -4, 14, -6, 8, 8.4, 8), C("plume", -3, 15, 2, 6, 6.4, 6, (-6, 0, 0), (0, 19, 2)), C("belly", -2.6, 12.8, -5, 5.2, 1.8, 8), C("stripe^t", 0, 21.8, -5, 0, 3.6, 12, (-6, 0, 0), (0, 22, 0)), C("belly^b", -3, 10, -6.2, 6, 6, 0, (12, 0, 0), (0, 16, -6))]
          + both(C("plume^k", 4.1, 13.6, -4, 0, 8, 11, (0, 8, 0), (4, 18, -4)))),
        B("head", "body", (0, 20, -6), [C("plume", -2, 18.4, -9, 4, 10, 4.4, (24, 0, 0), (0, 20, -6)), C("skull", -2.8, 25, -15, 5.6, 5, 6), C("jaw", -1.8, 26, -21, 3.6, 3, 6.4), C("jaw", -1.6, 24, -20, 3.2, 1.6, 6, (10, 0, 0), (0, 25, -14)),
              C("fang", -1.9, 25.2, -20.6, 3.8, 1.4, 0), C("black", -1.2, 28, -21.4, 2.4, 1, 0.8), C("crest^t", 0, 29.4, -13, 0, 6, 10, (-18, 0, 0), (0, 30, -12))]
          + both(C("eye", 1.4, 27.8, -15.4, 1.6, 1.2, 1), C("black", 1, 29.2, -15.6, 2.8, 1, 1.4, (0, 0, 18), (1.5, 29, -15)), C("horn", 1.8, 29.6, -11, 1.2, 1.2, 4.6, (24, 14, 0), (2, 30, -11))))]
    def limb(s, m):
        return [B("leg" + s, "body", piv(s, 3, 16, 2), m(C("plume", 2.4, 8.6, -1, 3.4, 9, 5), C("plume^b", 5.9, 7, -1, 0, 5, 6)), (-20, 0, 0)),
                B("leg" + s + "_low", "leg" + s, piv(s, 4.5, 9, 1), m(C("shank", 3.2, 1.4, 0.4, 2, 8.6, 2.2)), (32, 0, 0)),
                B("foot" + s, "leg" + s + "_low", piv(s, 4.5, 2, 3), m(C("shank", 2.8, 0, -1, 3, 1.6, 4), C("shank", 2.6, 0, -4, 1, 1, 3.6), C("shank", 5, 0, -4, 1, 1, 3.6), C("claw", 2.8, 0, -5.4, 0.7, 0.8, 1.6), C("claw", 5.2, 0, -5.4, 0.7, 0.8, 1.6),
                                                          C("claw", 3.8, 1.2, -1.6, 1, 3, 1.2, (-30, 0, 0), (4.3, 2, -1)), C("claw", 3.9, 3.6, -3.2, 0.8, 1, 2.2, (30, 0, 0), (4.3, 4, -2))), (-12, 0, 0)),
                B("arm" + s, "body", piv(s, 4, 17, -5), m(C("plume", 3.4, 12.6, -6, 1.8, 5, 2), C("shank", 3.6, 10, -6.4, 1.4, 3, 1.6), C("claw", 3.6, 8.4, -7, 0.6, 2, 0.8), C("claw", 4.6, 8.4, -7, 0.6, 2, 0.8), C("crest^b", 5.3, 9, -6, 0, 8, 6)), (-30, 0, 0))]
    bones += sides(limb)
    prev, z = "body", 7
    for i, (w, ln) in enumerate(((4.4, 7), (3, 7), (1.8, 7))):
        n = f"tail{i + 1}"
        cubes = [C("plume" if i < 2 else "stripe", -w / 2, 19 - w / 2, z - 0.5, w, w, ln + 0.5)]
        if i == 2:
            cubes += [C("crest^k", 0, 16, z + 1, 0, 7, 9), C("crest^t", 0, 19, z + 2, 0, 5, 7)]
        bones.append(B(n, prev, (0, 19, z), cubes, (5, 0, 0))); prev = n; z += ln
    pal = {"plume": (176, 132, 68), "stripe": (92, 62, 42), "belly": (224, 204, 154), "skull": (126, 88, 56), "jaw": (158, 116, 70), "crest": (178, 54, 38), "shank": (118, 100, 80),
           "claw": (52, 42, 36), "black": (34, 24, 20), "horn": (216, 198, 142), "fang": (234, 228, 208), "eye": (255, 206, 40)}
    return bones, pal

MODELS = {"horned_wolf": horned_wolf, "guiltylowe": guiltylowe, "orthrus": orthrus, "snow_blight": snow_blight,
          "courtesan_bear": courtesan_bear, "thorn_deer": thorn_deer, "frost_fox": frost_fox, "plains_runner": plains_runner}

# =================================================================== body length
SQUAT = {"swamp_toad", "lake_turtle", "benescy"}           # these are meant to be short

def lengthen(name, bones, factor=0.45):
    """Quadrupeds get a longer trunk: the body bone's cubes are stretched along z and everything hanging from it moves rigidly with its end."""
    byname = {b["name"]: b for b in bones}
    if name in SQUAT or "leg_f_r" not in byname or "leg_b_r" not in byname or "body" not in byname or not byname["body"]["cubes"]:
        return bones
    zs = [v for c in byname["body"]["cubes"] for v in (c[3], c[3] + c[6])]
    size, mid = max(zs) - min(zs), (max(zs) + min(zs)) / 2
    extra, core = size * factor / 2, max(1.0, size / 6)
    at = lambda z: z + extra * max(-1.0, min(1.0, (z - mid) / core))
    for b in bones:
        if b["name"] == "body":
            out = []
            for c in b["cubes"]:
                z0, z1 = at(c[3]), at(c[3] + c[6])
                q = (c[0], c[1], c[2], z0, c[4], c[5], z1 - z0)
                if len(c) > 7:
                    q += (c[7], (c[8][0], c[8][1], at(c[8][2])))
                out.append(q)
            b["cubes"] = out
            continue
        top = b
        while top["parent"] not in (None, "root", "body"):
            top = byname[top["parent"]]
        if top["parent"] != "body":
            continue
        # the shift comes from the subtree's untouched anchor, so compute it before that anchor moves
        dz = top.setdefault("_dz", at(top["pivot"][2]) - top["pivot"][2])
        b["_move"] = dz
    for b in bones:
        dz = b.pop("_move", 0.0)
        b.pop("_dz", None)
        if dz:
            b["pivot"] = [b["pivot"][0], b["pivot"][1], b["pivot"][2] + dz]
            b["cubes"] = [(c[0], c[1], c[2], c[3] + dz) + tuple(c[4:7]) + ((c[7], (c[8][0], c[8][1], c[8][2] + dz)) if len(c) > 7 else ()) for c in b["cubes"]]
    return bones

# =================================================================== painter
def ramp(base):
    """Six shades with the shadows pulled towards blue and the lights towards warm."""
    out = []
    for k, f in enumerate((0.50, 0.66, 0.83, 1.0, 1.14, 1.28)):
        shift = (k - 3) * 3
        out.append((max(0, min(255, int(base[0] * f + shift))), max(0, min(255, int(base[1] * f))), max(0, min(255, int(base[2] * f - shift)))))
    return out

JAG = (0, 2, 1, 3, 0, 1, 4, 2, 0, 3, 1, 2)

def paint(mat, edge, face, pw, ph, pts, cube, pal, rnd):
    _, x0, y0, z0, w, h, d = cube[:7]
    colours = ramp(pal[mat])
    img = Image.new("RGBA", (pw, ph)); px = img.load()
    stroke = [[0] * pw for _ in range(ph)]
    for i in range(pw):
        j = -rnd.randrange(3)
        while j < ph:
            ln, v = rnd.choice((2, 3, 3, 4)), rnd.choice((-1, 0, 0, 0, 1))
            for t in range(max(0, j), min(ph, j + ln)):
                stroke[t][i] = v
            j += ln
    for j in range(ph):
        for i in range(pw):
            x, y, z = pts(i, j)
            fy = (y - y0) / h if h else 0.5
            k = 1.7 + 2.0 * fy + (0.9 if face == "up" else -1.2 if face == "down" else 0) + stroke[j][i] * 0.75
            if mat in ("horn", "horntip", "claw", "antler", "antlertip"):
                k = 3.4 - (1.6 if int((y * 1.3 + z) % 3) == 0 else 0) + (0.8 if face == "up" else 0)
            elif mat in ("snake", "snakebelly"):
                k = 3 + (1 if face == "up" else -1 if face == "down" else 0) - (1.5 if (i + (j // 2) % 2 * 2) % 4 == 0 else 0) - (0.8 if j % 2 else 0)
            elif mat == "fang":
                k = 4 if j else 3
            elif mat in ("black", "tongue"):
                k = 2 + (1 if face == "up" else 0)
            col = colours[int(max(0, min(5, round(k))))]
            if mat == "eye":
                col = colours[4] if face not in ("down",) else colours[1]
                if face in ("north", "south") and i == pw // 2 and pw > 1:
                    col = (40, 8, 6)
                elif j == 0 and ph > 1:
                    col = colours[5]
            alpha = 255
            if mat == "fang" and min(w, d) == 0:                                  # a row of teeth
                along = i
                if along % 2 == 1 and (j > 0 if face != "down" else True):
                    alpha = 0
            elif edge and min(w, h, d) == 0:
                fz = (z - z0) / d if d else 0.5
                fx = (x - x0) / w if w else 0.5
                if edge == "b":
                    t = JAG[i % 12]; alpha = 0 if (y - y0) < t else 255
                elif edge == "t":
                    t = JAG[i % 12]; alpha = 0 if (y0 + h - y) < t + (1 if i % 3 == 0 else 0) else 255
                elif edge == "k":
                    row = int(y - y0)
                    t = JAG[(row * 5) % 12]
                    if (z0 + d - z) < t + (row % 2) or min(y - y0, y0 + h - y) < JAG[int(z * 1.7) % 12] * 0.6:
                        alpha = 0
            px[i, j] = col + (alpha,)
    return img

def build(name, assets):
    bones, pal = MODELS[name]()
    lengthen(name, bones)
    rnd = random.Random("alex-" + name)
    cubes = [c for b in bones for c in b["cubes"]]
    faces = []
    for i, c in enumerate(cubes):
        x, y, z, w, h, d = c[1:7]
        V = lambda a, b_, cc, x=x, y=y, z=z, w=w, h=h, d=d: (x + a * w, y + b_ * h, z + cc * d)
        spec = {"north": (V(1, 1, 0), V(0, 1, 0), V(1, 0, 0), w, h), "south": (V(0, 1, 1), V(1, 1, 1), V(0, 0, 1), w, h), "east": (V(1, 1, 1), V(1, 1, 0), V(1, 0, 1), d, h),
                "west": (V(0, 1, 0), V(0, 1, 1), V(0, 0, 0), d, h), "up": (V(0, 1, 0), V(1, 1, 0), V(0, 1, 1), w, d), "down": (V(0, 0, 1), V(1, 0, 1), V(0, 0, 0), w, d)}
        for face, (o, u, v, fw, fh) in spec.items():
            if fw > 0 and fh > 0:
                faces.append((i, face, max(1, round(fw)), max(1, round(fh)), o, u, v))
    for tw in (128, 256, 512):
        uv, x, y, row = {}, 0, 0, 0
        for f in sorted(faces, key=lambda f: -f[3]):
            if x + f[2] > tw:
                x, y, row = 0, y + row + 1, 0
            uv[(f[0], f[1])] = (x, y, f[2], f[3]); x += f[2] + 1; row = max(row, f[3])
        th = 64
        while th < y + row:
            th *= 2
        if th <= tw:
            break
    img = Image.new("RGBA", (tw, th)); glow = Image.new("RGBA", (tw, th))
    for i, face, pw, ph, o, u, v in faces:
        c = cubes[i]
        mat, _, edge = c[0].partition("^")
        pts = lambda a, b_, o=o, u=u, v=v, pw=pw, ph=ph: tuple(o[k] + (a + 0.5) / pw * (u[k] - o[k]) + (b_ + 0.5) / ph * (v[k] - o[k]) for k in range(3))
        tile = paint(mat, edge, face, pw, ph, pts, c, pal, rnd)
        at = uv[(i, face)][:2]
        img.paste(tile, at)
        if mat == "eye":
            glow.paste(tile, at)
    img.save(f"{assets}/textures/entity/{name}.png"); glow.save(f"{assets}/textures/entity/{name}_glowmask.png")
    out, i = [], 0
    for b in bones:
        o = {"name": b["name"], "pivot": list(b["pivot"])}
        if b["parent"]:
            o["parent"] = b["parent"]
        if b["rot"]:
            o["rotation"] = list(b["rot"])
        cl = []
        for c in b["cubes"]:
            q = {"origin": [round(v, 2) for v in c[1:4]], "size": [round(v, 2) for v in c[4:7]],
                 "uv": {f: {"uv": list(uv[(i, f)][:2]), "uv_size": list(uv[(i, f)][2:])} for f in ("north", "south", "east", "west", "up", "down") if (i, f) in uv}}
            if len(c) > 7:
                q["rotation"] = [float(v) for v in c[7]]; q["pivot"] = [round(v, 2) for v in c[8]]
            cl.append(q); i += 1
        if cl:
            o["cubes"] = cl
        out.append(o)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{name}", "texture_width": tw, "texture_height": th,
           "visible_bounds_width": 6, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": out}]}
    json.dump(geo, open(f"{assets}/geckolib/models/entity/{name}.geo.json", "w"), separators=(",", ":"))
    return bones, f"{tw}x{th}", len(cubes)
