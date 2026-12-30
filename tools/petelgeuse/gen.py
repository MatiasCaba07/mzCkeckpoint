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

PIEL_S, PELO_S = (167, 196, 202), (12, 25, 34)          # colores tomados de skin_petelgeuse.png
ROJOS = ((151, 25, 28), (141, 11, 25), (142, 11, 25))
RIBETE = {(164, 64, 65): (150, 58, 208), (84, 33, 45): (84, 30, 122)}
VENA = (92, 36, 128, 255)
BOINA, RIBETE_BOINA = (66, 34, 80), (196, 188, 214)

def skin(phase=1):
    """Skin 64x64 (formato estandar de jugador, con capa exterior): la de skin_petelgeuse.png, alterada segun la fase.
    Zona libre (56..64, 16..32): colores de boca, cejas y pupilas de las expresiones."""
    im = Image.open(os.path.join(HERE, "skin_petelgeuse.png")).convert("RGBA"); d = ImageDraw.Draw(im); px = im.load()
    if phase >= 2:                       # posesion: ribetes violetas, manos tomadas, venas y ojos encendidos
        for x in range(64):
            for y in range(64):
                c = px[x, y]
                if c[3] and c[:3] in RIBETE: px[x, y] = RIBETE[c[:3]] + (255,)
        for x0, x1, y in ((40, 56, 30), (32, 48, 62)):            # manos: dos filas de piel al final de cada brazo
            for x in range(x0, x1):
                px[x, y] = (110, 80, 150, 255) if x % 2 else (132, 110, 168, 255)
                px[x, y + 1] = (52, 20, 82, 255)
        for q in ((8, 11), (9, 12), (15, 11), (14, 12), (8, 14), (9, 15), (15, 13), (14, 15), (10, 15)): px[q] = VENA
    if phase == 3:                       # locura: cuenca negra, pupila roja, sangre hasta el menton
        for x in (9, 14): px[x, 12] = (20, 6, 24, 255)
        for x in (10, 13): px[x, 12] = (255, 36, 48, 255)
        for q in ((9, 13), (14, 13), (9, 14), (14, 14), (10, 11), (13, 11)): px[q] = VENA
        for q in ((10, 14), (13, 15), (10, 13), (13, 13)): px[q] = ROJOS[0] + (255,)
    elif phase == 2:
        for x in (10, 13): px[x, 12] = (224, 40, 110, 255)
    pupila = {1: (8, 6, 10), 2: (224, 40, 110), 3: (255, 36, 48)}[phase]
    for box, col in (((56, 16, 60, 20), (66, 10, 26)), ((60, 16, 64, 20), PELO_S), ((56, 20, 60, 24), (238, 238, 232)), ((60, 20, 64, 24), pupila), ((56, 24, 60, 28), PIEL_S)):
        noise(d, box, col, 2)
    for x in range(56, 64):                                  # pelo en 3D: mechones verticales
        noise(d, (x, 28, x + 1, 36), (23, 42, 46) if x % 3 == 1 else PELO_S, 2)
    noise(d, (56, 36, 64, 44), BOINA, 3); noise(d, (56, 44, 64, 48), RIBETE_BOINA, 3)
    return im

def hair(m, y, z, v=0):
    """Corte en honguito en 3D sobre el hueso head. y = base de la cabeza, z = su centro, v = fila de la skin en el atlas."""
    def c(x0, y0, z0, w, h, depth):
        uv = {f: ([56, v + 28], [8, min(8, max(1, h))]) for f in FACES}
        uv["up"] = uv["down"] = ([56, v + 28], [8, 8])
        m.cube("head", (x0, y + y0, z + z0), (w, h, depth), uv)
    c(-5.2, 5, -5.2, 10.4, 2.4, 10.4)                        # ala del honguito
    c(-4.7, 7.4, -4.7, 9.4, 1.6, 9.4); c(-3.6, 9, -3.6, 7.2, 1, 7.2); c(-2, 10, -2, 4, .6, 4)        # cupula
    for x in (-5.2, 4.2): c(x, 3.4, -2.6, 1, 1.6, 7.8)       # caida a los lados
    c(-4.2, 2.4, 4.2, 8.4, 2.6, 1)                           # nuca
    for x, h in ((-5.2, 1.6), (-3.6, .8), (-2, .5), (-.6, .9), (1, .5), (2.4, .8), (4, 1.6)):       # flequillo desparejo sobre las cejas
        c(x, 5 - h, -5.2, 1.2, h, 1)
    def cap(y0, w, h, sv):                                   # boina
        uv = {f: ([56, v + sv], [8, 4 if sv == 44 else 8]) for f in FACES}
        m.cube("head", (-w / 2, y + y0, z - w / 2), (w, h, w), uv)
    cap(10.3, 7.8, .5, 44); cap(10.8, 7, 1.2, 36); cap(12, 4.4, .6, 36)

def flat(im):
    """Funde la capa exterior sobre la base: la arana se dibuja sin transparencia (entitySolid)."""
    out = im.copy()
    for box, at in (((32, 0, 64, 16), (0, 0)), ((16, 32, 40, 48), (16, 16))):
        out.alpha_composite(im.crop(box), at)
    return out

MAT = {"limb": (0, 0), "cloak": (16, 0), "collar": (32, 0), "skin": (48, 0), "hair": (0, 16), "face": (16, 16), "hand": (32, 16), "claw": (48, 16), "jaw": (32, 32), "hdark": (0, 32), "halt": (16, 32), "hedge": (48, 32)}
def atlas():
    im = Image.new("RGBA", (128, 112)); d = ImageDraw.Draw(im)
    im.paste(flat(skin(3)), (0, 48))
    mad_face(im)
    def tile(n, c, j): x, y = MAT[n]; noise(d, (x, y, x + 16, y + 16), c, j); return x, y
    x, y = tile("limb", (16, 9, 26), 5)
    for i in range(16):
        d.point((x, y + i), (96, 32, 176, 255)); d.point((x + 15, y + i), (70, 24, 130, 255))
    x, y = tile("cloak", (19, 16, 35), 5)
    x, y = tile("collar", (84, 33, 45), 4); d.line([x, y + 3, x + 15, y + 3], fill=(164, 64, 65, 255))
    for k in (3, 10): d.line([x + k, y + 8, x + k + 3, y + 12], fill=(164, 64, 65, 255)); d.line([x + k + 3, y + 8, x + k, y + 12], fill=(164, 64, 65, 255))
    tile("skin", PIEL_S, 3); tile("hair", (16, 32, 42), 6)
    x, y = tile("face", (200, 216, 174), 3)
    d.rectangle([x, y, x + 15, y + 2], fill=(38, 104, 66, 255))
    for px in (x + 1, x + 6, x + 7, x + 12, x + 14): d.line([px, y + 3, px, y + 4], fill=(38, 104, 66, 255))
    for ex in (x + 3, x + 10): d.ellipse([ex, y + 5, ex + 3, y + 8], fill=(58, 22, 36, 255)); d.point((ex + 1, y + 7), (170, 40, 60, 255))
    d.rectangle([x + 4, y + 11, x + 11, y + 14], fill=(92, 14, 34, 255))
    for px in (x + 4, x + 6, x + 9, x + 11): d.point((px, y + 11), (236, 232, 214, 255)); d.point((px, y + 14), (236, 232, 214, 255))
    x, y = tile("hand", (30, 8, 46), 6)
    for i in range(16): d.point((x + i, y), (140, 52, 220, 255)); d.point((x, y + i), (140, 52, 220, 255))
    tile("claw", (112, 38, 180), 14)
    tile("hdark", HRGB["dark"], 2); tile("halt", HRGB["alt"], 2); tile("hedge", HRGB["edge"], 2)
    x, y = tile("jaw", (70, 8, 24), 4)
    for i in range(0, 15, 3): d.rectangle([x + i, y, x + i + 1, y + 2], fill=(236, 232, 214, 255)); d.rectangle([x + i + 1, y + 13, x + i + 2, y + 15], fill=(236, 232, 214, 255))
    return im

# Manos Invisibles: atlas propio 64x16 (cuerpo, cuerpo claro, borde violeta, pliegue)
HMAT = {"dark": 0, "alt": 16, "edge": 32, "crease": 48}
HRGB = {"dark": (23, 3, 36), "alt": (32, 6, 50), "edge": (114, 42, 134), "crease": (46, 12, 66)}
def hand_atlas():
    im = Image.new("RGBA", (64, 16)); d = ImageDraw.Draw(im)
    for n, x in HMAT.items(): noise(d, (x, 0, x + 16, 16), HRGB[n], 2)
    return im
