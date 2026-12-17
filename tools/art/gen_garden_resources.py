#!/usr/bin/env python3
"""Genera texturas, modelos, blockstates, items, lang y la dimension del Jardin de Echidna (Backup 14). Idempotente.
Uso: python3 tools/art/gen_garden_resources.py <raiz_del_proyecto>
Referencia: colina de cesped verde saturado, mesa y sillas de hierro blanco, hortensia lila, sombrilla de encaje lavanda.
"""
import sys, os, json, math
import numpy as np
from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
RES = os.path.join(ROOT, "src/main/resources")
TEX = os.path.join(RES, "assets/mzcheckpoint/textures/block")
N = 32
rng = np.random.default_rng(1411)


def save(name, arr):
    os.makedirs(TEX, exist_ok=True)
    Image.fromarray(arr.astype("uint8")).save(os.path.join(TEX, name + ".png"))


def pick(levels, pal):
    out = np.zeros((N, N, 3))
    for i, c in enumerate(pal):
        out[levels == i] = c
    return out


def streaks():
    r = rng.random((N, N))
    return (r + np.roll(r, 1, 0) + np.roll(r, -1, 0)) / 3.0


GRASS = [(66, 190, 28), (88, 212, 34), (118, 230, 46), (156, 242, 68)]


def grass_top():
    v = streaks()
    lv = np.digitize(v, [0.40, 0.52, 0.62])
    a = pick(lv, GRASS)
    tips = rng.random((N, N)) > 0.97
    a[tips] = (196, 252, 96)
    return a


def soil():
    lv = np.digitize(rng.random((N, N)), [0.35, 0.72])
    return pick(lv, [(122, 86, 52), (146, 106, 66), (170, 128, 82)])


def grass_side():
    a = soil()
    g = grass_top()
    for x in range(N):
        d = 5 + int(rng.random() * 3)
        a[:d, x] = g[:d, x]
    return a


def iron():
    a = np.zeros((N, N, 3))
    a[:] = (236, 242, 248)
    sh = rng.random((N, N)) > 0.8
    a[sh] = (200, 218, 232)
    a[0, :] = a[-1, :] = a[:, 0] = a[:, -1] = (176, 198, 218)
    return a


def lace():
    a = np.zeros((N, N, 4))
    for y in range(N):
        for x in range(N):
            d = ((x % 16) - 8) ** 2 + ((y % 16) - 8) ** 2
            c = None
            if 9 <= d <= 20: c = (250, 246, 255)
            if d <= 2: c = (172, 150, 216)
            if (x + y) % 16 in (0, 1) or (x - y) % 16 in (0, 1): c = (190, 170, 228)
            if y <= 1: c = (246, 242, 255)
            if y >= 29 or (y >= 27 and (x % 8) in (2, 3, 4, 5)): c = (176, 156, 220) if (x % 8) in (0, 7) else (248, 244, 255)
            if c: a[y, x] = (*c, 255)
    return a


def pot():
    lv = np.digitize(rng.random((N, N)), [0.5])
    a = pick(lv, [(186, 166, 214), (206, 190, 230)])
    a[12:15, :] = (252, 250, 255)
    return a


def hydrangea():
    pal = [(138, 110, 205), (112, 104, 214), (168, 128, 226), (96, 92, 196), (190, 150, 235)]
    a = pick(rng.integers(0, 5, (N, N)), pal)
    leaves = rng.random((N, N)) > 0.9
    a[leaves] = (78, 160, 70)
    return a


def cup():
    a = np.zeros((N, N, 3)); a[:] = (250, 250, 253)
    a[rng.random((N, N)) > 0.85] = (228, 228, 238)
    a[:3, :] = (214, 186, 110)
    return a


for name, arr in [("garden_grass", grass_top()), ("garden_grass_side", grass_side()), ("garden_soil", soil()), ("garden_iron", iron()),
                  ("garden_pot", pot()), ("garden_hydrangea", hydrangea()), ("garden_cup", cup())]:
    save(name, arr)
save("garden_lace", lace())

# ---- Rediseno del set (sombrilla, taza, sillas y mesa): texturas nuevas con generador propio, las demas no cambian.
rng2 = np.random.default_rng(2612)
SS = 12


