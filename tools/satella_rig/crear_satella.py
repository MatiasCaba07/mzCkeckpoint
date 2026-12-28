#!/usr/bin/env python3
"""Satella RIG (voxel, dibujada): modelo de CUBOS para Blockbench. La GEOMETRIA se mide de la silueta de tools/satella_referencia_2.png (limites de cada pieza),
pero la TEXTURA se DIBUJA aqui por codigo, pieza por pieza (cara, ojo, flequillo, encaje, malla, gema, mechones, pliegues, forro de la capa...), con una paleta
tomada de la imagen: NO se copian ni se pegan pixeles de la imagen. Espalda y costados estan disenados por mi (la imagen solo muestra el frente).
Salida: Satella_voxel.bbmodel + Satella_voxel_textura.png (+ /tmp/voxel_prev.json para la vista previa)."""
import numpy as np, json, uuid, base64, io, sys
from PIL import Image
import scipy.ndimage as nd

IM = Image.open("tools/satella_referencia_2.png").convert("RGB"); A = np.asarray(IM).astype(float)
bg = np.array([A[5, 5], A[5, 858], A[1140, 5], A[1140, 858]]).mean(0)
mask = np.abs(A - bg).max(-1) > 40
mask = nd.binary_closing(mask, iterations=3); lab, n = nd.label(mask); sizes = nd.sum(mask, lab, range(1, n + 1)); mask = lab == (1 + int(np.argmax(sizes)))
mask = nd.binary_fill_holes(mask)
ys = np.where(mask.any(1))[0]; TOP, BOT = int(ys.min()), int(ys.max())
UPX = (BOT - TOP) / 42.0              # 42 unidades (1/16 de bloque) de alto = 2,6 bloques; proporciones tal cual la imagen
CX = 431.0; K = 8                     # K texels por unidad
TEXPX = UPX / K
def ext(y0, y1):
    rows = mask[int(y0):int(y1)]; L = [np.where(r)[0].min() for r in rows if r.any()]; R = [np.where(r)[0].max() for r in rows if r.any()]
    return float(np.median(L)), float(np.median(R))
def ux(px): return -(px - CX) / UPX            # +x = izquierda de la imagen (Blockbench mirando al norte)
def uy(py): return (BOT - py) / UPX
LAV_MASK = None
EDT = nd.distance_transform_edt(mask)

# ======================= GEOMETRIA Y RIG =======================
# Lado del personaje: "der" = DERECHA DEL PERSONAJE = IZQUIERDA de la imagen (+x en Blockbench); "izq" = izquierda del personaje = derecha de la imagen.
bones = {}; boxes = []
def bone(name, parent, px, py, z=0.0): bones[name] = dict(parent=parent, piv=(px, py, z))
def add(name, b, px, z, inner=None, role=None): boxes.append(dict(name=name, bone=b, px=px, z=z, inner=inner, role=role or name))
MX = lambda x0, x1: (862 - x1, 862 - x0)             # espejo respecto al eje de la imagen
SIDES = (("der", lambda a, b: (a, b)), ("izq", MX))
bone("raiz", None, 431, 1095, 0); bone("cadera", "raiz", 431, 612, 0); bone("torso", "cadera", 431, 612, 0)
bone("cuello", "torso", 431, 350, 0); bone("cabeza", "cuello", 431, 345, 0); bone("capucha", "cabeza", 431, 345, 0)
bone("capa", "torso", 431, 385, 1.0); bone("capa_inferior", "capa", 431, 700, 3.5); bone("falda", "cadera", 431, 612, 0)
HX0, HX1, HY0 = 332, 512, 170
# --- cabeza y cuello
add("cuello", "cuello", (400, 462, 338, 352), (-1.9, 1.9), role="cuello")
add("cabeza", "cabeza", (HX0, HX1, HY0, 345), (-3.6, 3.6))
# --- capucha 3D (techo en picos, paredes con forro violeta hacia la cara, pared trasera)
def hood_back(y): return 4.2 + 2.4 * min(1.0, (y - TOP) / 140.0)
y = TOP
while y < HY0:
    y1 = min(HY0, y + 25); l, r = ext(y, y1); add(f"capucha_techo_{int(y)}", "capucha", (l, r + 1, y, y1), (-4.4, hood_back(y1))); y = y1
