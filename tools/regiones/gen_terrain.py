#!/usr/bin/env python3
"""Por construccion: rejilla de celdas de 4x4 con altura maxima (top) y minima (bottom) de bloques no aire, relativas al origen.
Salida: data/mzcheckpoint/regions/terrain/<id>.bin (int32 celdasX, celdasZ; luego por celda int16 top, int16 bottom; -1 = vacia)
y estadisticas en tools/regiones/terrain_stats.json (suelo modal, grosor bajo la superficie). Uso: gen_terrain.py [ids...]"""
import gzip, io, json, pathlib, struct, sys, collections
from multiprocessing import Pool
R = pathlib.Path(__file__).resolve().parents[2]
D = json.load(open(R / "src/main/resources/data/mzcheckpoint/regions/regions.json"))
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
S = struct.Struct(">")
def read_piece(path):
    b = gzip.open(path).read(); pos = 0
    def u(f):
        nonlocal pos
        v = struct.unpack_from(">" + f, b, pos)[0]; pos += struct.calcsize(f); return v
    def text():
        nonlocal pos
        n = u("H"); s = b[pos:pos + n].decode("utf-8", "replace"); pos += n; return s
    def skip(t):
        nonlocal pos
        if t in (1,2,3,4,5,6): pos += (1,2,4,8,4,8)[t-1]
        elif t == 7: pos += 4 + u("i")
        elif t == 8: text()
        elif t == 9:
            e, n = u("b"), u("i")
            for _ in range(n): skip(e)
        elif t == 10:
            while (e := u("b")): text(); skip(e)
        elif t == 11: pos += 4 + 4 * u("i")
        else: pos += 4 + 8 * u("i")
    u("b"); text()
    palette = []; blocks = []
    while (t := u("b")):
        name = text()
        if name == "palette" and t == 9:
            u("b"); n = u("i")
            for _ in range(n):
                nm = None
                while (e := u("b")):
                    k = text()
                    if k == "Name": nm = text()
                    else: skip(e)
                palette.append(nm)
        elif name == "blocks" and t == 9:
            u("b"); n = u("i")
            for _ in range(n):
                p = None; st = None
                while (e := u("b")):
                    k = text()
                    if k == "pos": u("b"); u("i"); p = (u("i"), u("i"), u("i"))
                    elif k == "state": st = u("i")
                    else: skip(e)
                blocks.append((p, st))
        else: skip(t)
    return palette, blocks
def one(s):
    sx, sy, sz = s["size"]; nx, nz = (sx + 3) // 4, (sz + 3) // 4
    top = [-1] * (nx * nz); bot = [10**6] * (nx * nz); thick = collections.Counter(); col = {}
    base = R / "src/main/resources/data/mzcheckpoint/structure" / s["folder"]
    for p in s["pieces"]:
        pal, bl = read_piece(base / (p["name"] + ".nbt"))
        ox, oy, oz = p["offset"]
        for (x, y, z), st in bl:
            if pal[st] in AIR: continue
            gx, gy, gz = ox + x, oy + y, oz + z; c = (gz // 4) * nx + gx // 4
            if gy > top[c]: top[c] = gy
            if gy < bot[c]: bot[c] = gy
            col[(gx, gz)] = col.get((gx, gz), 0) + 1
    bot = [b if b < 10**6 else -1 for b in bot]
    mode = collections.Counter(b for b in bot if b >= 0).most_common(1)
    out = struct.pack(">ii", nx, nz) + b"".join(struct.pack(">hh", t, b) for t, b in zip(top, bot))
    (R / "src/main/resources/data/mzcheckpoint/regions/terrain").mkdir(parents=True, exist_ok=True)
    (R / f"src/main/resources/data/mzcheckpoint/regions/terrain/{s['id']}.bin").write_bytes(out)
    vals = sorted(col.values())
    return s["id"], {"celdas": [nx, nz], "bottom_moda": mode[0][0] if mode else 0, "celdas_con_contenido": sum(1 for t in top if t >= 0),
                     "bloques_por_columna_mediana": vals[len(vals) // 2] if vals else 0}
if __name__ == "__main__":
    want = set(sys.argv[1:])
    ss = [s for g in D["groups"] for s in g["structures"] if not want or s["id"] in want]
    ss.sort(key=lambda s: -len(s["pieces"]))
    with Pool(2) as pool: res = dict(pool.map(one, ss, chunksize=1))
    (R / "tools/regiones/terrain_stats.json").write_text(json.dumps(res, indent=1))
    print(json.dumps(res))