def hmat(n): return {f: ([HMAT[n], 0], [16, 16]) for f in FACES}

def expand(c):
    """Un cubo con borde = el cubo + una cascara invertida (tamano X negativo) que solo se ve por detras: contorno violeta."""
    yield c
    t = c.get("hull", 0)
    if t:   # ends = tapas del borde en (z minimo, z maximo); en las articulaciones se omiten para que no asomen lineas
        (x, y, z), (w, h, d) = c["origin"], c["size"]; n, so = c["ends"]
        uv = {f: v for f, v in (c.get("edge") or hmat("edge")).items() if not (f == "north" and not n) and not (f == "south" and not so)}
        yield dict(origin=[x + w + t, y - t, z - (t if n else 0)], size=[-(w + 2 * t), h + 2 * t, d + (t if n else 0) + (t if so else 0)], uv=uv, inflate=0, hull=0)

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
    def cube(s, bone, origin, size, uv, inflate=0, hull=0, ends=(True, True), edge=None):
        next(b for b in s.bones if b["name"] == bone)["cubes"].append(dict(origin=list(origin), size=list(size), uv=uv, inflate=inflate, hull=hull, ends=ends, edge=edge))

def human():
    m = Model("petelgeuse", 64, 64); B, C = m.bone, m.cube
    B("root", None, (0, 0, 0)); B("hips", "root", (0, 12, 0)); B("torso", "hips", (0, 12, 0)); B("chest", "torso", (0, 18, 0)); B("head", "chest", (0, 24, 0))
    C("torso", (-4, 12, -2), (8, 6, 4), boxuv(16, 16, 8, 12, 4, 6, 6)); C("chest", (-4, 18, -2), (8, 6, 4), boxuv(16, 16, 8, 12, 4, 0, 6))
    C("torso", (-4, 12, -2), (8, 6, 4), boxuv(16, 32, 8, 12, 4, 6, 6), .25); C("chest", (-4, 18, -2), (8, 6, 4), boxuv(16, 32, 8, 12, 4, 0, 6), .25)
    C("head", (-4, 24, -4), (8, 8, 8), boxuv(0, 0, 8, 8, 8)); C("head", (-4, 24, -4), (8, 8, 8), boxuv(32, 0, 8, 8, 8), .5)
    def solid(x, y): return {f: ([x, y], [4, 4]) for f in FACES}
    hair(m, 24, 0)
    B("mouth", "head", (0, 25.25, -4.55)); C("mouth", (-1.25, 24.75, -4.56), (2.5, .5, .1), solid(56, 16))
    for side, sx in (("right", -1), ("left", 1)):
        x = -2.5 if sx < 0 else 2.5
        B(side + "_brow", "head", (x, 28.6, -4.6)); C(side + "_brow", (x - 1.3, 28.35, -4.58), (2.6, .55, .1), solid(60, 16))
        B(side + "_pupil", "head", (1.5 * sx, 27.5, -4.6)); C(side + "_pupil", (1.5 * sx - .5, 27, -4.6), (1, 1, .1), solid(60, 20))
    for side, sx, au, lu in (("right", -1, (40, 16), (0, 16)), ("left", 1, (32, 48), (16, 48))):
        ax = -8 if sx < 0 else 4; px = 5 * sx
        B(side + "_arm", "chest", (px, 22, 0)); B(side + "_forearm", side + "_arm", (6 * sx, 18, 0)); B(side + "_hand", side + "_forearm", (6 * sx, 14, 0))
        C(side + "_arm", (ax, 18, -2), (4, 6, 4), boxuv(*au, 4, 12, 4, 0, 6))
        C(side + "_forearm", (ax, 14, -2), (4, 4, 4), boxuv(*au, 4, 12, 4, 6, 4))
        C(side + "_hand", (ax, 12, -2), (4, 2, 4), boxuv(*au, 4, 12, 4, 10, 2))
        su, sv = (40, 32) if sx < 0 else (48, 48)                                          # mangas y pantalon exteriores
        for bone, y, h, off in ((side + "_arm", 18, 6, 0), (side + "_forearm", 14, 4, 6), (side + "_hand", 12, 2, 10)):
            C(bone, (ax, y, -2), (4, h, 4), boxuv(su, sv, 4, 12, 4, off, h), .25)
        lx = -4 if sx < 0 else 0
        B(side + "_leg", "hips", (2 * sx, 12, 0)); B(side + "_shin", side + "_leg", (2 * sx, 6, 0))
        ou, ov = (0, 32) if sx < 0 else (0, 48)
        C(side + "_leg", (lx, 6, -2), (4, 6, 4), boxuv(ou, ov, 4, 12, 4, 0, 6), .25); C(side + "_shin", (lx, 0, -2), (4, 6, 4), boxuv(ou, ov, 4, 12, 4, 6, 6), .25)
        C(side + "_leg", (lx, 6, -2), (4, 6, 4), boxuv(*lu, 4, 12, 4, 0, 6)); C(side + "_shin", (lx, 0, -2), (4, 6, 4), boxuv(*lu, 4, 12, 4, 6, 6))
    return m

# ---------------------------------------------------------------- cabeza de la forma aracnida (segun la referencia: cuencas vacias y grito)
CARA, SOMBRA_C, ENCIA, FAUCE, DIENTE = (176, 184, 150), (132, 140, 114), (196, 92, 100), (68, 12, 22), (232, 228, 204)
VERDE = ((46, 92, 70), (32, 68, 54), (62, 114, 86))

def mad_face(im):
    """Zona derecha del atlas: cara 40x40 (64,0), mandibula 32x16 (64,40), interior de la boca (64,56), pelo y boina (104,0..)."""
    d = ImageDraw.Draw(im)
    face = Image.new("RGBA", (40, 40)); f = ImageDraw.Draw(face); noise(f, (0, 0, 40, 40), CARA, 3)
    for x0, x1 in ((0, 4), (36, 40)): noise(f, (x0, 0, x1, 40), SOMBRA_C, 3)
    for cx in (11, 28):                                                      # cuencas negras con ojeras
        f.ellipse([cx - 7, 11, cx + 7, 25], fill=(94, 92, 80, 255)); f.ellipse([cx - 5, 13, cx + 5, 23], fill=(6, 3, 6, 255))
        f.arc([cx - 7, 16, cx + 7, 28], 20, 160, fill=(108, 112, 92, 255))
    f.line([19, 17, 18, 26], fill=SOMBRA_C + (255,)); f.line([17, 27, 18, 27], fill=(70, 66, 54, 255)); f.line([21, 27, 22, 27], fill=(70, 66, 54, 255))
    for a, b in (((6, 25), (4, 36)), ((33, 25), (35, 36))): f.line([a, b], fill=(104, 108, 88, 255))      # pomulos hundidos
    f.polygon([(12, 30), (27, 30), (33, 40), (6, 40)], fill=ENCIA + (255,)); f.polygon([(13, 34), (26, 34), (31, 40), (8, 40)], fill=FAUCE + (255,))
    for x, h in ((13, 3), (17, 4), (24, 3)): f.rectangle([x, 33, x + 2, 33 + h], fill=DIENTE + (255,))       # dientes sueltos, faltan algunos
    for pts in ([(0, 0), (40, 0), (40, 6), (36, 12), (33, 4), (28, 9), (26, 3), (21, 12), (19, 4), (14, 8), (12, 3), (6, 10), (3, 5), (0, 14)],):
        f.polygon(pts, fill=VERDE[1] + (255,))
    for a, b in (((3, 0), (1, 12)), ((11, 0), (7, 11)), ((18, 0), (21, 15)), ((27, 0), (28, 9)), ((35, 0), (35, 12))): f.line([a, b], fill=VERDE[2] + (255,))
    im.paste(face, (64, 0))
    jaw = Image.new("RGBA", (32, 16)); j = ImageDraw.Draw(jaw); noise(j, (0, 0, 32, 16), CARA, 3)
    j.polygon([(3, 0), (28, 0), (26, 9), (22, 12), (10, 12), (6, 9)], fill=ENCIA + (255,)); j.polygon([(5, 0), (26, 0), (23, 8), (20, 9), (12, 9), (8, 8)], fill=FAUCE + (255,))
    j.ellipse([9, 2, 22, 11], fill=(186, 70, 78, 255)); j.line([15, 3, 15, 8], fill=(136, 40, 52, 255))       # lengua
    for x, y, h in ((7, 6, 3), (11, 8, 3), (19, 8, 3), (23, 6, 2)): j.rectangle([x, y, x + 2, y + h], fill=DIENTE + (255,))
    jaw_l = jaw.load()
    for y in range(12, 16):
        for x in (0, 1, 2, 29, 30, 31): jaw_l[x, y] = SOMBRA_C + (255,)
    im.paste(jaw, (64, 40))
    noise(d, (64, 56, 96, 72), FAUCE, 3)
    for x in range(104, 120):
        noise(d, (x, 0, x + 1, 16), VERDE[(0, 1, 0, 2)[x % 4]], 3)
    noise(d, (104, 16, 120, 32), BOINA, 3); noise(d, (104, 32, 120, 40), RIBETE_BOINA, 3); noise(d, (104, 48, 120, 64), SOMBRA_C, 3)