y = HY0
while y < 350:
    y1 = min(350, y + 30); l, r = ext(y, y1); zb = hood_back(y1)
    add(f"capucha_der_{int(y)}", "capucha", (l, HX0, y, y1), (-4.4, zb), inner="west"); add(f"capucha_izq_{int(y)}", "capucha", (HX1, r + 1, y, y1), (-4.4, zb), inner="east")
    add(f"capucha_trasera_{int(y)}", "capucha", (HX0, HX1, y, y1), (3.6, zb)); y = y1
# --- capelo y torso
l, r = ext(350, 385); add("capelo", "torso", (l, r + 1, 350, 385), (-3.4, 3.4))
add("torso", "torso", (308, 556, 345, 612), (-2.4, 2.4))
# --- brazos: brazo, antebrazo, mano; hombreras escalonadas cuelgan del brazo
for sd, m in SIDES:
    x0, x1 = m(218, 308); cx = (x0 + x1) / 2
    bone(f"brazo_{sd}", "torso", cx, 395, 0); bone(f"antebrazo_{sd}", f"brazo_{sd}", cx, 520, 0); bone(f"mano_{sd}", f"antebrazo_{sd}", cx, 690, 0)
    add(f"brazo_{sd}", f"brazo_{sd}", (x0, x1, 385, 520), (-2.2, 2.2), role="brazo"); add(f"antebrazo_{sd}", f"antebrazo_{sd}", (x0, x1, 520, 690), (-2.2, 2.2), role="brazo")
    add(f"mano_{sd}", f"mano_{sd}", (x0, x1, 690, 712), (-2.2, 2.2), role="brazo")
    for yy in range(385, 457, 11):
        xb = 302 - (yy - 397) / 0.72 if yy >= 397 else 302; xb = max(222.0, min(306.0, 11 * round(xb / 11.0)))
        a, b2 = MX(ext(385, 392)[0] + 4, xb + 6) if sd == "izq" else (ext(385, 392)[0] + 4, xb + 6)
        add(f"hombrera_{sd}_{yy}", f"brazo_{sd}", (a, b2, yy, yy + 11), (-2.9, 2.9), role="hombrera")
