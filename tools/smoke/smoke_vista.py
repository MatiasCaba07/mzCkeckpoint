#!/usr/bin/env python3
"""Vista aerea y medidas del encaje de las regiones con el terreno natural (no es una prueba de aspecto: genera imagenes para mirarlas).
Genera una ventana alrededor de cada sitio, lee los .mca guardados y escribe en SERVER_DIR/vista: PNG cenital (color por bloque + relieve),
PNG de bloques con borde de la huella y medidas del contorno. Usage: smoke_vista.py SERVER_DIR [grupo:estructura ...]"""
import pathlib, sys
SRC = pathlib.Path(__file__).with_name("smoke_regions.py").read_text().split("# ---- 1.")[0].replace('"-Dmzcheckpoint.diag=true",', '')
ARGS = [a for a in sys.argv[2:]]
sys.argv = sys.argv[:2]
exec(SRC)
import numpy as np
from PIL import Image

SITES = [tuple(a.split(":")) for a in ARGS] or [("great_tree", "great_tree"), ("sanctuary", "sanctuary_village_tomb")]
HALF = int(os.environ.get("VISTA_HALF", "64"))
OUT = SRV / "vista"; OUT.mkdir(exist_ok=True)
COLORS = [(r"water", (50, 90, 200)), (r"leaves|azalea", (30, 110, 40)), (r"_log|_wood|_stem", (95, 70, 40)), (r"grass_block|moss|short_grass|tall_grass|fern|bush", (95, 160, 60)),
          (r"snow|powder", (245, 248, 250)), (r"ice", (160, 200, 240)), (r"podzol", (110, 80, 40)), (r"dirt|mud|rooted|path|farmland", (125, 90, 55)), (r"red_sand|red_sandstone|terracotta", (190, 100, 50)),
          (r"sand|sandstone", (225, 210, 150)), (r"gravel", (130, 125, 120)), (r"stone_brick|cobble|andesite|granite|diorite|tuff|deepslate|stone|calcite|basalt|ore", (125, 125, 130)),
          (r"quartz|white|calcite", (235, 235, 230)), (r"planks|stairs|slab|fence|door", (160, 120, 70)), (r"flower|tulip|dandelion|poppy|orchid|allium|daisy", (220, 60, 140)), (r"lava|magma", (230, 100, 20))]
COL = [(re.compile(r), c) for r, c in COLORS]
def color(name):
    n = name.replace("minecraft:", "")
    for rx, c in COL:
        if rx.search(n): return c
    return (170, 60, 170)
def skip(name): return name in AIR or name in ("minecraft:barrier", "minecraft:light", "minecraft:structure_void")