def mad_head(m):
    B, C = m.bone, m.cube
    def solid(x, y, w=16, h=16): return {f: ([x, y], [w, h]) for f in FACES}
    def box(bone, origin, size, side, front=None):
        uv = solid(*side)
        if front: uv["north"] = front
        C(bone, origin, size, uv)
    piel, pelo = (104, 48), (104, 0)
    box("head", (-5, 35, -12), (10, 10, 8), piel, ([64, 0], [40, 40]))
    box("head", (-4, 31, -10.6), (8, 4, 6), (64, 56), ([64, 56], [32, 16]))                 # fondo de la boca: se ve al bajar la mandibula
    B("jaw", "head", (0, 35, -12)); box("jaw", (-4, 31, -12.1), (8, 4, 2), piel, ([64, 40], [32, 16]))
    # melena verde revuelta: coronilla, costados, nuca y mechones desparejos sobre la frente
    box("head", (-6, 43, -12.6), (12, 3, 10), pelo); box("head", (-5, 46, -11), (10, 1.5, 8), pelo); box("head", (-6.4, 41, -4.6), (12.8, 3, 3), pelo)
    for x, y0, h, z0, depth in ((-6.6, 36, 8, -10, 7), (5.4, 37, 7, -10, 7), (-6.2, 33, 6, -7, 4), (5.0, 34, 5, -7, 4), (-5, 34, 10, -4.6, 2), (-1, 32, 12, -4.4, 2), (3, 35, 9, -4.6, 2)):
        box("head", (x, y0, z0), (1.2, h, depth), pelo)
    for x, w, h in ((-6.4, 1.6, 6), (-4.6, 1, 2.5), (-3, 1.2, 1.6), (-1, .9, 2.4), (.2, 1.1, 4.4), (2.4, 1.4, 1.4), (4.2, 1, 2.6), (5.2, 1.4, 7)):
        box("head", (x, 44.6 - h, -12.9), (w, h, .6), pelo)
    box("head", (-4.4, 47.4, -10.4), (8.8, .6, 7), (104, 32, 16, 8)); box("head", (-4, 48, -10), (8, 1.4, 6.4), (104, 16)); box("head", (-2.4, 49.4, -8.6), (4.8, .7, 3.6), (104, 16))

def spider():
    m = Model("petelgeuse_spider", 128, 112); B, C = m.bone, m.cube
    B("root", None, (0, 0, 0)); B("body", "root", (0, 20, 0)); B("abdomen", "body", (0, 20, 5)); B("chest", "body", (0, 24, -2)); B("head", "chest", (0, 34, -5))
    C("body", (-6, 15, -5), (12, 10, 12), mat("limb")); C("abdomen", (-9, 14, 6), (18, 14, 17), mat("limb")); C("abdomen", (-8, 27, 7), (16, 3, 13), mat("cloak"))
    C("chest", (-7, 23, -6), (14, 12, 9), boxuv(16, 64, 8, 12, 4)); C("chest", (-9, 31, -6), (18, 5, 10), mat("cloak"))
    C("chest", (-5, 31, -8), (10, 6, 4), mat("collar")); C("chest", (-7, 34, -4), (14, 4, 7), mat("collar"))
    for i, x in enumerate((-9, -5, -1, 3, 7)): C("chest", (x, 17 + (i % 2) * 3, -6.5), (2.5, 7, 1), mat("cloak"))
    for i, x in enumerate((-8, -3, 2, 6)): C("chest", (x, 16 + (i % 2) * 4, 2.5), (3, 9, 1), mat("cloak"))
    mad_head(m)
    # Las extremidades SON las Manos Invisibles: brazo cuadrado por tramos con borde violeta y una mano apoyada en el extremo
    def limb(b, x, y0, y1, z, t):      # tramo vertical
        n = max(1, round((y1 - y0) / 8)); ln = (y1 - y0) / n
        for i in range(n):
            m.cube(b, (x - t / 2, y0 + i * ln, z - t / 2), (t, ln, t), mat("halt" if i % 2 else "hdark"), 0, .5, (False, False), mat("hedge"))
    def bar(b, x0, x1, z, t):          # tramo horizontal
        n = max(1, round(abs(x1 - x0) / 8)); ln = (x1 - x0) / n
        for i in range(n):
            m.cube(b, (min(x0 + i * ln, x0 + (i + 1) * ln), 20 - t / 2, z - t / 2), (abs(ln), t, t), mat("halt" if i % 2 else "hdark"), 0, .5, (False, False), mat("hedge"))
    for n, sx, z, yaw in LEG_DEF:
        hip = (6 * sx, 20, z); knee = (hip[0] + 24 * sx, 20, z); foot = (knee[0] + 35 * sx, 20, z)
        B(n, "body", hip, (0, -42 * yaw, 0)); B(n + "_up", n, hip, (0, 0, -52 * sx)); B(n + "_low", n + "_up", knee, (0, 0, 134 * sx)); B(n + "_tip", n + "_low", foot, (0, 0, -82 * sx))
        bar(n + "_up", hip[0], knee[0], z, 4.6); bar(n + "_low", knee[0], foot[0], z, 4.0)
        graft(m, n, n + "_tip", foot, "flat", sx)        # -82 = contrarresta las articulaciones: la palma queda plana en el suelo
    for side, sx in (("right", -1), ("left", 1)):     # brazos delanteros: la misma mano, colgando
        sh = (8 * sx, 29, -4); el = (8 * sx, 17, -4); wr = (8 * sx, 5, -4)
        B(side + "_arm", "chest", sh, (-20, 0, -28 * sx)); B(side + "_forearm", side + "_arm", el, (-55, 0, 20 * sx)); B(side + "_hand", side + "_forearm", wr, (40, 0, 0))
        limb(side + "_arm", sh[0], 17, 29, -4, 3.8); limb(side + "_forearm", sh[0], 5, 17, -4, 3.4)
        graft(m, side, side + "_hand", wr, "hang", sx)
    return m

LEG_DEF = (("leg_fr", -1, -4, 1), ("leg_fl", 1, -4, -1), ("leg_mr", -1, 1, 0), ("leg_ml", 1, 1, 0), ("leg_br", -1, 6, -1), ("leg_bl", 1, 6, 1))
GRAFT_K = 1.15

def graft(m, prefix, parent, at, mode, sx):
    """Copia palma, dedos y pulgar de hand() sobre un hueso de la arana. flat = apoyada con los dedos hacia fuera; hang = colgando."""
    src = hand()
    if (mode == "flat") == (sx > 0): src = mirror(src, {})[0]     # pulgares hacia delante
    def point(p):
        x, y, z = (p[0]) * GRAFT_K, (p[1] - 8) * GRAFT_K, (p[2] - 3) * GRAFT_K   # relativo a la muneca
        v = (-z * sx, y, x * sx) if mode == "flat" else (x, z, y)
        return tuple(at[i] + v[i] for i in range(3))
    names = {}
    for b in src.bones:
        if not (b["name"] == "palm" or b["name"].startswith(("finger", "thumb"))): continue
        name = names[b["name"]] = f"{prefix}_{b['name']}"
        rot = b["rot"]
        if rot and mode == "hang": rot = [0, 0, rot[1]]
        m.bone(name, names.get(b["parent"], parent), point(b["pivot"]), rot)
        for c in b["cubes"]:
            (x, y, z), (w, h, d) = c["origin"], c["size"]
            p0, p1 = point((x, y, z)), point((x + w, y + h, z + d))
            o = [min(p0[i], p1[i]) for i in range(3)]; sz = [abs(p1[i] - p0[i]) for i in range(3)]
            crease = c["uv"]["north"][0][0] == HMAT["crease"]
            m.cube(name, o, sz, mat("halt" if crease else "hdark"), 0, .55 if c["hull"] else 0, (True, True), mat("hedge"))