def mask_from(draw_fn, w, h):
    """Dibuja formas en blanco sobre negro a SSx y devuelve la mascara binaria w x h."""
    im = Image.new("L", (w * SS, h * SS), 0)
    from PIL import ImageDraw
    d = ImageDraw.Draw(im)
    draw_fn(d, lambda v: v * SS)
    small = np.asarray(im.resize((w, h), Image.BOX)).astype(float) / 255.0
    return small > 0.45


def shade_mask(m, base, hi, lo, w, h):
    """Color con luz desde arriba-izquierda: borde claro arriba/izquierda y oscuro abajo/derecha."""
    out = np.zeros((h, w, 4))
    sh = np.zeros_like(m); sl = np.zeros_like(m)
    sh[1:, 1:] = m[1:, 1:] & ~m[:-1, :-1]
    sl[:-1, :-1] = m[:-1, :-1] & ~m[1:, 1:]
    for y in range(h):
        for x in range(w):
            if m[y, x]:
                c = hi if sh[y, x] else lo if sl[y, x] else base
                out[y, x] = (*c, 255)
    return out


IRON_BASE, IRON_HI, IRON_LO = (238, 243, 249), (255, 255, 255), (184, 200, 222)


def iron2():
    a = np.zeros((N, N, 3)); a[:] = IRON_BASE
    for x in range(N):
        t = (x % 16) / 15.0
        a[:, x] = np.array(IRON_BASE) * (1 - 0.0) + (np.array(IRON_HI) - np.array(IRON_BASE)) * max(0.0, 1 - t * 4) \
            - (np.array(IRON_BASE) - np.array(IRON_LO)) * max(0.0, (t - 0.55) / 0.45) * 0.9
    a[rng2.random((N, N)) > 0.93] -= 7
    a[0, :] = (255, 255, 255)
    return np.clip(a, 0, 255)


def filigree():
    """Respaldo de la silla: 20x16 px (10x8 px de modelo, a 2 px por px), pegado en (6,8) del atlas de 32x32."""
    W, H = 20, 16

    def f(d, S):
        lw = lambda v: max(1, int(S(v)))
        d.rectangle([0, 0, S(W), S(1.6)], fill=255)                       # travesano superior
        d.rectangle([0, S(H - 1.6), S(W), S(H)], fill=255)                # travesano inferior
        d.rectangle([S(9.2), 0, S(10.8), S(H)], fill=255)                 # varilla central
        for cx in (5.6, 14.4):                                            # dos volutas enfrentadas
            d.ellipse([S(cx - 3.3), S(8 - 3.3), S(cx + 3.3), S(8 + 3.3)], outline=255, width=lw(1.15))
            d.ellipse([S(cx - 1.3), S(8 - 1.3), S(cx + 1.3), S(8 + 1.3)], fill=255)
        d.polygon([(S(10), S(5.4)), (S(12.6), S(8)), (S(10), S(10.6)), (S(7.4), S(8))], outline=255, width=lw(1.0))   # rombo central
        for x0, x1 in ((9.4, 6.4), (10.6, 13.6)):                         # ramas que unen la varilla con las volutas
            d.line([(S(x0), S(3.2)), (S(x1), S(4.9))], fill=255, width=lw(1.0))
            d.line([(S(x0), S(12.8)), (S(x1), S(11.1))], fill=255, width=lw(1.0))
        for cx in (1.9, 18.1):                                            # remates de las esquinas
            d.ellipse([S(cx - 1.1), S(3.3), S(cx + 1.1), S(5.5)], fill=255)
            d.ellipse([S(cx - 1.1), S(10.5), S(cx + 1.1), S(12.7)], fill=255)
    m = shade_mask(mask_from(f, W, H), IRON_BASE, IRON_HI, IRON_LO, W, H)
    atlas = np.zeros((N, N, 4)); atlas[8:8 + H, 6:6 + W] = m
    return atlas


def tabletop():
    """Tapa de la mesa, mapeada por posicion: el centro del bloque es el centro de la textura."""
    a = np.zeros((N, N, 3))
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            r, ang = math.hypot(dx, dy), math.atan2(dy, dx)
            c = np.array(IRON_BASE)
            if 13.5 <= r <= 15.5: c = np.array(IRON_LO)                    # canto
            elif 12.0 <= r < 13.5: c = np.array(IRON_HI)
            elif 9.0 <= r < 10.0 or 5.0 <= r < 5.8: c = np.array(IRON_LO)   # anillos
            if 5.8 <= r < 9.0 and (int(round(ang / (math.pi / 6))) % 2 == 0) and abs(ang / (math.pi / 6) - round(ang / (math.pi / 6))) < 0.12:
                c = np.array((214, 224, 240))                              # rayos
            if r < 2.4: c = np.array((200, 186, 238))                       # botón central lila
            a[y, x] = c
    a[rng2.random((N, N)) > 0.95] -= 6
    return np.clip(a, 0, 255)