def chunk_top(c):
    """(alturas, nombres) de la capa superior visible de un chunk guardado; 16x16."""
    H = np.full((16, 16), -999, np.int32); N = [[None] * 16 for _ in range(16)]
    for sec in sorted(c["sections"], key=lambda s: -s["Y"]):
        bs = sec["block_states"]; pal = [p["Name"] for p in bs["palette"]]
        if len(pal) == 1: idx = np.zeros(4096, np.int64)
        else:
            bits = max(4, (len(pal) - 1).bit_length()); per = 64 // bits
            arr = np.array(bs["data"], dtype=np.int64).view(np.uint64); i = np.arange(4096)
            idx = ((arr[i // per] >> ((i % per) * bits).astype(np.uint64)) & np.uint64((1 << bits) - 1)).astype(np.int64)
        solid = np.array([not skip(n) for n in pal])[idx].reshape(16, 16, 16)    # y, z, x
        for z in range(16):
            for x in range(16):
                if H[z, x] != -999: continue
                col = np.nonzero(solid[:, z, x])[0]
                if len(col): y = col[-1]; H[z, x] = sec["Y"] * 16 + y; N[z][x] = pal[idx.reshape(16, 16, 16)[y, z, x]]
    return H, N

write_props("world", "mzcheckpoint\\:rezero_map")
layout = SRV / "world/mzcheckpoint/rezero_regions.properties"
s = Server()
for _ in range(120):
    if layout.exists(): break
    time.sleep(1)
P = props(layout.read_text()); wins = []
for g, sid, *_edge in SITES:
    if P.get(g + ".status") != "placed": print("SIN SITIO", g); continue
    folder, rel, size, pieces, _ = STRUCT[sid]; iscore = core_of(sid)
    b = gzip.decompress((ROOT / f"src/main/resources/data/mzcheckpoint/regions/terrain/{sid}.col.gz").read_bytes())
    sx, sz = struct.unpack_from(">ii", b, 0); core = np.array(struct.unpack_from(f">{sx*sz}h", b, 8 + 4 * sx * sz * 2)).reshape(sz, sx)
    zs, xs = np.nonzero(core)
    cx = int(P[g + ".x"]) + rel[0] + int(xs.mean()); cz = int(P[g + ".z"]) + rel[2] + int(zs.mean())
    at = (_edge[0] if _edge else os.environ.get("VISTA_AT", ""))   # w/e/n/s: centrar en el borde del rectangulo (donde se une con el terreno natural)
    if at:
        x0r, x1r, z0r, z1r = int(xs.min()), int(xs.max()), int(zs.min()), int(zs.max()); bx, bz = int(P[g + ".x"]) + rel[0], int(P[g + ".z"]) + rel[2]
        k = {"w": int(np.argmin(xs)), "e": int(np.argmax(xs)), "n": int(np.argmin(zs)), "s": int(np.argmax(zs))}.get(at, 0)   # el punto mas extremo del contenido real
        cx = bx + int(xs[k]); cz = bz + int(zs[k])
    cx, cz = (cx >> 4) << 4, (cz >> 4) << 4
    wins.append((g, sid, cx - HALF, cz - HALF, cx + HALF - 1, cz + HALF - 1, int(P[g + ".x"]) + rel[0], int(P[g + ".z"]) + rel[2], core))
    print("VENTANA", g, wins[-1][2:6])
for w in wins: load(s, "minecraft:overworld", w[2], w[3], w[4], w[5])
s.stop()
check(not [l for l in s.lines if "Exception" in l and "mzcheckpoint" in l], "sin excepciones del mod")
world = Region(SRV / "world/region")
for g, sid, x0, z0, x1, z1, ox, oz, core in wins:
    W = x1 - x0 + 1; H = np.zeros((W, W), np.int32); IMG = np.zeros((W, W, 3), np.uint8); NAMES = [[None] * W for _ in range(W)]
    for cz in range(z0 >> 4, (z1 >> 4) + 1):
        for cx in range(x0 >> 4, (x1 >> 4) + 1):
            c = world.chunk(cx, cz)
            if not c: continue
            h, n = chunk_top(c)
            for z in range(16):
                for x in range(16):
                    X, Z = (cx << 4) + x - x0, (cz << 4) + z - z0
                    if 0 <= X < W and 0 <= Z < W and n[z][x]: H[Z, X] = h[z, x]; NAMES[Z][X] = n[z][x]; IMG[Z, X] = color(n[z][x])
    # relieve: sombra segun la pendiente hacia el noroeste
    gy, gx = np.gradient(H.astype(float)); shade = np.clip(1 + 0.12 * (gx + gy), 0.6, 1.4)
    shaded = np.clip(IMG * shade[..., None], 0, 255).astype(np.uint8)
    # huella: columnas colocadas (nucleo) del rectangulo exportado
    foot = np.zeros((W, W), bool)
    for Z in range(W):
        for X in range(W):
            rx, rz = x0 + X - ox, z0 + Z - oz
            if 0 <= rx < core.shape[1] and 0 <= rz < core.shape[0]: foot[Z, X] = core[rz, rx] != 0
    edge = foot & ~(np.roll(foot, 1, 0) & np.roll(foot, -1, 0) & np.roll(foot, 1, 1) & np.roll(foot, -1, 1))
    marked = shaded.copy(); marked[edge] = (255, 0, 0)
    import base64
    for name, im in ((g + "_color", shaded), (g + "_huella", marked)):
        pic = Image.fromarray(im).resize((W * 2, W * 2), Image.NEAREST); pic.save(OUT / (name + ".png"))
        buf = io.BytesIO(); pic.quantize(48).save(buf, "PNG", optimize=True); txt = base64.b64encode(buf.getvalue()).decode()
        for i in range(0, len(txt), 3000): print(f"IMG {name} {i // 3000} {txt[i:i + 3000]}", flush=True)   # el artefacto no se puede bajar desde aqui: va en el registro
    # medidas: salto de altura en el contorno, rectitud del borde del bosque y cobertura de las pendientes
    dh = np.abs(np.diff(H, axis=0, prepend=H[:1])) + np.abs(np.diff(H, axis=1, prepend=H[:, :1]))
    ring = np.zeros((W, W), bool)
    from scipy import ndimage
    ring = ndimage.binary_dilation(edge, iterations=6)
    steep = ring & (dh >= 3)
    bare = sum(1 for Z, X in zip(*np.nonzero(steep)) if NAMES[Z][X] and re.search(r"stone|dirt$|gravel|andesite|granite|diorite|deepslate", NAMES[Z][X]))
    leaves = np.array([[bool(NAMES[Z][X] and "leaves" in NAMES[Z][X]) for X in range(W)] for Z in range(W)])
    print(f"MEDIDAS {g}: columnas contorno {int(edge.sum())}; salto medio {dh[edge].mean():.2f}; saltos>=3 en banda {int(steep.sum())} (piedra/tierra desnuda {bare}); "
          f"hojas dentro de la huella {leaves[foot].mean():.2f}, fuera {leaves[~foot].mean():.2f}")
    print("  sin color asignado:", collections.Counter(n for row in NAMES for n in row if n and color(n) == (170, 60, 170)).most_common(6))
    c = collections.Counter(NAMES[Z][X] for Z, X in zip(*np.nonzero(ring)) if NAMES[Z][X]); print("  superficie en la banda:", c.most_common(8))
print("RESUMEN", "FALLOS " + "; ".join(fails) if fails else "VISTA OK")
sys.exit(1 if fails else 0)