def curl_grafted(anims):
    """Los dedos de las extremidades se abren y agarran siguiendo la marcha."""
    def add(n, bone, ks):
        anims[n][2][bone] = R(*ks)
    for n, (L, loop, bones) in list(anims.items()):
        walking = n in ("walk", "charge", "climb")
        for k, (leg, sx, _, _) in enumerate(LEG_DEF):
            sgn = sx
            for i in range(1, 5):
                for j in (1, 2, 3):
                    if walking:
                        ph = (0 if leg in TRIPOD else math.pi) + math.pi / 2 + j * .3
                        ks = [(t, (0, 0, sgn * max(0, v[0]) + sgn * 6)) for t, v in wave(L, (26, 0, 0), ph, 12)]
                    elif n in ("idle", "net", "command"):
                        ks = [(t, (0, 0, sgn * v[0])) for t, v in wave(L, (7, 0, 0), k + i * .9 + j * .4, 12, (8, 0, 0))]
                    elif n == "reveal": ks = [(0, (0, 0, 70 * sgn)), (1.4, (0, 0, 70 * sgn)), (2.6, (0, 0, -20 * sgn)), (3.6, (0, 0, 40 * sgn)), (5, (0, 0, 8 * sgn))]
                    elif n == "leap": ks = [(0, (0, 0, 8 * sgn)), (.7, (0, 0, 55 * sgn)), (1.2, (0, 0, -16 * sgn)), (1.6, (0, 0, 8 * sgn))]
                    elif n == "down": ks = [(0, (0, 0, 8 * sgn)), (3, (0, 0, 30 * sgn))]
                    elif n in ("stab_r", "stab_l", "slam_front", "sweep_legs", "stomp", "combo"):
                        ks = [(0, (0, 0, 8 * sgn)), (L * .36, (0, 0, -24 * sgn)), (L * .55, (0, 0, 46 * sgn)), (L, (0, 0, 8 * sgn))]
                    elif n == "exposed": ks = [(0, (0, 0, -4 * sgn)), (.8, (0, 0, 14 * sgn)), (1.6, (0, 0, -4 * sgn))]
                    elif n == "ceiling": ks = [(0, (0, 0, 30 * sgn)), (1, (0, 0, 52 * sgn)), (2, (0, 0, 30 * sgn))]
                    elif n == "last_stand": ks = [(0, (0, 0, 14 * sgn)), (2.4, (0, 0, -30 * sgn)), (3.4, (0, 0, 70 * sgn)), (4.2, (0, 0, -10 * sgn)), (6, (0, 0, 34 * sgn))]
                    else: continue
                    add(n, f"{leg}_finger{i}_{j}", ks)
        for side in ("right", "left"):
            for i in range(1, 5):
                for j in (1, 2, 3):
                    ks = [(t, (-v[0], 0, 0)) for t, v in wave(L, (16, 0, 0), i * .9 + j * .5, 12, (16, 0, 0))]
                    if loop is True: add(n, f"{side}_finger{i}_{j}", ks)
    return anims

def scaled(m, anims, k):
    """Agranda un modelo entero (geometria y desplazamientos animados); las UV no cambian."""
    for b in m.bones:
        b["pivot"] = [v * k for v in b["pivot"]]
        for c in b["cubes"]:
            c["origin"] = [v * k for v in c["origin"]]; c["size"] = [v * k for v in c["size"]]; c["inflate"] *= k; c["hull"] *= k
    an = {n: (L, loop, {bn: {c: ([(t, tuple(x * k for x in v)) for t, v in ks] if c == "position" else ks) for c, ks in ch.items()} for bn, ch in bones.items()}) for n, (L, loop, bones) in anims.items()}
    return m, an

SPIDER_SCALE = 2
# Proporciones tomadas de la referencia (px de modelo): palma plana casi cuadrada, cuatro dedos rectos y parejos,
# pulgar corto y grueso a 45 grados, brazo cuadrado de grosor constante hecho de 8 tramos.
ARM_SEGMENTS, ARM_W, ARM_Z0, EDGE = 8, 3.2, 3.0, 0.45
FINGERS = ((-2.325, 4.7), (-0.775, 5.2), (0.775, 5.3), (2.325, 5.0))   # (centro X, largo): menique, anular, medio, indice
def hand():
    """Pulgar en +X. La mano del otro lado se obtiene con mirror()."""
    m = Model("invisible_hand", 64, 16); B = m.bone
    def C(bone, o, sz, mat_="dark", hull=EDGE, ends=(False, False)): m.cube(bone, o, sz, hmat(mat_), 0, hull, ends)
    B("root", None, (0, 8, 0)); B("aim", "root", (0, 8, 0)); B("roll", "aim", (0, 8, 0)); B("wrist", "roll", (0, 8, 3)); B("palm", "wrist", (0, 8, 3))
    C("palm", (-3, 7, -2.5), (6, 2, 5.5), ends=(False, True))
    C("palm", (-3.02, 6.97, -2.5), (6.04, 2.06, .4), "crease", 0)
    for i, (x, L) in enumerate(FINGERS):
        p, z, ln = "palm", -2.5, L / 3
        for j in range(3):
            n = f"finger{i+1}_{j+1}"; B(n, p, (x, 8, z)); C(n, (x - .675, 7.2, z - ln), (1.35, 1.6, ln), hull=.35, ends=(j == 2, False)); p = n; z -= ln
    B("thumb_1", "palm", (2.5, 8, 1.8), (0, -45, 0)); C("thumb_1", (1.6, 7.15, -.6), (1.8, 1.7, 2.4))
    B("thumb_2", "thumb_1", (2.5, 8, -.6)); C("thumb_2", (1.6, 7.15, -2.6), (1.8, 1.7, 2.0), ends=(True, False))
    # brazo: el renderer coloca cada tramo sobre un arco hasta la espalda de Petelgeuse
    for i in range(ARM_SEGMENTS):
        n = f"arm_{i+1}"; z = ARM_Z0 + i * 4; B(n, "aim", (0, 8, z))
        C(n, (-ARM_W / 2, 8 - ARM_W / 2, z), (ARM_W, ARM_W, 4.08), "alt" if i % 2 else "dark")
    return m

def mirror(m, anims):
    r = Model(m.name + "_izq", m.tw, m.th)
    for b in m.bones:
        rot = [b["rot"][0], -b["rot"][1], -b["rot"][2]] if b["rot"] else None
        r.bone(b["name"], b["parent"], (-b["pivot"][0], b["pivot"][1], b["pivot"][2]), rot)
        for c in b["cubes"]:
            (x, y, z), (w, h, d) = c["origin"], c["size"]
            r.cube(b["name"], (-(x + w), y, z), (w, h, d), c["uv"], c["inflate"], c["hull"], c["ends"])
    flip = {"rotation": (1, -1, -1), "position": (-1, 1, 1)}
    an = {n: (L, loop, {bn: {c: [(t, tuple(v[k] * flip[c][k] for k in range(3))) for t, v in ks] for c, ks in ch.items()} for bn, ch in bones.items()}) for n, (L, loop, bones) in anims.items()}
    return r, an

