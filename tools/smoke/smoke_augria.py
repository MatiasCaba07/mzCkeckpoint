#!/usr/bin/env python3
"""Prueba corta, solo Augria: sitio de torre y capital con biomas reales, un tramo de camino colocado y uno omitido.
Usage: smoke_augria.py SERVER_DIR"""
import pathlib
# mismas utilidades que smoke_regions.py (todo lo anterior a su primera prueba)
exec(pathlib.Path(__file__).with_name("smoke_regions.py").read_text().split("# ---- 1.")[0])

write_props("world", "mzcheckpoint\\:rezero_map")
layout = SRV / "world/mzcheckpoint/rezero_regions.properties"
s = Server()
for _ in range(600):
    if layout.exists(): break
    time.sleep(1)
P = props(layout.read_text())
for k in sorted(P):
    if k.startswith("augria."): print("LAYOUT", k, P[k])
if P.get("augria.status") != "placed":
    s.stop(); sys.exit("FALLA augria sin sitio para torre y capital")
check(True, "augria: torre y capital tienen sitio")
ax, az = int(P["augria.x"]), int(P["augria.z"])
folder, rel, size, pieces, _ = STRUCT["augria_roads"]
omitted = set(P.get("augria.omitted", "").split(",")) - {""}
def seg(p): return f"t{p[1][0] // 192}_{p[1][2] // 192}"
def clear(p):
    (px, _, pz), (qx, _, qz) = p[1], p[2]; x, z = rel[0] + px, rel[2] + pz
    return all(x > r[0] + n[0] + 48 or x + qx < r[0] - 48 or z > r[2] + n[2] + 48 or z + qz < r[2] - 48
               for _, r, n, _, _ in (STRUCT["augria_tower_ice"], STRUCT["augria_capital"]))
segs = {seg(p) for p in pieces}
check(len(segs - omitted) > 0, f"tramos colocados {len(segs - omitted)} de {len(segs)}; omitidos {sorted(omitted)}")

windows = []                                       # (nombre, carpeta, pieza, esquina x, y, z, debe estar)
for want in (True, False):
    c = [p for p in pieces if clear(p) and (seg(p) not in omitted) == want]
    if not c: print("SIN PIEZA para comprobar:", "colocada" if want else "omitida"); continue
    name, (px, py, pz), q = c[len(c) // 2]
    windows.append((f"camino {name}", folder, name, q, ax + rel[0] + px, int(P["augria.y.augria_roads"]) + py, az + rel[2] + pz, want))
for sid in ("augria_capital", "augria_tower_ice"):
    f, r, n, ps, _ = STRUCT[sid]
    name, (px, py, pz), q = sorted(ps, key=lambda p: abs(p[1][0] - n[0] // 2) + abs(p[1][2] - n[2] // 2))[0]   # pieza central
    windows.append((sid, f, name, q, ax + r[0] + px, int(P[f"augria.y.{sid}"]) + py, az + r[2] + pz, True))
for w in windows: load(s, "minecraft:overworld", w[4], w[6], w[4] + w[3][0] - 1, w[6] + w[3][2] - 1)
s.stop()

world = Region(SRV / "world/region")
for label, f, name, q, bx, by, bz, want_placed in windows:
    t = nbt(gzip.decompress((TPL / f / f"{name}.nbt").read_bytes())); pal = t.get("palette") or t["palettes"][0]
    total = ok = 0
    for b in t["blocks"]:
        want = pal[b["state"]]["Name"]; want = RENAMED.get(want, want)
        if want in AIR or want == "minecraft:structure_void": continue
        total += 1; ok += world.block(bx + b["pos"][0], by + b["pos"][1], bz + b["pos"][2]) == want
    pct = 100 * ok / max(1, total)
    check(pct >= 90 if want_placed else pct < 90, f"{label} {'colocado' if want_placed else 'omitido'}: {pct:.1f}% de {total} bloques")
print("RESUMEN", "FALLOS " + "; ".join(fails) if fails else "SMOKE AUGRIA OK")
sys.exit(1 if fails else 0)
