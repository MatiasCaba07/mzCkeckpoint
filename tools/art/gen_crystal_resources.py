#!/usr/bin/env python3
"""Genera textura (cuerpo apagado/activo + icono), modelos, blockstate, item, receta, loot, tag y lang del Cristal de Proteccion. Idempotente.
Uso: python3 tools/art/gen_crystal_resources.py <raiz_del_proyecto>
Referencia: la gema aportada por el usuario (contorno azul marino, violetas facetados, nucleo lavanda-rosado luminoso). Textura 16x16 propia.
"""
import sys, os, json
from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
RES = os.path.join(ROOT, "src/main/resources")
A = os.path.join(RES, "assets/mzcheckpoint")
D = os.path.join(RES, "data")

NAVY = (16, 23, 113); DEEP = (67, 0, 143); DEEP2 = (89, 0, 188); EDGE = (30, 1, 125)
V1 = (108, 70, 226); V2 = (151, 94, 243); V3 = (116, 88, 206); V4 = (67, 37, 175)
LAV = (211, 183, 255); PINK = (216, 152, 252); WHITE = (252, 238, 255)


def shard(active):
    """Texture of the crystal body (16x16 used as block-space atlas): vertical facets with a luminous core column and diagonal facet lines."""
    img = Image.new("RGB", (16, 16)); px = img.load()
    cols = [V3, V3, V3, V3, V1, V2, LAV, WHITE, LAV, PINK, V1, DEEP2, DEEP, DEEP, DEEP, DEEP]
    for y in range(16):
        for x in range(16):
            c = cols[x]
            if (x + y) % 8 == 0: c = EDGE
            if y in (0, 15): c = tuple(int(v * 0.7) for v in c)
            if not active and 5 <= x <= 9: c = tuple(int(v * 0.8) for v in c)
            px[x, y] = c
    if not active:
        for y in range(16):
            for x in range(16):
                r, g, b = px[x, y]
                px[x, y] = tuple(int(c * 0.58 + t * 0.42 * 0.5) for c, t in zip((r, g, b), (40, 30, 90)))
    return img


def icon():
    """16x16 flat item icon: the oval gem of the reference (navy outline, white highlight, lavender core, deep purple shade)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = img.load()
    for y in range(16):
        for x in range(16):
            nx, ny = (x - 7.5) / 5.2, (y - 7.5) / 7.6
            r = nx * nx + ny * ny
            if r > 1.0: continue
            if r > 0.70: c = NAVY
            elif nx < -0.30 and ny < -0.15 and r < 0.52: c = WHITE
            elif abs(nx) < 0.38 and abs(ny) < 0.50: c = LAV if ny < 0.15 else PINK
            elif nx < 0: c = V2 if ny < 0.1 else V1
            elif ny > 0.35: c = V4
            else: c = DEEP if nx > 0.35 else DEEP2
            px[x, y] = c + (255,)
    return img


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False); f.write("\n")


def main():
    tex = os.path.join(A, "textures/block"); os.makedirs(tex, exist_ok=True)
    shard(False).save(os.path.join(tex, "protection_crystal.png"))
    shard(True).save(os.path.join(tex, "protection_crystal_active.png"))
    itex = os.path.join(A, "textures/item"); os.makedirs(itex, exist_ok=True)
    icon().save(os.path.join(itex, "protection_crystal.png"))
    # small faceted gem pointing up: tapered body + tip + two tilted side shards (rotated by the blockstate for floor / ceiling / walls)
    def box(f, t, rot=None):
        e = {"from": f, "to": t, "faces": {d: {"texture": "#all"} for d in ("north", "south", "east", "west", "up", "down")}}
        if rot: e["rotation"] = rot
        return e
    elements = [box([5, 0, 5], [11, 7, 11]), box([6, 7, 6], [10, 11, 10]), box([7, 11, 7], [9, 13, 9]),
                box([2.5, 0, 6.5], [5.5, 6, 9.5], {"angle": -22.5, "axis": "z", "origin": [4, 0, 8]}),
                box([10.5, 0, 6.5], [13.5, 5, 9.5], {"angle": 22.5, "axis": "z", "origin": [12, 0, 8]}),
                box([6.5, 0, 2.5], [9.5, 4, 5.5], {"angle": 22.5, "axis": "x", "origin": [8, 0, 4]})]
    for name in ("protection_crystal", "protection_crystal_active"):
        wjson(os.path.join(A, "models/block", name + ".json"), {"textures": {"all": "mzcheckpoint:block/" + name, "particle": "mzcheckpoint:block/" + name}, "elements": elements})
    rots = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "east": {"x": 90, "y": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}}
    variants = {}
    for act, model in (("false", "protection_crystal"), ("true", "protection_crystal_active")):
        for face_, r in rots.items():
            variants["active=%s,facing=%s" % (act, face_)] = dict({"model": "mzcheckpoint:block/" + model}, **r)
    wjson(os.path.join(A, "blockstates/protection_crystal.json"), {"variants": variants})
    wjson(os.path.join(A, "models/item/protection_crystal.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "mzcheckpoint:item/protection_crystal"}})
    wjson(os.path.join(A, "items/protection_crystal.json"), {"model": {"type": "minecraft:model", "model": "mzcheckpoint:item/protection_crystal"}})
    wjson(os.path.join(D, "mzcheckpoint/loot_table/blocks/protection_crystal.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
        "entries": [{"type": "minecraft:item", "name": "mzcheckpoint:protection_crystal"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": "mzcheckpoint:blocks/protection_crystal"})
    wjson(os.path.join(D, "mzcheckpoint/recipe/protection_crystal.json"), {"type": "minecraft:crafting_shaped", "category": "misc",
        "key": {"A": "minecraft:amethyst_shard", "L": "minecraft:lapis_lazuli", "D": "minecraft:diamond"}, "pattern": ["ALA", "LDL", "ALA"],
        "result": {"id": "mzcheckpoint:protection_crystal", "count": 2}})
    tag = os.path.join(D, "minecraft/tags/block/mineable/pickaxe.json")
    t = json.load(open(tag, encoding="utf-8"))
    if "mzcheckpoint:protection_crystal" not in t["values"]:
        t["values"].append("mzcheckpoint:protection_crystal"); wjson(tag, t)
    lang = {
        "es_es": {"block.mzcheckpoint.protection_crystal": "Cristal de Protección",
                  "item.mzcheckpoint.protection_crystal.lore": "Colócalos en las esquinas y puntos de un rectángulo (4, 8, 16 o 32) para cerrar una barrera contra las Mabeasts."},
        "en_us": {"block.mzcheckpoint.protection_crystal": "Protection Crystal",
                  "item.mzcheckpoint.protection_crystal.lore": "Place them on the corners and points of a rectangle (4, 8, 16 or 32) to close a barrier against Mabeasts."}}
    for lg, kv in lang.items():
        p = os.path.join(A, "lang", lg + ".json")
        s = open(p, encoding="utf-8").read()
        add = "".join('  %s: %s,\n' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in kv.items() if k not in s)
        if add:
            i = s.index("{") + 1
            s = s[:i] + "\n" + add.rstrip("\n").rstrip(",") + "," + s[i:]
            json.loads(s)
            open(p, "w", encoding="utf-8").write(s)


main()