# ---------------------------------------------------------------- animaciones
# {nombre: (duracion, bucle, {hueso: {canal: [(t,(x,y,z))]}})}. Rotacion: brazo x<0 = hacia adelante; dedo x>0 = cerrar.
def R(*k): return {"rotation": list(k)}
def P(*k): return {"position": list(k)}
def RP(r, p): return {"rotation": r, "position": p}
def S(*k): return {"scale": list(k)}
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
    # --- momentos nuevos: mirada fija, agotamiento, posesion y suspension
    add("stare", 3.5, False, head=R((0, Z), (.25, (0, 0, 34)), (2.6, (0, 0, 36)), (2.75, (-18, 0, -30)), (3.5, Z)),
        torso=R((0, Z), (.25, (4, 0, -3)), (2.6, (4, 0, -3)), (3.5, Z)), right_arm=R((0, Z), (.4, (0, 0, 8)), (2.0, (0, 0, 8)), (2.6, (-92, -6, 0)), (3.5, Z)),
        right_brow=R((0, Z), (.3, (0, 0, 22)), (3.5, Z)), left_brow=R((0, Z), (.3, (0, 0, -22)), (3.5, Z)), mouth=S((0, (1, 1, 1)), (.25, (.7, .4, 1)), (2.6, (.7, .4, 1)), (2.75, (1.5, 2.6, 1)), (3.5, (1, 1, 1))))
    add("exposed", 1.6, True, hips=P(*wave(1.6, (0, .3, 0), 0, 8, (0, -6, 0))), right_leg=R((0, (-80, 8, 8)), (1.6, (-80, 8, 8))), right_shin=R((0, (85, 0, 0)), (1.6, (85, 0, 0))),
        left_leg=R((0, (5, 0, -8)), (1.6, (5, 0, -8))), left_shin=R((0, (85, 0, 0)), (1.6, (85, 0, 0))), torso=R(*wave(1.6, (7, 0, 0), 0, 8, (34, 0, 0))), head=R(*wave(1.6, (10, 4, 6), 1, 8, (18, 0, 0))),
        right_arm=R(*wave(1.6, (4, 0, 2), 0, 8, (-30, 0, 14))), left_arm=R(*wave(1.6, (4, 0, 2), 2, 8, (-30, 0, -14))), mouth=S(*[(t / 5, (1.1, 1.8 if t % 2 else 1, 1)) for t in range(9)]))
    add("float", 2.4, True, hips=P(*wave(2.4, (0, 1.6, 0), 0, 12)), torso=R(*wave(2.4, (5, 6, 4), 0, 12, (-16, 0, 0))), head=R(*wave(2.4, (8, 18, 22), 1, 12, (-30, 0, 0))),
        right_arm=R(*wave(2.4, (10, 0, 10), 0, 12, (-30, 0, 98))), left_arm=R(*wave(2.4, (10, 0, 10), 2, 12, (-30, 0, -98))), right_leg=R(*wave(2.4, (8, 0, 3), 1, 12, (14, 0, 8))),
        left_leg=R(*wave(2.4, (8, 0, 3), 3, 12, (-6, 0, -8))), right_shin=R(*wave(2.4, (8, 0, 0), 0, 12, (30, 0, 0))), mouth=S(*[(t * .3, (1.4, 2.6 if t % 2 else 1.8, 1)) for t in range(9)]))
    add("possession", 9, False,
        hips=RP([(0, Z), (2, (0, 14, 0)), (3, (0, -20, 0)), (4, Z), (9, Z)], [(0, Z), (1, (0, -2, 0)), (3, (0, 3, 0)), (8, (0, 3, 0)), (9, Z)]),
        torso=R((0, Z), (.8, (30, 0, 0)), (1.6, (28, 10, 16)), (2.2, (-30, -12, -14)), (2.8, (34, 16, 10)), (3.6, (-24, 0, 0)), (5, (-18, 8, 6)), (6.4, (-20, -8, -6)), (8, (-14, 0, 0)), (9, Z)),
        head=R((0, Z), (.8, (24, 0, 0)), (1.2, (20, 0, 50)), (1.3, (18, 0, -52)), (2.2, (-40, 30, 30)), (2.8, (30, -40, -40)), (3.6, (-42, 0, 0)), (4.6, (-20, 40, 34)), (4.7, (-20, -40, -34)), (6, (-44, 0, 20)), (8, (-20, 0, 0)), (9, Z)),
        right_arm=R((0, Z), (1.4, (-60, 0, -36)), (2.2, (20, 0, 96)), (2.8, (-130, -20, 0)), (3.6, (-30, 0, 100)), (6, (-60, 0, 120)), (8, (-30, 0, 98)), (9, Z)),
        left_arm=R((0, Z), (1.4, (-60, 0, 36)), (2.2, (-120, 0, -30)), (2.8, (30, 0, -96)), (3.6, (-30, 0, -100)), (6, (-60, 0, -120)), (8, (-30, 0, -98)), (9, Z)),
        right_forearm=R((0, Z), (1.4, (-120, 0, 0)), (3.6, (-10, 0, 0)), (9, Z)), left_forearm=R((0, Z), (1.4, (-120, 0, 0)), (3.6, (-10, 0, 0)), (9, Z)),
        mouth=S((0, (1, 1, 1)), (1.4, (.8, 2, 1)), (2.8, (1.5, 2.8, 1)), (3.6, (1.5, 2.8, 1)), (5, (1.2, 1.4, 1)), (6, (1.5, 2.8, 1)), (9, (1, 1, 1))))
    # --- gestos propios: morderse los dedos, quebrar el cuello, arquearse hacia atras
    add("bite_fingers", 2.4, False, torso=R((0, Z), (.4, (12, 0, 4)), (2, (12, 0, 4)), (2.4, Z)), head=R((0, Z), (.4, (16, 8, 14)), (.9, (20, -6, 18)), (1.4, (14, 10, 10)), (2, (18, 0, 16)), (2.4, Z)),
        right_arm=R((0, Z), (.4, (-68, 0, -26)), (2, (-68, 0, -26)), (2.4, Z)), right_forearm=R((0, Z), (.4, (-118, 0, 0)), *[(.5 + .2 * i, (-118 - 7 * (i % 2), 0, 0)) for i in range(8)], (2.4, Z)),
        left_arm=R((0, Z), (.5, (-20, 0, -22)), (2, (-24, 0, -26)), (2.4, Z)), left_forearm=R((0, Z), (.5, (-60, 0, 0)), (2, (-70, 0, 0)), (2.4, Z)))
    add("neck_tilt", 2.6, False, head=R((0, Z), (.18, (0, 8, 52)), (.9, (2, 10, 58)), (1, (4, -6, 78)), (2, (4, -6, 80)), (2.6, Z)),
        torso=R((0, Z), (1, (6, 0, -8)), (2, (6, 0, -8)), (2.6, Z)), right_arm=R((0, Z), (1, (8, 0, 14)), (2, (8, 0, 14)), (2.6, Z)), left_arm=R((0, Z), (1, (-6, 0, -18)), (2, (-6, 0, -18)), (2.6, Z)))
    add("contort", 1.8, False, hips=P((0, Z), (.3, (0, -1.6, 1)), (1.2, (0, -1.6, 1)), (1.8, Z)), torso=R((0, Z), (.3, (-38, 12, 8)), (.7, (-46, -8, -6)), (1.2, (-40, 6, 4)), (1.8, Z)),
        chest=R((0, Z), (.3, (-18, 0, 0)), (1.2, (-22, 0, 0)), (1.8, Z)), head=R((0, Z), (.3, (-36, 24, 30)), (.7, (-42, -20, -34)), (1.2, (-34, 14, 24)), (1.8, Z)),
        right_arm=R((0, Z), (.35, (-10, 0, 84)), (1.2, (-24, 0, 96)), (1.8, Z)), left_arm=R((0, Z), (.35, (-10, 0, -84)), (1.2, (-24, 0, -96)), (1.8, Z)))
    add("intro_short", 2, "hold", torso=R((0, (30, 0, 0)), (.6, (-10, 0, 0)), (1.2, (10, -12, 0)), (2, Z)), head=R((0, (30, 0, 0)), (.5, (0, 0, 46)), (1.1, (-26, 0, 0)), (2, Z)),
        right_arm=R((0, (-20, 0, 4)), (1.1, (-150, 0, 40)), (2, (0, 0, 4))), left_arm=R((0, (-20, 0, -4)), (1.1, (-150, 0, -40)), (2, (0, 0, -4))))
    first = {bn: {c: [ks[0], (1, ks[0][1])] for c, ks in ch.items()} for bn, ch in a["intro"][2].items()}
    a["intro_pose"] = (1, True, first)
    O = (1, 1, 1)
    def face(n, mouth=None, brow=None, eyes=None):
        L, loop, b = a[n]
        if mouth: b["mouth"] = S(*[(t, (min(w, 1.5), 1 + (h - 1) * .33 if h > 1 else h, 1)) for t, w, h in mouth])   # se abre hacia abajo sin tapar los ojos
        if brow:    # grados: + = ceno (enojo), - = cejas en alto (delirio)
            b["right_brow"] = R(*[(t, (0, 0, -v)) for t, v in brow]); b["left_brow"] = R(*[(t, (0, 0, v)) for t, v in brow])
        if eyes:
            b["right_pupil"] = P(*[(t, (x, y, 0)) for t, x, y in eyes]); b["left_pupil"] = P(*[(t, (x, y, 0)) for t, x, y in eyes])
    face("idle", mouth=[(0, 1, 1), (1.5, 1.15, 1.6), (3, 1, 1)], eyes=[(0, 0, 0), (1.2, .4, 0), (1.3, -.4, 0), (3, 0, 0)])
    face("talk", mouth=[(t / 5, 1 + .25 * (t % 3), (1, 3.2, 1.6, 4, 1.2)[t % 5]) for t in range(21)], brow=[(0, 0), (.6, -16), (2.4, 18), (4, 0)])
    face("laugh_mad", mouth=[(t / 5, 1.5, 6 if t % 2 else 3.5) for t in range(9)], brow=[(0, -22), (1.6, -22)], eyes=[(0, .5, .2), (.4, -.5, -.2), (.8, .5, -.2), (1.2, -.5, .2), (1.6, .5, .2)])
    face("laugh_soft", mouth=[(0, 1, 1), (.4, 1.5, 2.8), (1, 1.4, 1.6), (1.4, 1.5, 2.8), (2, 1, 1)], brow=[(0, 0), (.5, -12), (2, 0)])
    face("command", mouth=[(0, 1, 1), (.4, 1, 2), (.65, 1.6, 6), (1.2, 1, 1)], brow=[(0, 0), (.65, 24), (1.2, 0)])
    face("point", mouth=[(0, 1, 1), (.6, 1.3, 4), (1.4, 1, 1)], brow=[(0, 0), (.6, 22), (1.4, 0)])
    face("prepare", brow=[(0, 0), (.6, 26), (1, 26)], mouth=[(0, 1, 1), (1, 1.4, 1.8)])
    face("hurt", mouth=[(0, 1, 1), (.1, .8, 4.5), (.5, 1, 1)], brow=[(0, 0), (.1, -24), (.5, 0)])
    face("p2_idle", mouth=[(0, 1.2, 1.5), (.3, 1.6, 4), (.9, .8, 1), (1.4, 1.5, 3), (1.8, 1.2, 1.5)], brow=[(0, 20), (.9, -18), (1.8, 20)], eyes=[(0, 0, 0), (.3, .6, .2), (.95, -.6, -.2), (1.8, 0, 0)])
    face("p3_idle", mouth=[(0, 1.4, 4), (.6, 1.7, 6), (1.3, .9, 2), (1.8, 1.6, 5), (2.4, 1.4, 4)], brow=[(0, -24), (1.2, 22), (2.4, -24)], eyes=[(0, .6, .3), (.56, -.6, -.3), (1.38, .5, -.4), (2.4, .6, .3)])
    face("madness_dance", mouth=[(0, 1, 1), (.5, 1.7, 6), (1.6, 1.3, 3), (2.5, 1.8, 6.5), (3, 1, 1)], brow=[(0, 0), (.5, -24), (3, 0)])
    face("intro", mouth=[(0, 1, .5), (3.6, 1, 1), (5.2, 1, 1), (6.2, 1.2, 2.5), (7, 1, 1), (8, 1.4, 4), (8.5, 1, 1.5), (9, 1.5, 5), (10, 1.8, 6.5), (11, 1, 1)],
         brow=[(0, 0), (3.6, -20), (6, 6), (8, -18), (10, -24), (11, 0)], eyes=[(0, 0, -.4), (2, 0, -.4), (2.1, .6, .2), (2.7, -.6, 0), (3.6, 0, 0), (11, 0, 0)])
    face("transform", mouth=[(0, 1, 1), (1.6, .8, 3), (3.2, 1.7, 6), (4.8, 1.2, 4), (6.5, 2, 7), (9, 1.6, 6)], brow=[(0, 0), (1.6, 24), (4, -24), (9, -24)], eyes=[(0, 0, 0), (2.4, .7, .3), (3.2, -.7, -.3), (4, .7, -.3), (6.5, 0, .4), (9, 0, .4)])
    face("rupture", mouth=[(0, 1, 1), (.2, 1.6, 6), (1.45, 1.8, 6.5), (2, 1, 1)], brow=[(0, 0), (.2, -24), (2, 0)])
    face("bite_fingers", mouth=[(0, 1, 1), *[(.4 + .2 * i, 1.2, 3.5 if i % 2 else 1) for i in range(9)], (2.4, 1, 1)], brow=[(0, 0), (.4, 18), (2, 18), (2.4, 0)], eyes=[(0, 0, 0), (.6, .6, .3), (1.2, -.6, .3), (2.4, 0, 0)])
    face("neck_tilt", mouth=[(0, 1, 1), (1, 1.5, 1), (2, 1.5, 3), (2.6, 1, 1)], brow=[(0, 0), (.2, -22), (2, -22), (2.6, 0)], eyes=[(0, 0, 0), (1, .6, 0), (2.6, 0, 0)])
    face("contort", mouth=[(0, 1, 1), (.3, 1.5, 6), (1.2, 1.4, 5), (1.8, 1, 1)], brow=[(0, 0), (.3, -24), (1.8, 0)])
    face("intro_short", mouth=[(0, 1, 1), (1.1, 1.5, 6), (2, 1, 1)], brow=[(0, 0), (1.1, -22), (2, 0)])
    a["down"] = (1, "hold", {"torso": R((0, Z), (1, (40, 0, 8))), "head": R((0, Z), (1, (34, 0, 16))), "mouth": S((0, (1, 1, 1)), (1, (.8, .5, 1))), "right_brow": R((0, Z), (1, (0, 0, 14))), "left_brow": R((0, Z), (1, (0, 0, -14))), "right_pupil": P((0, Z), (1, (0, -.4, 0))), "left_pupil": P((0, Z), (1, (0, -.4, 0)))})
    return a

