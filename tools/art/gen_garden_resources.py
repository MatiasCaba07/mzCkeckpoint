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
custom("garden_table", {"i": I}, [
    box([4, 0, 4], [12, 1, 12], "i"), box([7, 1, 7], [9, 12, 9], "i"), box([5, 11, 5], [11, 13, 11], "i"),
    box([1, 14, 3], [15, 16, 13], "i"), box([3, 14, 1], [13, 16, 15], "i"), box([2, 13, 2], [14, 14, 14], "i")], "i")
custom("garden_chair", {"i": I}, [
    box([2, 0, 2], [3, 7, 3], "i"), box([13, 0, 2], [14, 7, 3], "i"), box([2, 0, 13], [3, 7, 14], "i"), box([13, 0, 13], [14, 7, 14], "i"),
    box([2, 7, 2], [14, 8, 14], "i"), box([2, 8, 13], [3, 16, 14], "i"), box([13, 8, 13], [14, 16, 14], "i"),
    box([2, 15, 13], [14, 16, 14], "i"), box([6, 9, 13], [10, 15, 14], "i"), box([4, 11, 13], [12, 12, 14], "i")], "i")
custom("garden_tea_set", {"i": I, "p": "mzcheckpoint:block/garden_pot", "h": "mzcheckpoint:block/garden_hydrangea", "c": "mzcheckpoint:block/garden_cup"}, [
    box([7, 0, 7], [9, 16, 9], "i"),
    box([6, 0, 10], [11, 4, 15], "p"), box([5, 4, 9], [12, 8, 16], "h"), box([6, 8, 10], [11, 10, 15], "h"), box([7, 4, 8], [10, 7, 9], "h"),
    box([2, 0, 3], [5, 2, 6], "c"), box([11, 0, 3], [14, 2, 6], "c"),
    box([1, 0, 2], [6, 1, 7], "c"), box([10, 0, 2], [15, 1, 7], "c")], "p")
custom("garden_parasol_pole", {"i": I}, [box([7, 0, 7], [9, 16, 9], "i")], "i")
custom("garden_parasol_tip", {"i": I}, [box([7, 0, 7], [9, 8, 9], "i"), box([6, 6, 6], [10, 9, 10], "i"), box([7.5, 9, 7.5], [8.5, 15, 8.5], "i")], "i")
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