def porcelain():
    a = np.zeros((N, N, 3)); a[:] = (251, 251, 255)
    for x in range(N):
        t = (x % 16) / 15.0
        a[:, x] -= np.array((20, 18, 10)) * max(0.0, (t - 0.5) / 0.5)
    a[:3, :] = (214, 186, 110); a[3, :] = (238, 220, 160)                  # filete dorado del borde
    for x in range(3, N, 8):                                              # banda de florecitas lilas (cruz + centro dorado)
        for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)): a[14 + dy, x + dx] = (176, 152, 222)
        a[14, x] = (214, 186, 110)
        a[14, (x + 4) % N] = (150, 196, 140)                                  # hojita entre flores
    a[rng2.random((N, N)) > 0.94] -= 8
    return np.clip(a, 0, 255)


def gold():
    a = np.zeros((N, N, 3)); a[:] = (214, 184, 100)
    a[:, :6] = (240, 216, 140); a[:, 20:] = (170, 140, 70); a[:2, :] = (250, 232, 170)
    a[rng2.random((N, N)) > 0.9] -= 12
    return np.clip(a, 0, 255)


def tea():
    a = np.zeros((N, N, 3)); a[:] = (182, 108, 48)
    a[:12, :] = (200, 128, 62); a[:5, :8] = (238, 196, 140)
    a[rng2.random((N, N)) > 0.92] -= 10
    return np.clip(a, 0, 255)


def lace2():
    """Encaje lavanda sin costuras: rosetas con calados cada 16 px unidas por una malla en diagonal."""
    a = np.zeros((N, N, 4))
    TH, TH_HI, TH_LO = (178, 154, 224), (212, 196, 244), (140, 116, 196)
    m = np.zeros((N, N), bool)
    for y in range(N):
        for x in range(N):
            cx, cy = (x % 16) - 7.5, (y % 16) - 7.5
            r = math.hypot(cx, cy); ang = math.atan2(cy, cx)
            petal = 4.8 + 1.5 * math.cos(8 * ang)
            if abs(r - petal) < 0.8: m[y, x] = True                         # contorno de petalos
            if r < 1.7: m[y, x] = True                                     # corazon
            if abs(r - 2.9) < 0.5 and int(round(ang / (math.pi / 4))) % 2 == 0: m[y, x] = True
            if (x + y) % 16 in (0, 1) and r > 6.2 or (x - y) % 16 in (0, 1) and r > 6.2: m[y, x] = True   # malla
    sh = np.zeros_like(m); sl = np.zeros_like(m)
    sh[1:, 1:] = m[1:, 1:] & ~m[:-1, :-1]; sl[:-1, :-1] = m[:-1, :-1] & ~m[1:, 1:]
    for y in range(N):
        for x in range(N):
            if m[y, x]:
                a[y, x] = (*(TH_HI if sh[y, x] else TH_LO if sl[y, x] else TH), 255)
    return a


save("garden_iron", iron2()); save("garden_filigree", filigree()); save("garden_tabletop", tabletop()); save("garden_cup", porcelain())
save("garden_gold", gold()); save("garden_tea", tea()); save("garden_lace", lace2())


# ---------------------------------------------------------------- models
def box(f, t, key):
    return {"from": f, "to": t, "faces": {s: {"texture": "#" + key} for s in ("north", "south", "east", "west", "up", "down")}}


