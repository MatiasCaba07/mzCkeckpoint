#!/usr/bin/env python3
"""Boots a real 1.21.11 Fabric dedicated server with the preset, generates the temple area (half of it,
restart, the other half, far side first) and compares the saved region files with the templates.
Usage: smoke.py SERVER_DIR   (SERVER_DIR holds server.jar and mods/; eula.txt is written by the workflow)"""
import collections, glob, gzip, io, os, pathlib, re, struct, subprocess, sys, threading, time, zlib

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
        self.p = subprocess.Popen(["java", "-Xmx3G", "-jar", "server.jar", "nogui"], cwd=SRV, text=True,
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

(SRV / "server.properties").write_text(f"level-type=mzcheckpoint\\:rezero_proto\nlevel-seed={SEED}\nonline-mode=false\n"
    "max-tick-time=-1\npause-when-empty-seconds=0\nview-distance=4\n")
layout = SRV / "world/mzcheckpoint/rezero_layout.properties"
s = Server()
for _ in range(60):
    if layout.exists(): break
    time.sleep(1)
assert layout.exists(), "no se creo el layout"
first = layout.read_text()
props = dict(l.split("=", 1) for l in first.splitlines() if "=" in l and not l.startswith("#"))
ox, oz = int(props["petelgeuse.x"]), int(props["petelgeuse.z"]); oy = int(props["petelgeuse.y"])
print("LAYOUT", ox, oy, oz)
s.load(ox + 80, oz - 48, ox + 191, oz + 173)          # far (east) half first
n = len(s.lines); s.cmd("locate structure #minecraft:village")
village = s.wait(r"nearest|Could not find", 120, n)
s.load(0, 0, 255, 255)                            # ordinary terrain, away from the temple
s.stop()
s = Server()                                     # restart half way through the temple
s.load(ox - 48, oz - 48, ox + 79, oz + 173)
s.stop()
assert layout.read_text() == first, "el layout cambio tras reiniciar"

world, total, ok, solid_air, air_total, bad, ents = Region(SRV / "world/region"), 0, 0, 0, 0, collections.Counter(), 0
for name, (dx, dy, dz) in OFFSETS.items():
    t = nbt(gzip.decompress((TEMPLATES / f"{name}.nbt").read_bytes())); pal = t.get("palette") or t["palettes"][0]
    ents += len(t.get("entities", []))
    for b in t["blocks"]:
        want = pal[b["state"]]["Name"]; want = RENAMED.get(want, want)
        got = world.block(ox + dx + b["pos"][0], oy + dy + b["pos"][1], oz + dz + b["pos"][2])
        if want in AIR: air_total += 1; solid_air += got not in AIR
        elif want not in ("minecraft:structure_void",):
            total += 1; ok += got == want
            if got != want: bad[want, got] += 1
saved = Region(SRV / "world/entities"); found = collections.Counter()
for cx in range(ox >> 4, (ox + 143 >> 4) + 1):
    for cz in range(oz >> 4, (oz + 125 >> 4) + 1):
        for e in (saved.chunk(cx, cz) or {}).get("Entities", []): found[e["id"]] += 1
biomes = set()
for c in list(world.cache.values()):
    for sec in (c or {}).get("sections", []): biomes.update(sec.get("biomes", {}).get("palette", []))
print(f"BLOQUES {ok}/{total} = {100*ok/total:.2f}%  AIRE_OCUPADO {solid_air}/{air_total}")
print("DIFERENCIAS", bad.most_common(8))
print("ENTIDADES plantilla", ents, "mundo", dict(found))
print("BIOMAS", sorted(biomes))
wild, heights, mobs = set(), set(), collections.Counter()
for cx in range(16):
    for cz in range(16):
        c = world.chunk(cx, cz)
        for sec in c["sections"]: wild.update(sec.get("biomes", {}).get("palette", []))
        for v in c["Heightmaps"]["OCEAN_FLOOR"]:
            heights.update((v >> (9 * k)) & 511 for k in range(7))
        for e in (saved.chunk(cx, cz) or {}).get("Entities", []): mobs[e["id"]] += 1
wanted = collections.Counter()
for name in OFFSETS:
    t = nbt(gzip.decompress((TEMPLATES / f"{name}.nbt").read_bytes()))
    wanted.update(e["nbt"]["id"] for e in t.get("entities", []))
print("TERRENO alturas distintas", len(heights), "biomas", sorted(wild))
print("MOBS/ENTIDADES fuera del templo", dict(mobs))
print("ENTIDADES esperadas", dict(wanted))
assert ok / total >= 0.99, "el templo no esta colocado"
assert len(heights) > 5, "terreno plano"
assert "nearest" in village, "no hay aldeas vanilla"
assert mobs, "no se generaron mobs"
boats = sum(n for k, n in found.items() if k.endswith("_boat"))   # 1.20 "boat" is datafixed to one id per wood
assert set(wanted) == {"minecraft:boat"} and boats == wanted["minecraft:boat"], f"botes {boats}"
GROUND = {"minecraft:" + n for n in "stone dirt grass_block granite diorite andesite gravel sand coarse_dirt deepslate tuff".split()}
mine = set()
for name, (dx, dy, dz) in OFFSETS.items():
    t = nbt(gzip.decompress((TEMPLATES / f"{name}.nbt").read_bytes()))
    mine.update((dx + b["pos"][0], dy + b["pos"][1], dz + b["pos"][2]) for b in t["blocks"])
buried = sum((x, y, z) not in mine and world.block(ox + x, oy + y, oz + z) in GROUND
             for x in range(0, 144) for z in range(0, 126) for y in range(8, 95))
floor = [list(map(int, l.split())) for l in (ROOT / "src/main/resources/data/mzcheckpoint/proto/petelgeuse_floor.txt").read_text().splitlines()]
fill = {(x, y, z) for z in range(126) for x in range(144) for y in range(8, floor[z][x])}
hollow = sum(world.block(ox + x, oy + y, oz + z) in AIR for x, y, z in fill)
buried -= sum(world.block(ox + x, oy + y, oz + z) in GROUND for x, y, z in fill - mine)
print(f"MONTANA relleno {len(fill)}  huecos restantes {hollow}")
assert hollow < 100, "montana hueca"
def top(x, z): return next(y for y in range(200, -64, -1) if world.block(x, y, z) in GROUND) - oy
rows = [list(map(int, l.split())) for l in (ROOT / "src/main/resources/data/mzcheckpoint/proto/petelgeuse_edge.txt").read_text().splitlines()]
gaps = [abs(top(ox + x, oz - 1) - rows[0][x]) for x in range(144)] + [abs(top(ox + x, oz + 126) - rows[1][x]) for x in range(144)] \
     + [abs(top(ox - 1, oz + z) - rows[2][z]) for z in range(126)] + [abs(top(ox + 144, oz + z) - rows[3][z]) for z in range(126)]
smooth = sum(g <= 5 for g in gaps) / len(gaps)
print(f"ENTERRADO bloques naturales sobre el templo: {buried}  BORDES unidos: {100*smooth:.1f}%")
assert buried < 1500, "templo enterrado"
assert smooth > 0.95, "cortes sin cerrar"
print("SMOKE OK")
print("SMOKE OK")
