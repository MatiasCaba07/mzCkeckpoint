#!/usr/bin/env python3
"""Prueba corta de integracion con el terreno: dos ventanas de 48x48.
1) la plantilla esta puesta; 2) no queda vegetacion ni terreno natural encima de ella. No juzga el aspecto. Usage: SERVER_DIR"""
import pathlib
exec(pathlib.Path(__file__).with_name("smoke_regions.py").read_text().split("# ---- 1.")[0].replace('"-Dmzcheckpoint.diag=true",', ''))

NATURAL = re.compile(r"minecraft:(stone|deepslate|andesite|granite|diorite|tuff|dirt|coarse_dirt|grass_block|podzol|sand|red_sand|gravel|snow|snow_block|short_grass|tall_grass|fern|vine|\w+_log|\w+_leaves)$")
SITES = [("mathers_group", "mathers"), ("port_bloodsand", "port_bloodsand")]   # montana y agua; mas ventanas superan los 6 minutos

write_props("world", "mzcheckpoint\\:rezero_map")
layout = SRV / "world/mzcheckpoint/rezero_regions.properties"
s = Server()
for _ in range(120):
    if layout.exists(): break
    time.sleep(1)
P = props(layout.read_text())
check(len(GROUP) == 8, "8 grupos registrados")
windows = []
for g, sid in SITES:
    if P.get(g + ".status") != "placed": print("SIN SITIO", g); continue
    folder, rel, size, pieces, _ = STRUCT[sid]
    name, (px, py, pz), q = sorted(pieces, key=lambda p: abs(p[1][0] + 24 - size[0] // 2) + abs(p[1][2] + 24 - size[2] // 2))[0]
    x, z = int(P[g + ".x"]) + rel[0] + px, int(P[g + ".z"]) + rel[2] + pz
    windows.append((sid, folder, name, q, x, int(P[f"{g}.y.{sid}"]) + py, z))
    print("VENTANA", sid, "x", x, "z", z, "y", P[f"{g}.y.{sid}"])
for w in windows: load(s, "minecraft:overworld", w[4], w[6], w[4] + 47, w[6] + 47)
s.stop()
check(not [l for l in s.lines if "Exception" in l and "mzcheckpoint" in l], "sin excepciones del mod")

world = Region(SRV / "world/region")
for sid, folder, name, q, bx, by, bz in windows:
    t = nbt(gzip.decompress((TPL / folder / f"{name}.nbt").read_bytes())); pal = t.get("palette") or t["palettes"][0]
    total = ok = 0; top = {}; iscore = core_of(sid)
    for b in t["blocks"]:
        want = pal[b["state"]]["Name"]; want = RENAMED.get(want, want)
        if want in AIR or want == "minecraft:structure_void": continue
        x, y, z = b["pos"]
        if not iscore(bx + x - int(P[[g for g, i in SITES if i == sid][0] + ".x"]) - STRUCT[sid][1][0], bz + z - int(P[[g for g, i in SITES if i == sid][0] + ".z"]) - STRUCT[sid][1][2]): continue
        total += 1; ok += world.block(bx + x, by + y, bz + z) == want
        top[(x, z)] = max(y, top.get((x, z), y))
    check(100 * ok / max(1, total) >= 95, f"{sid} {name} colocado: {100 * ok / max(1, total):.1f}% de {total} bloques")
    over = collections.Counter()                              # otras piezas apiladas en la misma columna no cuentan
    meta = STRUCT[sid][3]; px, py, pz = next(p[1] for p in meta if p[0] == name)
    others = max((p[1][1] + p[2][1] for p in meta if p[1][0] == px and p[1][2] == pz), default=0) - py
    for (x, z), h in top.items():
        for y in range(max(h, others) + 1, min(319 - by, max(h, others) + 80)):
            b = world.block(bx + x, by + y, bz + z)
            if b and NATURAL.match(b): over[b] += 1
    check(sum(over.values()) == 0, f"{sid}: bloques naturales encima de la pieza = {sum(over.values())} {dict(over.most_common(3))}")
print("RESUMEN", "FALLOS " + "; ".join(fails) if fails else "INTEGRACION OK")
sys.exit(1 if fails else 0)