def write(path, obj):
    p = os.path.join(RES, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as fh:
        json.dump(obj, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def custom(name, textures, elements, particle):
    tx = dict(textures); tx["particle"] = tx[particle]
    write(f"assets/mzcheckpoint/models/block/{name}.json", {"textures": tx, "elements": elements})


I = "mzcheckpoint:block/garden_iron"
T = lambda n: "mzcheckpoint:block/" + n


def boxuv(f, t, key, uv=None, top=None):
    """Caja con UV opcional por cara; 'top' reemplaza la textura de la cara superior."""
    faces = {s_: {"texture": "#" + key} for s_ in ("north", "south", "east", "west", "up", "down")}
    if top: faces["up"] = {"texture": "#" + top}
    if uv:
        for s_ in ("north", "south"): faces[s_]["uv"] = uv
    return {"from": f, "to": t, "faces": faces}


# Mesa: tapa redonda con tapa decorada (UV por posicion), pie en fuste y base
custom("garden_table", {"i": I, "t": T("garden_tabletop")}, [
    box([4, 0, 4], [12, 1, 12], "i"), box([5, 1, 5], [11, 2, 11], "i"), box([7, 2, 7], [9, 11, 9], "i"), box([6, 6, 6], [10, 7, 10], "i"), box([5, 11, 5], [11, 13, 11], "i"),
    boxuv([1, 14, 3], [15, 16, 13], "i", top="t"), boxuv([3, 14, 1], [13, 16, 15], "i", top="t"), boxuv([2, 13, 2], [14, 14, 14], "i", top="t")], "i")
# Silla: patas con travesano, asiento con faldon, brazos y respaldo de filigrana (panel calado, requiere cutout)
FIL = [2, 4, 12, 12]
custom("garden_chair", {"i": I, "f": T("garden_filigree")}, [
    box([2, 0, 2], [3, 7, 3], "i"), box([13, 0, 2], [14, 7, 3], "i"), box([2, 0, 13], [3, 7, 14], "i"), box([13, 0, 13], [14, 7, 14], "i"),
    box([3, 3, 2], [13, 4, 3], "i"), box([3, 3, 13], [13, 4, 14], "i"), box([2, 3, 3], [3, 4, 13], "i"), box([13, 3, 3], [14, 4, 13], "i"),
    box([2, 7, 2], [14, 8, 14], "i"), box([3, 6, 3], [13, 7, 13], "i"),
    box([2, 8, 13], [3, 16, 14], "i"), box([13, 8, 13], [14, 16, 14], "i"),
    box([2, 15, 13], [14, 16, 14], "i"),
    boxuv([3, 8, 13.4], [13, 15, 13.6], "f", uv=[3, 4, 13, 11]),
    box([2, 11, 3], [3, 12, 12], "i"), box([13, 11, 3], [14, 12, 12], "i"), box([2, 8, 3], [3, 11, 4], "i"), box([13, 8, 3], [14, 11, 4], "i")], "i")
# Juego de te: tetera, hortensias y dos tazas con platillo (mismas posiciones que antes), cafe con te y asas
def cup(cx):
    x0 = cx - 1.5
    return [
        box([x0 - 0.5, 0, 2.5], [x0 + 3.5, 0.5, 6.5], "c"), box([x0 - 1, 0, 3], [x0 + 4, 0.5, 6], "c"),              # platillo en cruz
        box([x0 + 0.5, 0.5, 4], [x0 + 2.5, 1.5, 5], "c"),                                                       # pie
        box([x0, 1.5, 3.5], [x0 + 3, 2.4, 5.5], "c"), box([x0 - 0.5, 2, 3], [x0 + 3.5, 3, 6], "c"),               # cuerpo que se abre
        {"from": [x0, 2.9, 3.5], "to": [x0 + 3, 3.0, 5.5], "faces": {"up": {"texture": "#t"}}},                      # te
        box([x0 - 0.5, 2.9, 3], [x0 + 3.5, 3.2, 3.2], "g"), box([x0 - 0.5, 2.9, 5.8], [x0 + 3.5, 3.2, 6], "g"),       # filete dorado
        box([x0 - 0.5, 2.9, 3.2], [x0 - 0.3, 3.2, 5.8], "g"), box([x0 + 3.3, 2.9, 3.2], [x0 + 3.5, 3.2, 5.8], "g"),
        box([x0 + 3.5, 1.8, 4.3], [x0 + 4.3, 2.6, 4.7], "c") if cx > 8 else box([x0 - 1.3, 1.8, 4.3], [x0 - 0.5, 2.6, 4.7], "c")]
custom("garden_tea_set", {"i": I, "p": T("garden_pot"), "h": T("garden_hydrangea"), "c": T("garden_cup"), "g": T("garden_gold"), "t": T("garden_tea")}, [
    box([7, 0, 7], [9, 16, 9], "i"),
    box([6, 0, 10], [11, 4, 15], "p"), box([5, 4, 9], [12, 8, 16], "h"), box([6, 8, 10], [11, 10, 15], "h"), box([7, 4, 8], [10, 7, 9], "h"),
    *cup(3.5), *cup(12.5)], "p")
custom("garden_parasol_pole", {"i": I}, [box([7, 0, 7], [9, 16, 9], "i")], "i")
custom("garden_parasol_tip", {"i": I, "g": T("garden_gold")}, [box([7, 0, 7], [9, 8, 9], "i"), box([6, 6, 6], [10, 9, 10], "g"), box([7, 9, 7], [9, 10, 9], "g"), box([7.5, 10, 7.5], [8.5, 15, 8.5], "g"), box([7, 12, 7], [9, 13, 9], "g")], "i")
write("assets/mzcheckpoint/models/block/garden_grass.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "mzcheckpoint:block/garden_grass", "side": "mzcheckpoint:block/garden_grass_side", "bottom": "mzcheckpoint:block/garden_soil", "particle": "mzcheckpoint:block/garden_grass_side"}})
write("assets/mzcheckpoint/models/block/garden_soil.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "mzcheckpoint:block/garden_soil"}})
write("assets/mzcheckpoint/models/block/garden_parasol_lace.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "mzcheckpoint:block/garden_lace"}})

NAMES = {  # id: (en, es)
    "garden_grass": ("Garden Grass", "Cesped del Jardin"), "garden_soil": ("Garden Soil", "Tierra del Jardin"),
    "garden_table": ("White Iron Table", "Mesa de hierro blanco"), "garden_chair": ("White Iron Chair", "Silla de hierro blanco"),
    "garden_tea_set": ("Tea Set with Hydrangeas", "Juego de te con hortensias"), "garden_parasol_pole": ("Parasol Pole", "Mastil de sombrilla"),
    "garden_parasol_lace": ("Parasol Lace", "Encaje de sombrilla"), "garden_parasol_tip": ("Parasol Finial", "Remate de sombrilla")}
for n in NAMES:
    if n == "garden_chair":
        write(f"assets/mzcheckpoint/blockstates/{n}.json", {"variants": {f"facing={d}": {"model": "mzcheckpoint:block/garden_chair", "y": y}
                                                                          for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    else:
        write(f"assets/mzcheckpoint/blockstates/{n}.json", {"variants": {"": {"model": f"mzcheckpoint:block/{n}"}}})
    write(f"assets/mzcheckpoint/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"mzcheckpoint:block/{n}"}})

for fn, idx in (("en_us", 0), ("es_es", 1)):
    p = os.path.join(RES, f"assets/mzcheckpoint/lang/{fn}.json")
    with open(p, encoding="utf-8") as fh: d = json.load(fh)
    for n, v in NAMES.items(): d[f"block.mzcheckpoint.{n}"] = v[idx]
    with open(p, "w", encoding="utf-8") as fh: json.dump(d, fh, indent=2, ensure_ascii=False); fh.write("\n")

# Dimension: vacio (flat sin capas, bioma the_void = sin monstruos), tipo overworld (formato estable entre versiones).
write("data/mzcheckpoint/dimension/garden.json", {"type": "minecraft:overworld", "generator": {"type": "minecraft:flat", "settings": {
    "biome": "minecraft:the_void", "features": False, "lakes": False, "layers": [], "structure_overrides": []}}})


# ---------------------------------------------------------------- validacion
bad = []
for n in NAMES:
    for f in (f"assets/mzcheckpoint/blockstates/{n}.json", f"assets/mzcheckpoint/items/{n}.json"):
        if not os.path.exists(os.path.join(RES, f)): bad.append(f)
for root, _, files in os.walk(os.path.join(RES, "assets/mzcheckpoint/models/block")):
    for f in files:
        if not f.startswith("garden_"): continue
        m = json.load(open(os.path.join(root, f), encoding="utf-8"))
        for v in m.get("textures", {}).values():
            if not os.path.exists(os.path.join(TEX, v.split("/")[-1] + ".png")): bad.append(f + " -> " + v)
java = open(os.path.join(ROOT, "src/main/java/com/mzcheckpoint/garden/GardenBlocks.java"), encoding="utf-8").read() if os.path.exists(
    os.path.join(ROOT, "src/main/java/com/mzcheckpoint/garden/GardenBlocks.java")) else ""
for n in NAMES:
    if java and f'"{n}"' not in java: bad.append("GardenBlocks.java no registra " + n)
print("OK recursos del Jardin" if not bad else "FALLAS: " + str(bad))
sys.exit(1 if bad else 0)
