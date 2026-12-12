#!/usr/bin/env python3
"""(helpers copiados de smoke.py) Boots a real 1.21.11 Fabric dedicated server with the preset, generates the temple area (half of it,
restart, the other half, far side first) and compares the saved region files with the templates.
Usage: smoke.py SERVER_DIR   (SERVER_DIR holds server.jar and mods/; eula.txt is written by the workflow)"""
import math, collections, glob, gzip, io, os, pathlib, re, struct, subprocess, sys, threading, time, zlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRV = pathlib.Path(sys.argv[1]).resolve()
SEED = 8675309
TEMPLATES = ROOT / "src/main/resources/data/mzcheckpoint/structure/petelgeuse_temple/petelgeuse_temple"
OFFSETS = {"p00_00": (0,0,0), "p00_01": (0,1,48), "p00_02": (0,15,96), "p01_00": (48,0,0), "p01_01": (48,4,48),
           "p01_02": (48,3,96), "p02_00": (96,1,0), "p02_01": (96,4,48), "p02_02": (96,0,96)}
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
RENAMED = {"minecraft:grass": "minecraft:short_grass", "minecraft:chain": "minecraft:iron_chain"}

def nbt(data):
    s = io.BytesIO(data)
    def u(f): return struct.unpack(">" + f, s.read(struct.calcsize(f)))[0]
    def text(): return s.read(u("H")).decode("utf-8", "replace")
    def val(t):
        if t in (1,2,3,4,5,6): return u("bhiqfd"[t-1])
        if t == 7: return s.read(u("i"))
        if t == 8: return text()
        if t == 9:
            e, n = u("b"), u("i"); return [val(e) for _ in range(n)]
        if t == 10:
            d = {}
            while (e := u("b")): k = text(); d[k] = val(e)
            return d
        n = u("i"); f = "i" if t == 11 else "q"
        return list(struct.unpack(">%d%s" % (n, f), s.read(n * struct.calcsize(f))))
    t = u("b"); text(); return val(t)

