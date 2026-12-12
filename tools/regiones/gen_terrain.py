#!/usr/bin/env python3
"""Por construccion: rejilla de celdas de 4x4 con altura maxima (top) y minima (bottom) de bloques no aire, relativas al origen.
Salida: data/mzcheckpoint/regions/terrain/<id>.bin (int32 celdasX, celdasZ; luego por celda int16 top, int16 bottom; -1 = vacia)
y estadisticas en tools/regiones/terrain_stats.json (suelo modal, grosor bajo la superficie). Uso: gen_terrain.py [ids...]"""
import gzip, io, json, pathlib, re, struct, sys, collections
import numpy as np
from scipy import ndimage
from multiprocessing import Pool
R = pathlib.Path(__file__).resolve().parents[2]
D = json.load(open(R / "src/main/resources/data/mzcheckpoint/regions/regions.json"))
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:structure_void"}
S = struct.Struct(">")
# lo que no cuenta como suelo: agua y vegetacion
VEGETATION = re.compile(r"water|_log$|_wood$|_stem$|leaves|vine|short_grass|tall_grass|fern|bush|sapling|flower|mushroom|lily|kelp|seagrass|bamboo|sugar_cane|:snow$|dandelion|poppy|tulip|orchid|allium|daisy|cornflower|peony|lilac|rose")
# bloques que produce el terreno natural: una columna que solo tiene esto no es "construccion"
TERRAIN = re.compile(r"^minecraft:(grass_block|dirt|coarse_dirt|podzol|mycelium|rooted_dirt|mud|stone|deepslate|cobblestone|mossy_cobblestone|andesite|granite|diorite|tuff|sand|red_sand|gravel|snow_block|snow|powder_snow|ice|packed_ice|blue_ice|clay|terracotta|.*_terracotta|sandstone|red_sandstone|calcite|moss_block|moss_carpet|dirt_path|farmland|.*_ore|bedrock|netherrack|water|lava|dripstone_block|pointed_dripstone|grass|short_grass|tall_grass|fern|large_fern|dead_bush|.*_leaves|.*_log|.*_wood|vine|.*_flower|dandelion|poppy|azure_bluet|.*_tulip|cornflower|lily_of_the_valley|oxeye_daisy|allium|blue_orchid|sweet_berry_bush|bush|brown_mushroom|red_mushroom|lilac|rose_bush|peony|seagrass|tall_seagrass|kelp|kelp_plant|lily_pad|sugar_cane|cactus|bamboo|cave_vines.*|glow_lichen|azalea|flowering_azalea|spore_blossom|hanging_roots|big_dripleaf|small_dripleaf|.*_sapling|sea_pickle|.*_coral.*|bubble_column|brown_mushroom_block|red_mushroom_block|mushroom_stem|pumpkin|melon|cobweb|fire|firefly_bush|leaf_litter|wildflowers|pink_petals)$")
MOUNTAINS = {"mathers", "petelgeuse_temple"}
WET = {"elven_lake_city", "port_bloodsand"}
import os
RECORTAR = os.environ.get("RECORTAR_HUELLA") == "1"   # opcional: solo columnas con edificio (huella irregular)
CLOSE, R_MIN, R_MAX = 8, 3.0, 7.0   # cierre de huecos interiores; radio irregular del borde alrededor de lo construido
def core_mask(s, sx, sz, built, ct, cs, cw):
    """Columnas que se colocan tal cual. El resto del rectangulo de la plantilla es terreno de la exportacion y no se coloca:
    queda el terreno natural, unido con la rampa. Borde: lo construido + huecos cerrados + radio irregular (ruido determinista)."""
    if s["id"] == "augria_roads" or not RECORTAR: return ct >= 0   # por defecto la plantilla se coloca entera: su terreno, bosque y arboles son parte de la region
    b = built.copy()
    if s["id"] == "great_tree":                                           # copa y tronco del arbol: solo el conjunto mas grande, no los arboles sueltos del borde
        m = (ct - cs > 1) & (cs >= 0); lab, k = ndimage.label(ndimage.binary_dilation(m, iterations=3))
        if k: b |= m & (lab == 1 + int(np.argmax(ndimage.sum(np.ones_like(lab), lab, range(1, k + 1)))))
    if s["id"] in MOUNTAINS: b |= cs > s["ground"] + 4                    # la montana entera
    if s["id"] in WET: b |= cw >= 0
    if not b.any(): return b
    a = ndimage.distance_transform_edt(~b) <= CLOSE
    c = ndimage.distance_transform_edt(a) > CLOSE
    c |= b
    rng = np.random.default_rng(int.from_bytes(s["id"].encode(), "little") % (2**32))
    g = rng.random((sz // 10 + 3, sx // 10 + 3))
    n = ndimage.zoom(g, 10, order=3, mode="nearest")[:sz, :sx]
    n = (n - n.min()) / max(1e-9, n.max() - n.min())
    r = R_MIN + (R_MAX - R_MIN) * n
    return ndimage.distance_transform_edt(~c) <= r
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
    built = np.zeros((sz, sx), bool)
    ct = [-1] * (sx * sz); cb = [-1] * (sx * sz); cs = [-1] * (sx * sz); cw = [-1] * (sx * sz)     # por columna: mas alto, mas bajo, suelo y superficie de agua
    for p in s["pieces"]:
        pal, bl = read_piece(base / (p["name"] + ".nbt"))
        ox, oy, oz = p["offset"]
        for (x, y, z), st in bl:
            if pal[st] in AIR: continue
            gx, gy, gz = ox + x, oy + y, oz + z; c = (gz // 4) * nx + gx // 4
            if gy > top[c]: top[c] = gy
            if gy < bot[c]: bot[c] = gy
            col[(gx, gz)] = col.get((gx, gz), 0) + 1
            i = gz * sx + gx
            ct[i] = max(ct[i], gy); cb[i] = gy if cb[i] < 0 else min(cb[i], gy)
            if not VEGETATION.search(pal[st]): cs[i] = max(cs[i], gy)
            if not TERRAIN.match(pal[st]): built[gz, gx] = True
            if pal[st] == "minecraft:water": cw[i] = max(cw[i], gy)
    core = core_mask(s, sx, sz, built, np.array(ct).reshape(sz, sx), np.array(cs).reshape(sz, sx), np.array(cw).reshape(sz, sx))
    depth = [int(v) for v in np.minimum(15, ndimage.distance_transform_edt(np.pad(core, 1))[1:-1, 1:-1]).astype(int).ravel()]   # columnas hasta el borde de la huella (0 = fuera)
    libre = ~ndimage.binary_dilation(built, iterations=2)   # columnas sin construccion cerca: ahi los arboles del borde se pueden aclarar
    depth = [d + (256 if f else 0) for d, f in zip(depth, libre.ravel())]
    stats_core = int(core.sum()); core = [int(v) for v in core.ravel()]
    bot = [b if b < 10**6 else -1 for b in bot]
    mode = collections.Counter(b for b in bot if b >= 0).most_common(1)
    (R / "src/main/resources/data/mzcheckpoint/regions/terrain").mkdir(parents=True, exist_ok=True)
    (R / f"src/main/resources/data/mzcheckpoint/regions/terrain/{s['id']}.col.gz").write_bytes(
        gzip.compress(struct.pack(">ii", sx, sz) + b"".join(struct.pack(f">{len(a)}h", *a) for a in (ct, cb, cs, cw, core, depth)), 9, mtime=0))
    vals = sorted(col.values())
    return s["id"], {"celdas": [nx, nz], "bottom_moda": mode[0][0] if mode else 0, "columnas_nucleo": stats_core, "columnas_rectangulo": sx * sz, "celdas_con_contenido": sum(1 for t in top if t >= 0),
                     "bloques_por_columna_mediana": vals[len(vals) // 2] if vals else 0}
if __name__ == "__main__":
    want = set(sys.argv[1:])
    ss = [s for g in D["groups"] for s in g["structures"] if not want or s["id"] in want]
    ss.sort(key=lambda s: -len(s["pieces"]))
    with Pool(2) as pool: res = dict(pool.map(one, ss, chunksize=1))
    (R / "tools/regiones/terrain_stats.json").write_text(json.dumps(res, indent=1))
    print(json.dumps(res))