LEGS = ("leg_fr", "leg_fl", "leg_br", "leg_bl", "leg_mr", "leg_ml")
TRIPOD = ("leg_fr", "leg_ml", "leg_br")
def spider_anims():
    a = {}
    def add(n, L, loop, b): a[n] = (L, loop, b)
    sx = dict(leg_fr=1, leg_fl=-1, leg_br=1, leg_bl=-1, leg_mr=1, leg_ml=-1)
    def legs(f): return {k: v for n in LEGS for k, v in f(n, sx[n]).items()}
    add("idle", 3, True, {"body": P(*wave(3, (0, 1.4, 0), 0, 12)), "abdomen": R(*wave(3, (4, 3, 0), 1, 12)), "head": R((0, Z), (.8, (6, 22, 30)), (.9, (-8, -20, -26)), (2, (0, -10, -12)), (3, Z)),
        "right_arm": R(*wave(3, (8, 0, 5), 0, 12)), "left_arm": R(*wave(3, (8, 0, 5), 2.5, 12)), **legs(lambda n, s: {n + "_up": R(*wave(3, (0, 0, 3 * s), LEGS.index(n), 12))})})
    def gait(n, L, sw, lift, lean):
        def f(nm, s):
            ph = 0 if nm in TRIPOD else math.pi
            return {nm: R(*wave(L, (0, sw * s, 0), ph, 12)), nm + "_up": R(*[(t, (0, 0, s * max(0, v[0]))) for t, v in wave(L, (lift, 0, 0), ph + math.pi / 2, 12)])}
        add(n, L, True, {"body": RP(wave(L, (3, 0, 4), 0, 12, (lean, 0, 0)), wave(L, (0, 1.5, 0), 0, 12)), "head": R(*wave(L, (8, 10, 14), 1, 12, (-lean, 0, 0))),
                         "right_arm": R(*wave(L, (30, 0, 0), 0, 12)), "left_arm": R(*wave(L, (30, 0, 0), math.pi, 12)), **legs(f)})
    gait("walk", 1, 22, 26, 4); gait("charge", .45, 32, 34, 16); gait("climb", .8, 24, 40, -70)
    add("reveal", 5, False, {"body": RP([(0, (38, 0, 0)), (1.4, (38, 0, 0)), (2.4, (-24, 0, 0)), (3.2, (-30, 0, 0)), (4.2, (8, 0, 0)), (5, Z)], [(0, (0, -15, 0)), (1.2, (0, -15, 0)), (2.4, (0, 8, 0)), (3.4, (0, 6, 0)), (4.2, (0, -3, 0)), (5, Z)]),
        "head": R((0, (60, 0, 0)), (1.6, (55, 0, 0)), (1.7, (20, 0, 60)), (2.4, (-30, 0, 0)), (2.8, (-34, 30, 40)), (3.2, (-34, -30, -40)), (3.6, (-30, 15, 20)), (5, Z)),
        "right_arm": R((0, (30, 0, -20)), (1.4, (30, 0, -20)), (2.4, (-120, 0, 60)), (3.4, (-130, 0, 70)), (4.2, (10, 0, 0)), (5, Z)), "left_arm": R((0, (30, 0, 20)), (1.4, (30, 0, 20)), (2.4, (-120, 0, -60)), (3.4, (-130, 0, -70)), (4.2, (10, 0, 0)), (5, Z)),
        **legs(lambda n, s: {n + "_up": R((0, (0, 0, -55 * s)), (.6 + (LEGS.index(n) % 3) * .25, (0, 0, -55 * s)), (1.3 + (LEGS.index(n) % 3) * .25, (0, 0, 22 * s)), (2.6, (0, 0, 8 * s)), (5, Z)),
                             n + "_low": R((0, (0, 0, 80 * s)), (.6 + (LEGS.index(n) % 3) * .25, (0, 0, 80 * s)), (1.6 + (LEGS.index(n) % 3) * .25, (0, 0, -16 * s)), (5, Z))})})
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
        "right_arm": R((0, Z), (2.4, (15, 0, 14)), (3, (15, 0, 14))), "left_arm": R((0, Z), (2.4, (15, 0, -14)), (3, (15, 0, -14))), **legs(lambda n, s: {n + "_up": R((0, Z), (2.2, (0, 0, 20 * s)), (3, (0, 0, 20 * s))), n + "_low": R((0, Z), (2.2, (0, 0, 14 * s)), (3, (0, 0, 14 * s))), n + "_tip": R((0, Z), (2.2, (0, 0, -34 * s)), (3, (0, 0, -34 * s)))})})
    def jaw(n, *k): a[n][2]["jaw"] = P(*[(t, (0, round(max(-3.2, -(h - 1) * .8), 2), 0)) for t, w, h in k])
    jaw("idle", (0, 1, .6), (.8, 1.1, 2.4), (.9, .9, .6), (2, 1.2, 2), (3, 1, .6))
    jaw("reveal", (0, 1, .4), (2.4, 1.4, 4.5), (3.4, 1.5, 5), (4.2, 1, 1.5), (5, 1, .6))
    jaw("leap", (0, 1, .6), (.7, 1.4, 4.5), (1.2, 1.2, 3), (1.6, 1, .6))
    jaw("charge_windup", (0, 1, .6), (.8, 1.3, 3.5), (1, 1.5, 4.5))
    jaw("net", (0, 1, .6), (.6, 1.3, 3), (1, 1.1, 1.5), (1.4, 1.4, 3.5), (2, 1, .6))
    jaw("hurt", (0, 1, .6), (.1, 1.2, 4), (.5, 1, .6))
    jaw("down", (0, 1, 2), (1, 1.3, 4), (3, 1, .5))
    a["command"] = a["net"]
    # --- golpes con las propias patas (manos). sx: signo de "levantar" de cada pata; impacto en el segundo indicado
    def up(n, *k): return {n + "_up": R(*[(t, (0, 0, v * sx[n])) for t, v in k])}
    def low(n, *k): return {n + "_low": R(*[(t, (0, 0, v * sx[n])) for t, v in k])}
    def rest(n, *k):    # (t, u, w): femur u, tibia w y la mano compensada para quedar plana en el suelo
        return {**up(n, *[(t, u) for t, u, w in k]), **low(n, *[(t, w) for t, u, w in k]), n + "_tip": R(*[(t, (0, 0, -(u + w) * sx[n])) for t, u, w in k])}
    def swing(n, *k): return {n: R(*[(t, (0, -v * sx[n], 0)) for t, v in k])}           # + = hacia delante
    def stab(n):        # impacto a 1.3 s
        return {**up(n, (0, 0), (.9, 62), (1.1, 66), (1.3, -12), (1.8, -12), (2.4, 0)), **low(n, (0, 0), (.9, -20), (1.1, -10), (1.3, 56), (1.8, 56), (2.4, 0)),
                **swing(n, (0, 0), (.9, 26), (1.3, 36), (1.8, 36), (2.4, 0)),
                "body": RP([(0, Z), (.9, (-14, 0, 0)), (1.3, (12, 0, 0)), (2.4, Z)], [(0, Z), (.9, (0, 3, 2)), (1.3, (0, -4, -4)), (2.4, Z)]),
                "head": R((0, Z), (.9, (-14, 0, 14)), (1.3, (16, 0, 0)), (2.4, Z))}
    add("stab_r", 2.4, False, stab("leg_fr")); add("stab_l", 2.4, False, stab("leg_fl"))
    def arms(*k): return {"right_arm": R(*[(t, (v, 0, w)) for t, v, w in k]), "left_arm": R(*[(t, (v, 0, -w)) for t, v, w in k])}
    add("slam_front", 2.6, False, {"body": RP([(0, Z), (1.1, (-36, 0, 0)), (1.5, (22, 0, 0)), (2.1, (22, 0, 0)), (2.6, Z)], [(0, Z), (1.1, (0, 7, 4)), (1.5, (0, -7, -5)), (2.6, Z)]),
        "head": R((0, Z), (1.1, (-20, 0, 0)), (1.5, (24, 0, 0)), (2.6, Z)), **arms((0, 0, 0), (1.1, -165, 30), (1.3, -170, 34), (1.5, -40, 8), (2.1, -40, 8), (2.6, 0, 0)),
        **up("leg_fr", (0, 0), (1.1, 58), (1.5, -18), (2.1, -18), (2.6, 0)), **up("leg_fl", (0, 0), (1.1, 58), (1.5, -18), (2.1, -18), (2.6, 0)),
        **low("leg_fr", (0, 0), (1.1, -26), (1.5, 46), (2.1, 46), (2.6, 0)), **low("leg_fl", (0, 0), (1.1, -26), (1.5, 46), (2.1, 46), (2.6, 0))})
    add("sweep_legs", 2.6, False, {"body": R((0, Z), (1.1, (-10, 42, 0)), (1.4, (4, -44, 0)), (2, (4, -40, 0)), (2.6, Z)), "head": R((0, Z), (1.1, (0, -30, 20)), (1.4, (0, 30, -20)), (2.6, Z)),
        **up("leg_fr", (0, 0), (1.1, 40), (1.4, 16), (2, 16), (2.6, 0)), **swing("leg_fr", (0, 0), (1.1, -34), (1.4, 52), (2, 48), (2.6, 0)),
        **up("leg_mr", (0, 0), (1.1, 26), (1.4, 8), (2.6, 0)), **swing("leg_mr", (0, 0), (1.1, -18), (1.4, 44), (2.6, 0)), **arms((0, 0, 0), (1.1, -90, 50), (1.4, -80, -6), (2.6, 0, 0))})
    stomp = {"body": RP([(0, Z), (1.2, (-44, 0, 0)), (1.5, (10, 0, 0)), (2.2, (8, 0, 0)), (2.8, Z)], [(0, Z), (1.2, (0, 12, 3)), (1.5, (0, -10, -2)), (2.2, (0, -8, 0)), (2.8, Z)]),
             "head": R((0, Z), (1.2, (-34, 0, 0)), (1.5, (30, 0, 0)), (2.8, Z)), **arms((0, 0, 0), (1.2, -150, 60), (1.5, -20, 20), (2.8, 0, 0))}
    for n in LEGS:
        v = 48 if n in ("leg_fr", "leg_fl") else 14
        stomp.update(up(n, (0, 0), (1.2, v), (1.5, -26), (2.2, -22), (2.8, 0))); stomp.update(low(n, (0, 0), (1.2, -16), (1.5, 30), (2.2, 26), (2.8, 0)))
    add("stomp", 2.8, False, stomp)
    combo = {"body": RP([(0, Z), (.9, (-12, 14, 0)), (1.2, (8, -10, 0)), (1.7, (-12, -14, 0)), (2.1, (8, 10, 0)), (2.9, (-38, 0, 0)), (3.3, (20, 0, 0)), (4, Z)], [(0, Z), (2.9, (0, 7, 3)), (3.3, (0, -7, -5)), (4, Z)]),
             "head": R((0, Z), (.9, (0, -20, 30)), (1.7, (0, 20, -30)), (2.9, (-24, 0, 0)), (3.3, (22, 0, 0)), (4, Z)), **arms((0, 0, 0), (2.1, 0, 0), (2.9, -165, 30), (3.3, -40, 8), (4, 0, 0)),
             **up("leg_fr", (0, 0), (.9, 60), (1.2, -12), (1.8, -8), (2.4, 0), (4, 0)), **low("leg_fr", (0, 0), (.9, -16), (1.2, 54), (2.4, 0), (4, 0)),
             **up("leg_fl", (0, 0), (1, 0), (1.7, 60), (2.1, -12), (2.6, -8), (3, 0), (4, 0)), **low("leg_fl", (0, 0), (1, 0), (1.7, -16), (2.1, 54), (3, 0), (4, 0))}
    add("combo", 4, False, combo)
    splay = {}
    for n in LEGS:
        i = LEGS.index(n)
        splay.update(rest(n, (0, 20, 15), (.8, 21 + (i % 2), 13), (1.6, 20, 15)))
    add("exposed", 1.6, True, {"body": RP(wave(1.6, (4, 0, 3), 0, 8, (10, 0, 4)), wave(1.6, (0, .7, 0), 0, 8, (0, -13, 0))), "head": R(*wave(1.6, (8, 8, 10), 1, 8, (30, 0, 8))),
        **arms((0, 20, 26), (.8, 26, 30), (1.6, 20, 26)), **splay})
    hang = {}
    for n in LEGS: hang.update(up(n, *[(t, v[0]) for t, v in wave(2, (8, 0, 0), LEGS.index(n) * 1.1, 8, (16, 0, 0))])); hang.update(low(n, (0, -14), (2, -14)))
    add("ceiling", 2, True, {"root": RP([(0, (0, 0, 180)), (2, (0, 0, 180))], [(0, (0, 40, 0)), (2, (0, 40, 0))]), "head": R(*wave(2, (6, 20, 0), 0, 8, (0, 0, 176))),
        **arms(*[(t, v[0], 20) for t, v in wave(2, (30, 0, 0), 0, 8, (-40, 0, 0))]), **hang})
    add("wall", 2, True, {"root": RP([(0, (-90, 0, 0)), (2, (-90, 0, 0))], [(0, (0, 26, 0)), (2, (0, 26, 0))]), "head": R(*wave(2, (8, 24, 14), 0, 8, (78, 0, 0))),
        **arms(*[(t, v[0], 34) for t, v in wave(2, (22, 0, 0), 0, 8, (-70, 0, 0))]), **hang})
    last = {"body": RP([(0, (10, 0, 4)), (1, (10, 0, 4)), (2.2, (-30, 0, -6)), (2.8, (-34, 8, 6)), (3.4, (14, 0, 12)), (4, (-8, 0, -10)), (4.6, (20, 0, -8)), (6, (16, 0, -4))],
                       [(0, (0, -13, 0)), (1, (0, -13, 0)), (2.4, (0, 5, 0)), (3.4, (0, -6, 0)), (4, (0, -2, 0)), (4.6, (0, -12, 0)), (6, (0, -12, 0))]),
            "head": R((0, (30, 0, 8)), (1.2, (-10, 30, 30)), (2.4, (-44, -20, -30)), (3, (-40, 24, 30)), (3.6, (30, 0, 40)), (4.4, (-20, 0, 0)), (6, (44, 0, 12))),
            **arms((0, 20, 26), (1.2, -40, 10), (2.4, -150, 50), (3.2, -110, 70), (4, 10, 30), (6, 16, 14))}
    for n in LEGS:
        d = .25 * (LEGS.index(n) % 3)
        last.update(rest(n, (0, 20, 15), (1 + d, 20, 15), (2 + d, -4, -2), (3 + d, 2, -4), (3.5 + d, 24, 12), (6, 20, 14)))
    add("last_stand", 6, False, last)
    a["stare"] = a["charge_windup"]
    jaw("stab_r", (0, 1, .6), (.9, 1.3, 4), (1.3, 1.5, 5), (2.4, 1, .6)); jaw("stab_l", (0, 1, .6), (.9, 1.3, 4), (1.3, 1.5, 5), (2.4, 1, .6))
    jaw("slam_front", (0, 1, .6), (1.1, 1.5, 5), (2.6, 1, .6)); jaw("sweep_legs", (0, 1, .6), (1.4, 1.4, 4), (2.6, 1, .6))
    jaw("stomp", (0, 1, .6), (1.2, 1.5, 5), (1.5, 1.2, 1), (2.8, 1, .6)); jaw("combo", (0, 1, .6), (.9, 1.3, 3), (1.7, 1.3, 3), (2.9, 1.5, 5), (4, 1, .6))
    jaw("exposed", (0, 1, 2), (.8, 1.1, 3.4), (1.6, 1, 2)); jaw("ceiling", (0, 1.2, 2), (1, 1.4, 4), (2, 1.2, 2))
    jaw("wall", (0, 1.2, 2), (1, 1.4, 4), (2, 1.2, 2))
    jaw("last_stand", (0, 1, 2), (2.4, 1.5, 5), (3.6, 1.4, 4), (4.6, 1.2, 2), (6, 1, .5))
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
                out[f"finger{i}_{j}"] = R(*[(round(min(L, t + (d if 0 < t < L else 0)), 3), (v * (1, 1.1, .9)[j - 1], (i - 2.5) * spread * .6 if j == 1 else 0, 0)) for t, v in seq])
        out["thumb_1"] = R(*[(t, (v * .5, -v * .35, 0)) for t, v in seq]); out["thumb_2"] = R(*[(t, (v * .7, 0, 0)) for t, v in seq])
        return out
    def add(n, L, loop, fing, amp, ph=0, **b): a[n] = (L, loop, {**fing, **b})
    def idle(n, L, ph, base, amp):
        f = {nm: R(*wave(L, (amp, 0, 0), ph + int(nm[6]) * .8 + int(nm[8]) * .4, 8, (base, 0, 0))) for nm in fingers}
        f["thumb_1"] = R(*wave(L, (3, 4, 0), ph)); f["thumb_2"] = R(*wave(L, (5, 0, 0), ph + 1))
        add(n, L, True, f, 7, ph, palm=R(*wave(L, (3, 3, 4), ph)), root=P(*wave(L, (.6, 1.8, 0), ph)))
    idle("idle", 3.2, 0, 3, 4); idle("idle_alt", 2.3, 2.1, 10, 10); idle("orbit", 1.6, 1, 4, 6)
    add("appear", 1.2, False, curl(1.2, [(0, 85), (.5, 70), (.9, -18), (1.2, 12)], 5, .06), 30, 0, root=RP([(0, (0, 0, 140)), (1.2, Z)], [(0, (0, 0, 14)), (.8, (0, 0, -3)), (1.2, Z)]))
    add("approach", 1, True, curl(1, [(0, -6), (.5, 10), (1, -6)], 7), 16)
    add("retreat", .9, False, curl(.9, [(0, 0), (.3, 55), (.9, 20)]), 18, root=P((0, Z), (.35, (0, 3, 6)), (.9, Z)))
    add("grab", 1, False, curl(1, [(0, 10), (.3, -24), (.5, 72), (1, 70)], 8, .03), 8)
    add("hold", 1, True, curl(1, [(0, 70), (.5, 78), (1, 70)]), 5)
    add("release", .7, False, curl(.7, [(0, 70), (.25, -20), (.7, 12)], 9, .05), 10)
    f = curl(1.2, [(0, 10), (.35, 80), (1, 80), (1.2, 10)]);
    for j in (1, 2, 3): f[f"finger4_{j}"] = R((0, (10, 0, 0)), (.35, (-8, 0, 0)), (1, (-4, 0, 0)), (1.2, (10, 0, 0)))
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
        if b["cubes"]: j["cubes"] = [dict({"origin": [num(v) for v in c["origin"]], "size": [num(v) for v in c["size"]], "uv": {f: {"uv": u, "uv_size": s} for f, (u, s) in c["uv"].items()}}, **({"inflate": c["inflate"]} if c["inflate"] else {})) for k in b["cubes"] for c in expand(k)]
        bones.append(j)
    dump(f"{A}/geckolib/models/entity/{m.name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + m.name, "texture_width": m.tw, "texture_height": m.th, "visible_bounds_width": 24, "visible_bounds_height": 14, "visible_bounds_offset": [0, 2, 0]}, "bones": bones}]})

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
        for i, c in enumerate(e_ for k in b["cubes"] for e_ in expand(k)):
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
    h, sp, hd, ha = human(), spider(), hand(), hand_atlas()
    an = hand_anims(hd); hi, ani = mirror(hd, an)
    sp, spa = scaled(sp, curl_grafted(spider_anims()), SPIDER_SCALE)
    return [(h, human_anims(), s), (sp, spa, at), (hd, an, ha), (hi, ani, ha)]

if __name__ == "__main__":
    for m, an, tex in build():
        os.makedirs(f"{A}/textures/entity", exist_ok=True)
        if not m.name.endswith("_izq"): tex.save(f"{A}/textures/entity/{m.name}.png")
        if m.name == "petelgeuse": skin(2).save(f"{A}/textures/entity/petelgeuse_p2.png")
        write_geo(m); write_anims(m, an); write_bb(m, an, tex); print(m.name, len(m.bones), "huesos,", len(an), "animaciones")