class Region:
    def __init__(self, folder): self.folder, self.cache = folder, {}
    def chunk(self, cx, cz):
        if (cx, cz) not in self.cache:
            p = self.folder / f"r.{cx>>5}.{cz>>5}.mca"; out = None
            if p.exists():
                b = p.read_bytes(); i = 4 * ((cx & 31) + 32 * (cz & 31)); off = int.from_bytes(b[i:i+3], "big") * 4096
                if off:
                    n = int.from_bytes(b[off:off+4], "big"); assert b[off+4] == 2, "compresion inesperada"
                    out = nbt(zlib.decompress(b[off+5:off+4+n]))
            self.cache[cx, cz] = out
        return self.cache[cx, cz]
    def block(self, x, y, z):
        c = self.chunk(x >> 4, z >> 4)
        if not c: return None
        for sec in c["sections"]:
            if sec["Y"] == y >> 4:
                bs = sec["block_states"]; pal = bs["palette"]
                if len(pal) == 1: return pal[0]["Name"]
                bits = max(4, (len(pal) - 1).bit_length()); per = 64 // bits
                i = (y & 15) * 256 + (z & 15) * 16 + (x & 15)
                return pal[(bs["data"][i // per] >> (i % per * bits)) & ((1 << bits) - 1)]["Name"]
        return "minecraft:air"

class Server:
    def __init__(self):
        self.lines = []
        self.p = subprocess.Popen(["java", "-Xmx3G", "-Dmzcheckpoint.diag=true", "-jar", "server.jar", "nogui"], cwd=SRV, text=True,
                                  stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        threading.Thread(target=self._read, daemon=True).start()
        self.wait(r"Done \(", 600)
    def _read(self):
        for l in self.p.stdout:
            self.lines.append(l)
            if re.search(r"mzcheckpoint|ERROR|Exception|Done \(|nearest|Preparing", l): print(l, end="", flush=True)
    def wait(self, rx, seconds, start=0):
        end = time.time() + seconds
        while time.time() < end:
            for l in self.lines[start:]:
                if re.search(rx, l): return l
            if self.p.poll() is not None: sys.exit("el servidor se cerro:\n" + "".join(self.lines[-60:]))
            time.sleep(0.5)
        sys.exit("sin respuesta a " + rx + ":\n" + "".join(self.lines[-30:]))
    def cmd(self, c): self.p.stdin.write(c + "\n"); self.p.stdin.flush()
    def load(self, x0, z0, x1, z1):
        self.cmd(f"forceload add {x0} {z0} {x1} {z1}")
        for x in range(x0, x1 + 16, 16):
            for z in range(z0, z1 + 16, 16):
                for _ in range(600):
                    n = len(self.lines); self.cmd(f"execute if loaded {min(x,x1)} 0 {min(z,z1)}")
                    if "passed" in self.wait(r"Test (passed|failed)", 900, n): break
                    time.sleep(0.5)
        time.sleep(15)
    def stop(self):
        self.cmd("save-all flush"); self.wait(r"Saved the game", 300); self.cmd("stop"); self.p.wait(300)


TPL = ROOT / "src/main/resources/data/mzcheckpoint/structure"
REF = {"royal_capital": "royal_capital", "augria": "augria_capital", "port_bloodsand": "port_bloodsand", "elven_lake_city": "elven_lake_city", "mathers_group": "mathers", "sanctuary": "sanctuary_village_tomb",
       "great_tree": "great_tree", "snow_forest": "sanctuary_snow_forest"}
DATA = [l.split("\t") for l in (ROOT / "src/main/resources/data/mzcheckpoint/regions/regions.tsv").read_text().splitlines() if l and l[0] != "#"]
STRUCT = {}                                   # id -> (folder, rel, size, pieces)
cur = None; gname = None; GROUP = {}
for f in DATA:
    if f[0] == "G": gname = f[1]; GROUP[gname] = (f[2], int(f[3]), int(f[4]))
    elif f[0] == "S": cur = f[1]; STRUCT[cur] = (f[2], tuple(map(int, f[3:6])), tuple(map(int, f[6:9])), [], gname)
    else: STRUCT[cur][3].append((f[1], tuple(map(int, f[2:5])), tuple(map(int, f[5:8]))))

def core_of(sid):
    """Columnas (x, z relativas al origen de la construccion) que se colocan: el resto del rectangulo exportado es terreno natural (regions/terrain/ID.col.gz)."""
    b = gzip.decompress((ROOT / f"src/main/resources/data/mzcheckpoint/regions/terrain/{sid}.col.gz").read_bytes())
    sx, sz = struct.unpack_from(">ii", b, 0); n = sx * sz
    core = struct.unpack_from(f">{n}h", b, 8 + 4 * n * 2)
    return lambda x, z: 0 <= x < sx and 0 <= z < sz and core[z * sx + x] != 0
def props(text): return dict(l.split("=", 1) for l in text.splitlines() if "=" in l and not l.startswith("#"))
def write_props(level_name, level_type):
    (SRV / "server.properties").write_text(f"level-type={level_type}\nlevel-name={level_name}\nlevel-seed={SEED}\nonline-mode=false\n"
        "max-tick-time=-1\npause-when-empty-seconds=0\nview-distance=4\n")

def load(s, dim, x0, z0, x1, z1):
    s.cmd(f"execute in {dim} run forceload add {x0} {z0} {x1} {z1}")
    for x in range(x0, x1 + 16, 16):
        for z in range(z0, z1 + 16, 16):
            for _ in range(900):
                n = len(s.lines); s.cmd(f"execute in {dim} if loaded {min(x,x1)} 0 {min(z,z1)}")
                if "passed" in s.wait(r"Test (passed|failed)", 900, n): break
                time.sleep(0.5)
    time.sleep(10)

def command(s, c):
    """Salida completa de un comando de consola. La consola se procesa en orden: se espera un marcador, no un tiempo fijo."""
    n = len(s.lines); mark = f"fin-comando-{n}"
    s.cmd(c); s.cmd("say " + mark); s.wait(mark, 600, n)
    return "".join(s.lines[n:])

fails = []
def check(cond, msg):
    print(("OK    " if cond else "FALLA ") + msg, flush=True)
    if not cond: fails.append(msg)

# ---- 1. normal world: the mod must not touch it
write_props("world_normal", "minecraft\\:normal")
s = Server()
check("no usa el preset" in command(s, "rezero list"), "mundo normal: /rezero no actua")
s.stop()
check(not (SRV / "world_normal/mzcheckpoint/rezero_regions.properties").exists(), "mundo normal: sin layout de regiones")

# ---- 2. RezeroMap world
write_props("world", "mzcheckpoint\\:rezero_map")
layout = SRV / "world/mzcheckpoint/rezero_regions.properties"
s = Server()
for _ in range(180):
    if layout.exists(): break
    time.sleep(1)
assert layout.exists(), "no se creo el layout de regiones"
first = layout.read_text(); P = props(first)
placed = {g: (int(P[g + ".x"]), int(P[g + ".z"])) for g in GROUP if P.get(g + ".status") == "placed"}
for g in GROUP: print("REGION", g, P.get(g + ".status"), placed.get(g))
# distances, ring and separation (same dimension)
for g, (x, z) in placed.items():
    dim, w, d = GROUP[g]
    far = max(math.hypot(cx, cz) for cx in (x, x + w) for cz in (z, z + d))
    near = math.hypot(max(x, min(0, x + w)), max(z, min(0, z + d)))
    check(1500 <= near and far <= 10000, f"{g}: anillo 1500-10000 (cerca {near:.0f}, lejos {far:.0f})")
for a in placed:
    for b in placed:
        if a < b and (GROUP[a][0] == "nether_roof") == (GROUP[b][0] == "nether_roof"):
            (xa, za), (xb, zb) = placed[a], placed[b]
            dx = max(0, xa - (xb + GROUP[b][1]), xb - (xa + GROUP[a][1])); dz = max(0, za - (zb + GROUP[b][2]), zb - (za + GROUP[a][2]))
            check(math.hypot(dx, dz) >= 256, f"separacion {a}/{b} = {math.hypot(dx, dz):.0f}")

# commands (console): list/info/help; reserved ones must not appear
out = command(s, "rezero list"); check(all(k in out for k in ("lugunica", "augria", "port_bloodsand", "elven_city", "mathers", "sanctuary", "great_tree", "snow_forest")), "/rezero list muestra los 8 destinos")
check(len(placed) == len(GROUP), f"todas las regiones tienen sitio (faltan: {sorted(set(GROUP) - set(placed))})")
check(int(P.get("snow_forest.y.sanctuary_snow_forest", "0")) >= 128, "snow_forest sobre el techo del Nether (y>=128)")
check("Solo jugadores" in command(s, "rezero tp augria"), "/rezero tp desde consola no teletransporta")
check(not any(w in out.lower() for w in ("pradera", "meadow", "tunel", "tunnel")), "/rezero list no muestra las reservadas (pradera/tunel de Pleyades)")
check("great_tree" in command(s, "rezero tp help"), "/rezero tp help")
out = command(s, "rezero info augria"); check("augria" in out and "huella" in out, "/rezero info augria")
out = command(s, "rezero tp pleiades_meadow"); check("reservado" in out or "desconocido" in out, "/rezero tp rechaza destinos reservados")

# ---- 3. windows: far (east) half first, restart, then the west half
WIN = 64
win = {}
for g, (x, z) in placed.items():
    sid = REF[g]; folder, rel, size, pieces, _ = STRUCT[sid]
    cx = ((x + rel[0] + size[0] // 2) >> 4) << 4; cz = ((z + rel[2] + size[2] // 2) >> 4) << 4
    win[g] = (cx - WIN, cz - WIN, cx + WIN - 1, cz + WIN - 1, cx, GROUP[g][0] == "nether_roof")
def dimname(g): return "minecraft:the_nether" if win[g][5] else "minecraft:overworld"
for g, (x0, z0, x1, z1, cx, _) in win.items(): load(s, dimname(g), cx, z0, x1, z1)
s.stop()
s = Server()
for g, (x0, z0, x1, z1, cx, _) in win.items(): load(s, dimname(g), x0, z0, cx - 1, z1)
# Augria roads: one placed stretch away from the buildings must exist in the world, one omitted stretch must not
road_checks = []
if "augria" in placed:
    folder, rel, size, pieces, _ = STRUCT["augria_roads"]; omitted = set(P.get("augria.omitted", "").split(",")) - {""}
    def clear(p):
        (px, py, pz), (qx, qy, qz) = p[1], p[2]; x, z = rel[0] + px, rel[2] + pz
        return all(x > r[0] + n[0] + 48 or x + qx < r[0] - 48 or z > r[2] + n[2] + 48 or z + qz < r[2] - 48 for _, r, n, _, _ in (STRUCT["augria_tower_ice"], STRUCT["augria_capital"]))
    segs = {f"t{p[1][0] // 192}_{p[1][2] // 192}" for p in pieces}
    print("CAMINOS tramos", len(segs), "omitidos", len(omitted), sorted(omitted))
    check(len(segs - omitted) > 0, f"augria: {len(segs - omitted)} tramos de camino colocados de {len(segs)}")
    for want_placed in (True, False):
        c = [p for p in pieces if clear(p) and (f"t{p[1][0] // 192}_{p[1][2] // 192}" not in omitted) == want_placed]
        if not c: print("CAMINOS sin pieza para comprobar:", "colocada" if want_placed else "omitida"); continue
        p = c[len(c) // 2]; x, z = placed["augria"][0] + rel[0] + p[1][0], placed["augria"][1] + rel[2] + p[1][2]
        load(s, "minecraft:overworld", x, z, x + p[2][0] - 1, z + p[2][2] - 1); road_checks.append((want_placed, p, x, z))
n = len(s.lines); s.cmd("rezero list"); time.sleep(3)
check("generada" in "".join(s.lines[n:]), "/rezero list marca regiones generadas")
s.stop()
check(layout.read_text().replace("generated=false", "generated=true") != "" and
      {k: v for k, v in props(layout.read_text()).items() if not k.endswith((".generated", ".blend"))} == {k: v for k, v in P.items() if not k.endswith((".generated", ".blend"))},
      "persistencia: posiciones identicas tras reiniciar")

# ---- 4. compare saved blocks with the templates inside each window
for g, (x0, z0, x1, z1, cx, nether) in win.items():
    world = Region(SRV / ("world/DIM-1/region" if nether else "world/region"))
    ox, oz = placed[g]; sid = REF[g]; folder, rel, size, pieces, _ = STRUCT[sid]; y0 = int(P[f"{g}.y.{sid}"])
    total = ok = 0; bad = collections.Counter(); ents = 0; iscore = core_of(sid)
    for name, (px, py, pz), (qx, qy, qz) in pieces:
        bx, bz = ox + rel[0] + px, oz + rel[2] + pz
        if bx > x1 or bx + qx - 1 < x0 or bz > z1 or bz + qz - 1 < z0: continue
        t = nbt(gzip.decompress((TPL / folder / f"{name}.nbt").read_bytes())); pal = t.get("palette") or t["palettes"][0]
        for b in t["blocks"]:
            x, y, z = bx + b["pos"][0], y0 + py + b["pos"][1], bz + b["pos"][2]
            if not (x0 <= x <= x1 and z0 <= z <= z1): continue
            want = pal[b["state"]]["Name"]; want = RENAMED.get(want, want)
            if want in AIR or want == "minecraft:structure_void": continue
            if not iscore(x - ox - rel[0], z - oz - rel[2]): continue   # terreno de la exportacion: no se coloca
            got = world.block(x, y, z); total += 1; ok += got == want
            if got != want: bad[want, got] += 1
    pct = 100 * ok / max(1, total)
    print(f"BLOQUES {g}: {ok}/{total} = {pct:.2f}%  dif {bad.most_common(5)}")
    check(total > 0 and pct >= 95, f"{g}: construccion colocada ({pct:.1f}% de {total} bloques)")
    # no duplicates: every saved entity once (same count in the entities region files as chunks x types is not comparable, so check uniqueness of uuids)
    ents_world = Region(SRV / ("world/DIM-1/entities" if nether else "world/entities")); seen = collections.Counter()
    for ccx in range(x0 >> 4, (x1 >> 4) + 1):
        for ccz in range(z0 >> 4, (z1 >> 4) + 1):
            for e in (ents_world.chunk(ccx, ccz) or {}).get("Entities", []): seen[tuple(e.get("UUID", []))] += 1
    check(all(v == 1 for v in seen.values()), f"{g}: sin entidades duplicadas ({len(seen)})")
for want_placed, (name, (px, py, pz), size_p), bx, bz in road_checks:
    world = Region(SRV / "world/region"); y0 = int(P["augria.y.augria_roads"])
    t = nbt(gzip.decompress((TPL / STRUCT["augria_roads"][0] / f"{name}.nbt").read_bytes())); pal = t.get("palette") or t["palettes"][0]
    total = ok = 0
    for b in t["blocks"]:
        want = pal[b["state"]]["Name"]; want = RENAMED.get(want, want)
        if want in AIR or want == "minecraft:structure_void": continue
        total += 1; ok += world.block(bx + b["pos"][0], y0 + py + b["pos"][1], bz + b["pos"][2]) == want
    pct = 100 * ok / max(1, total)
    check(pct >= 95 if want_placed else pct < 95, f"augria camino {name} {'colocado' if want_placed else 'omitido'}: {pct:.1f}% de {total} bloques")
print("RESUMEN", "FALLOS " + "; ".join(fails) if fails else "SMOKE REGIONES OK")
sys.exit(1 if fails else 0)