# --- capa: panel trasero (2 tramos) + alas que se abren hacia adelante
for sd in ("der", "izq"): bone(f"ala_{sd}", "capa", 216 if sd == "der" else 646, 390, 0.9)
y = 385
while y < 1012:
    y1 = min(1012, y + 40); l, r = ext(y, y1); zbk = 2.7 + 3.4 * (y1 - 385) / 630.0
    add(f"capa_espalda_{int(y)}", "capa" if y < 700 else "capa_inferior", (l, r + 1, y, y1), (zbk + 0.1, zbk + 1.5), role="capa_espalda")
    for sd in ("der", "izq"):
        inner_edge = (216 if y < 705 else 292) if sd == "der" else (648 if y < 705 else 570)
        span = (inner_edge - l) if sd == "der" else (r - inner_edge)
        if span > 6:
            n = max(1, int(span // 24))
            for k in range(n):
                if sd == "der": xa = inner_edge - (k + 1) * span / n; xb2 = inner_edge - k * span / n; dpx = inner_edge - (xa + xb2) / 2
                else: xa = inner_edge + k * span / n; xb2 = inner_edge + (k + 1) * span / n; dpx = (xa + xb2) / 2 - inner_edge
                zc = 0.9 - dpx / UPX * 0.42; add(f"capa_ala_{sd}_{int(y)}_{k}", f"ala_{sd}", (xa, xb2, y, y1), (zc - 0.5, zc + 0.5), role="capa_ala")
    y = y1
# --- vestido (falda con volado en 3 escalones)
DRESS = [(612, 705, 318, 546), (705, 800, 305, 560), (800, 900, 295, 568), (900, 945, 285, 578), (945, 970, 262, 600), (970, 990, 246, 616), (990, 1012, 232, 632)]
for (ya, yb, dl, dr) in DRESS:
    z = 2.4 + 1.5 * (ya - 612) / 400.0 + (0.5 if ya >= 945 else 0) + (0.5 if ya >= 970 else 0)
    add(f"vestido_{ya}", "falda", (dl, dr, ya, yb), (-z, z), role="vestido")
# --- piernas y botas
for sd, cxl in (("der", 357), ("izq", 500)):
    bone(f"pierna_{sd}", "cadera", cxl, 640, 0); bone(f"pie_{sd}", f"pierna_{sd}", cxl, 1012, 0)
    add(f"pierna_{sd}", f"pierna_{sd}", (cxl - 49, cxl + 49, 640, 1012), (-2.0, 2.0), role="pierna")
    x0, x1 = (298, 416) if sd == "der" else (445, 556)
    add(f"bota_{sd}", f"pie_{sd}", (x0, x1, 1012, BOT + 1), (-2.8, 2.4), role="bota")
# --- mechones de cabello: columnas de cubos que se afinan hacia la punta; cada mechon es un hueso (cadena) para animar el balanceo
STR = [("1", "cabeza", (315, 327, 250, 500), (-4.9, -4.3)), ("2", "cabeza", (327, 339, 255, 525), (-4.9, -4.3)), ("3", "cabeza", (339, 349, 262, 470), (-4.9, -4.3)),
       ("4", "2", (306, 320, 530, 715), (-3.7, -3.1)), ("5", "4", (232, 247, 705, 790), (-3.7, -3.1)), ("6", "4", (250, 262, 715, 812), (-3.7, -3.1)), ("7", "4", (268, 288, 755, 800), (-3.7, -3.1))]
for sd, m in SIDES:
    for nm, par, (x0, x1, y0, y1), z in STR:
        a, b2 = m(x0, x1); xc = (a + b2) / 2; bn_ = f"mechon_{nm}_{sd}"
        bone(bn_, "cabeza" if par == "cabeza" else f"mechon_{par}_{sd}", xc, y0, z[0])
        n = max(1, round((y1 - y0) / 34))
        for i in range(n):
            ya, yb = y0 + i * (y1 - y0) / n, y0 + (i + 1) * (y1 - y0) / n; w = (b2 - a) * (1.0 - 0.25 * (i / n) ** 2) + (4 if nm in ('1', '2', '3') else 0); w = max(w, 9.0)
            add(f"{bn_}_{i}", bn_, (xc - w / 2, xc + w / 2, ya, yb), z, role="mechon")

# ======================= ARTE PROCEDURAL (coordenadas X,Y en el espacio de la imagen de referencia, medidas a mano) =======================
import math
def bn(X, Y, s=11.0, seed=0):
    h = (int(X // s) * 73856093) ^ (int(Y // s) * 19349663) ^ (seed * 83492791); h = (h ^ (h >> 13)) * 1274126177 & 0xFFFFFFFF; return (h & 0xFFFF) / 65535.0
C = lambda r, g, b: np.array([r, g, b], float)
BLACK, BLACK2, BLACK3 = C(37, 35, 43), C(30, 28, 36), C(50, 47, 58); SKIN, SKIN_S = C(238, 205, 178), C(220, 184, 158)
LAV, LAV_L, LAV_D = C(214, 206, 232), C(234, 230, 246), C(158, 148, 190); LACE, LACE_D = C(110, 100, 134), C(66, 58, 80)
MESH, MESH_D = C(86, 66, 68), C(100, 78, 76); PLEAT, HEM = C(68, 60, 82), C(96, 84, 118)
def blk(X, Y, base, amp=9, s=11.0, seed=0): return base + (bn(X, Y, s, seed) - .5) * amp * 2
def inpoly(x, y, poly):
    c = False; n = len(poly)
    for i in range(n):
        (x1, y1), (x2, y2) = poly[i], poly[(i + 1) % n]
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1: c = not c
    return c
def seg_dist(x, y, a, b):
    ax, ay = a; bx, by = b; dx, dy = bx - ax, by - ay; t = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy))); return math.hypot(x - ax - t * dx, y - ay - t * dy)

def bangs_edge(X):                                  # borde inferior del flequillo (medido): x -> y
    if X < 347: return 247
    if X < 395: return 219
    if X < 418: return 232 + (X - 395) * .6
    if X < 445: return 247
    if X < 472: return 261
    return 276
def art_head(X, Y):
    if Y < bangs_edge(X): return blk(X, Y, BLACK, 4, 22, 1)
    c = SKIN - (SKIN - SKIN_S) * max(0, 1 - (Y - bangs_edge(X)) / 26.0) * .8                      # sombra bajo el flequillo
    # ojo (izquierda de la imagen)
    if 347 <= X <= 400 and 219 <= Y <= 272:
        if Y < 232: return C(70, 36, 108)                                                          # pestañas
        if 358 <= X <= 388 and 232 <= Y <= 268:                                                    # iris
            t = (Y - 232) / 36.0
            col = C(96, 36, 150) * (1 - t) + C(176, 84, 238) * t
            if t > .75: col = C(206, 140, 250)
            if 367 <= X <= 375 and 237 <= Y <= 245: col = C(255, 244, 255)                         # brillo
            return col
        if (347 <= X < 358 or 388 < X <= 400) and 238 <= Y <= 262: return C(206, 206, 216)       # blanco del ojo
        if Y < 238: return C(60, 34, 92)
    if abs(X - 431) < 30 and True:                                                                 # sonrisa: arco suave
        t = (X - 403) / 57.0
        if 0 <= t <= 1 and abs(Y - (306 + 10 * math.sin(math.pi * t))) < 2.4: return C(176, 130, 120)
    return c
def hood_color(X, Y):
    c = blk(X, Y, BLACK, 4, 22, 2) * (0.93 + 0.07 * math.sin(X * .18))
    if 292 <= X <= 332 and 290 <= Y <= 350 or 545 <= X <= 580 and 300 <= Y <= 350: c = blk(X, Y, C(62, 22, 104), 14, 11, 4)   # forro violeta
    return c
def art_torso(X, Y):
    dx = X - 431
    base = blk(X, Y, BLACK2, 4, 11, 5)
    if Y < 346: return SKIN
    if abs(dx) > 50 and Y < 372 + (abs(dx) - 50) * 0.75: return blk(X, Y, BLACK, 4, 22, 10)       # capelo sobre los hombros
    if Y < 540 and abs(dx) <= 100: base = SKIN if Y < 452 else base
    # collar de encaje
    if 349 <= Y <= 372 and abs(dx) <= 74:
        lace = ((int(X // 5.5) + int(Y // 5.5)) % 2 == 0); edge = Y > 366 - 6 * abs(math.sin(dx / 11.0))
        if edge or Y < 362: return LACE_D if lace else BLACK2
    # tirantes en X hacia la gema
    for a, b in (((372, 372), (412, 396)), ((490, 372), (450, 396)), ((466, 402), (508, 432)), ((396, 402), (354, 432))):
        if seg_dist(X, Y, a, b) < 6.5: return BLACK2
    # gema
    gx, gy = 431, 396
    if abs(X - gx) / 19.0 + abs(Y - gy) / 26.0 <= 1.0:
        if abs(X - gx) < 3 and 380 <= Y <= 414: return C(210, 205, 220)
        if abs(X - gx) / 14.0 + abs(Y - gy) / 20.0 <= 1.0: return C(76, 70, 92) if X < gx else C(56, 50, 70)
        return BLACK2
    # malla en forma de abanico
    fan = [(358, 440), (400, 412), (431, 430), (462, 412), (504, 440), (507, 456), (470, 460), (431, 480), (392, 460), (356, 456)]
    if inpoly(X, Y, fan):
        if Y > 452 - 0 and abs((Y - 452) - 28 * (1 - abs(dx) / 78.0)) < 6.5 and (int(X // 5.5) + int(Y // 5.5)) % 2 == 0: return LACE       # borde de encaje festoneado
        fold = abs(math.sin((dx + 3 * math.sin(Y / 17.0)) / 11.0)) < .1
        return MESH_D if fold else MESH
    # borde de encaje bajo la malla
    if 452 <= Y <= 490 and abs(dx) <= 80 and abs((Y - 456) - 30 * (1 - abs(dx) / 84.0)) < 7.5:
        return LACE if (int(X // 5.5) + int(Y // 5.5)) % 2 == 0 else LACE_D
    if Y >= 452 and abs(dx) <= 86 and Y < 520: return blk(X, Y, BLACK2, 4, 11, 5)
    if Y >= 520: return blk(X, Y, BLACK2 * (0.85 if 520 <= Y <= 548 else 1.0), 4, 11, 6)
    return base
def art_arm(X, Y):
    Xm = X if X < 431 else 862 - X
    stair = 397 + (302 - Xm) * 0.72; stair = 11 * round(stair / 11.0)                                  # escalon del capelo sobre el hombro
    if Y < stair or Y < 392: return blk(X, Y, BLACK, 7, 11, 10)
    if Y < 455: return SKIN_S if (Y < stair + 14) else SKIN
    if 455 <= Y <= 490:                                                                              # brazalete de encaje
        return LACE_D * .8 if (int(Xm // 5.5) + int(Y // 5.5)) % 2 == 0 else BLACK2
    if Y < 506: return SKIN
    if 506 <= Y <= 528:                                                                              # tres festones
        arc = 12.0 * abs(math.sin((Xm - 220) / 29.0 * math.pi / 1.0)) ** .5
        return (LACE if (int(Xm // 5.5) + int(Y // 5.5)) % 2 == 0 else BLACK2) if (Y - 506) < 8 + 6 * (1 - abs(math.sin((Xm - 220) / 29.0 * math.pi))) else BLACK2
    if Y < 690:                                                                                      # manga negra con encaje inferior
        if 612 <= Y <= 650 and (abs(Xm - 237) < 3.5 or abs(Xm - 272) < 3.5): return LACE_D * 1.15
        if 650 <= Y <= 690:
            wave = 8 * abs(math.sin((Xm - 222) / 33.0 * math.pi)); d = Y - (655 + wave)
            if -6 <= d <= 8: return LACE if (int(Xm // 5.5) + int(Y // 5.5)) % 2 == 0 else LACE_D
        return blk(X, Y, BLACK2, 4, 11, 7)
    return SKIN if Y < 702 else SKIN_S
def art_dress(X, Y):
    dx = X - 431; c = blk(X, Y, BLACK2, 5, 11, 8)
    if Y < 705:                                                                                       # cintura: pliegues en V
        for s in (-1, 1):
            if seg_dist(X, Y, (431 + s * 70, 618), (431, 738)) < 3.2: return PLEAT * .8
        return c
    for k in (28, 72, 118, 164, 208):
        if abs(abs(dx) - k * (1 + (Y - 705) / 900.0)) < 3.4 and Y < 985: return PLEAT
    if 985 <= Y: return HEM if Y > 1003 else blk(X, Y, BLACK3, 5, 11, 9)
    if Y > 945 and (Y // 22) % 2 == 0: return c * 1.12
    return c
def art_capelo(X, Y): return blk(X, Y, BLACK, 4, 22, 10)
def art_cape(X, Y):
    if EDT[min(1151, max(0, int(Y))), min(863, max(0, int(X)))] < 20 and 450 < Y < 960: return blk(X, Y, BLACK, 4, 22, 15)      # borde exterior negro de las alas
    t = max(0.0, min(1.0, (Y - 700) / 330.0)) ** 1.3; base = BLACK * (1 - t) + C(42, 14, 74) * t
    return blk(X, Y, base, 4, 22, 11) * (0.93 + 0.07 * math.sin(X * .21))
def art_boot(X, Y):
    c = blk(X, Y, C(28, 26, 32), 4, 11, 12)
    if 1020 <= Y <= 1034 and (300 <= X <= 410 or 450 <= X <= 550): c = C(46, 44, 52)
    return c
def art_strand_old(X, Y):
    """alfa y color de los mechones lavanda: tres hebras por lado + hebras largas; forma por rectangulos con punta escalonada."""
    pieces = []
    for s in (0, 1):
        m = (lambda x0, x1: (x0, x1)) if s == 0 else (lambda x0, x1: (862 - x1, 862 - x0))
        for (x0, x1, y0, y1, tone) in ((315, 327, 250, 500, 0), (327, 339, 255, 525, 1), (339, 349, 262, 470, 2), (306, 320, 530, 715, 3), (232, 247, 705, 790, 1), (250, 262, 715, 812, 0), (268, 288, 755, 800, 2)):
            a, b = m(x0, x1); pieces.append((a, b, y0, y1, tone))
    for a, b, y0, y1, tone in pieces:
        w = b - a; tip = y1 - 14 * ((X - a) / w if w else 0)                                      # punta en diagonal
        if a <= X <= b and y0 <= Y <= tip:
            return (LAV_L, LAV, LAV_D, LAV_D * .9)[tone] * (0.94 + 0.06 * bn(X, Y, 7, 3)), True
    return None, False


def art_mechon(X, Y):
    s = int(X // 5.5) % 3; base = (LAV_L, LAV, LAV_D)[s] if bn(X, Y, 11, 21) > .35 else LAV
    return base * (0.93 + 0.07 * bn(X, Y, 5.5, 22))
def art_cuello(X, Y): return SKIN_S
def art_pierna(X, Y): return SKIN if Y > 990 else blk(X, Y, BLACK2, 3, 11, 30)

# ---- pintado de cada caja ----
ATL = 2048; atlas = np.zeros((ATL, ATL, 4), np.uint8)
def rolefn(b):
    r = b["role"]; n = b["name"]
    if r == "cabeza": return art_head
    if n.startswith("capucha"): return hood_color
    if r == "torso": return art_torso
    if r == "brazo": return art_arm
    if r == "vestido": return art_dress
    if r in ("capelo", "hombrera"): return art_capelo
    if r in ("capa_ala", "capa_espalda"): return art_cape
    if r == "bota": return art_boot
    if r == "mechon": return art_mechon
    if r == "cuello": return art_cuello
    if r == "pierna": return art_pierna
    return art_capelo
def back_color(b, X, Y):
    r = b["role"]
    if r == "brazo": return art_arm(X, Y)
    if r == "bota": return art_boot(X, Y)
    if r == "vestido" or r == "torso": return art_dress(X, Y) if Y > 612 else blk(X, Y, BLACK2, 4, 11, 5)
    if r in ("capa_ala", "capa_espalda", "capelo", "hombrera"): return blk(X, Y, BLACK, 4, 22, 13) * (0.90 + 0.10 * (int(X // 33) % 2))
    if r == "mechon": return art_mechon(X, Y) * 0.85
    if r in ("cuello", "pierna"): return rolefn(b)(X, Y)
    return blk(X, Y, BLACK, 4, 22, 14) * (0.93 + 0.07 * math.sin(X * .18))
def paint_face(b, face, w, h):
    x0, x1, y0, y1 = b["px"]; fn = rolefn(b); rgb = np.zeros((h, w, 3))
    for j in range(h):
        Y = y0 + (j + .5) / h * (y1 - y0)
        for i in range(w):
            if face == "north": X = x0 + (i + .5) / w * (x1 - x0); rgb[j, i] = fn(X, Y)
            else: X = x1 - (i + .5) / w * (x1 - x0); rgb[j, i] = back_color(b, X, Y)
    return rgb
def side_strip(b, h):
    x0, x1, y0, y1 = b["px"]; col = np.zeros((h, 3))
    for j in range(h):
        Y = y0 + (j + .5) / h * (y1 - y0); xs = np.linspace(x0, x1, 7)[1:-1]
        col[j] = np.mean([back_color(b, X, Y) for X in xs], 0) * 0.85
    return col
x = y = rowh = 0
def place(w, h):
    global x, y, rowh
    if x + w + 1 > ATL: x = 0; y += rowh + 1; rowh = 0
    pos = (x, y); x += w + 1; rowh = max(rowh, h); return pos
ATLY = 20
def blit(arr3, w, h):
    px_, py_ = place(w, h); py_ += ATLY
    atlas[py_:py_ + h, px_:px_ + w, :3] = np.clip(arr3, 0, 255).astype(np.uint8); atlas[py_:py_ + h, px_:px_ + w, 3] = 255; return (px_, py_, w, h)
for b in boxes:
    x0, x1, y0, y1 = b["px"]; z0, z1 = b["z"]
    w = max(1, round((x1 - x0) / TEXPX)); h = max(1, round((y1 - y0) / TEXPX)); d = max(1, round((z1 - z0) * K))
    b["uv_north"] = blit(paint_face(b, "north", w, h), w, h); b["uv_south"] = blit(paint_face(b, "south", w, h), w, h)
    strip = side_strip(b, h); b["uv_side"] = blit(np.repeat(strip[:, None, :], d, 1), d, h)
    if b["inner"]:
        t = np.linspace(0, 1, h)[:, None]; col = BLACK2 * (1 - t) + C(70, 26, 116) * t; b["uv_inner"] = blit(np.repeat(col[:, None, :], d, 1), d, h)
assert ATLY + y + rowh < ATL, ATLY + y + rowh
for k, b in enumerate(boxes):
    sx, sy = (k * 5) % ATL, (k * 5) // ATL * 5; atlas[sy:sy + 4, sx:sx + 4, :3] = BLACK2.astype(np.uint8); atlas[sy:sy + 4, sx:sx + 4, 3] = 255; b["sw"] = [sx + 1, sy + 1, sx + 3, sy + 3]
assert (len(boxes) * 5) // ATL * 5 + 4 <= ATLY

# ---- bbmodel con jerarquia de huesos ----
elements = []; el_by_bone = {}
for b in boxes:
    x0, x1, y0, y1 = b["px"]; z0, z1 = b["z"]; xa, xb = sorted((ux(x0), ux(x1))); ya, yb = uy(y1), uy(y0)
    un, vn, wn, hn = b["uv_north"]; us, vs, ws, hs = b["uv_south"]; u, v, dw, dh = b["uv_side"]; side = [u, v, u + dw, v + dh]
    fr = {"north": {"uv": [un, vn, un + wn, vn + hn], "texture": 0}, "south": {"uv": [us, vs, us + ws, vs + hs], "texture": 0},
          "east": {"uv": side, "texture": 0}, "west": {"uv": side, "texture": 0}, "up": {"uv": b["sw"], "texture": 0}, "down": {"uv": b["sw"], "texture": 0}}
    if b["inner"]: u, v, dw, dh = b["uv_inner"]; fr[b["inner"]] = {"uv": [u, v, u + dw, v + dh], "texture": 0}
    uid = str(uuid.uuid4()); el_by_bone.setdefault(b["bone"], []).append(uid)
    elements.append({"name": b["name"], "type": "cube", "uuid": uid, "box_uv": False, "rescale": False, "locked": False, "export": True, "color": 0,
                     "from": [round(xa, 3), round(ya, 3), round(z0, 3)], "to": [round(xb, 3), round(yb, 3), round(z1, 3)], "origin": [0, 0, 0], "rotation": [0, 0, 0], "faces": fr, "bone": b["bone"]})
def piv_u(p): return [round(ux(p[0]), 3), round(uy(p[1]), 3), round(p[2], 3)]
gid = {n: str(uuid.uuid4()) for n in bones}
def build(name):
    ch = [build(n) for n, bb in bones.items() if bb["parent"] == name] + el_by_bone.get(name, [])
    return {"name": name, "origin": piv_u(bones[name]["piv"]), "rotation": [0, 0, 0], "color": 0, "uuid": gid[name], "export": True, "isOpen": name in ("raiz", "cadera", "torso"), "locked": False, "visibility": True, "autouv": 0, "children": ch}
outliner = [build("raiz")]
for e in elements: e.pop("bone")
im = Image.fromarray(atlas, "RGBA"); buf = io.BytesIO(); im.save(buf, "PNG"); im.save("Satella.png")
out = {"meta": {"format_version": "4.10", "model_format": "free", "box_uv": False}, "name": "Satella", "model_identifier": "satella", "visible_box": [1, 1, 0], "variable_placeholders": "",
       "resolution": {"width": ATL, "height": ATL}, "elements": elements, "outliner": outliner,
       "textures": [{"path": "", "name": "Satella.png", "folder": "", "namespace": "", "id": "0", "width": ATL, "height": ATL, "uv_width": ATL, "uv_height": ATL, "particle": False, "render_mode": "default",
                     "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True, "saved": True,
                     "uuid": str(uuid.uuid4()), "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
json.dump(out, open("Satella.bbmodel", "w"))
prev = {"cubes": [], "bones": {n: {"parent": bb["parent"], "pivot": piv_u(bb["piv"])} for n, bb in bones.items()}, "tex": "Satella.png"}
for b, e in zip(boxes, elements): prev["cubes"].append({"name": e["name"], "bone": b["bone"], "from": e["from"], "to": e["to"], "faces": e["faces"]})
json.dump(prev, open("/tmp/rig_prev.json", "w"))
print(len(boxes), "cubos,", len(bones), "huesos")
